// ui/home/HomeViewModel.kt
package com.shubham.downmonitor.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shubham.downmonitor.data.DEFAULT_SERVICES
import com.shubham.downmonitor.data.MonitoredService
import com.shubham.downmonitor.data.NotificationPreferences
import com.shubham.downmonitor.data.remote.DatadogStatusApi
import com.shubham.downmonitor.data.remote.Incident
import com.shubham.downmonitor.data.remote.PagerDutyApi
import com.shubham.downmonitor.data.remote.ScheduledMaintenance
import com.shubham.downmonitor.data.remote.ServiceComponent
import com.shubham.downmonitor.data.remote.StatusApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

data class ServiceStatus(
    val service: MonitoredService,
    val indicator: String = "loading",
    val description: String = "Checking...",
    val isExpanded: Boolean = false,
    val detailsLoading: Boolean = false,
    val detailsLoaded: Boolean = false,
    val recentIncidents: List<Incident> = emptyList(),
    val scheduledMaintenances: List<ScheduledMaintenance> = emptyList(),
    val affectedComponents: List<ServiceComponent> = emptyList(),
    val notificationEnabled: Boolean = false,
    val lastCheckedTime: Long = System.currentTimeMillis()
)

sealed class HomeUiState {
    object Loading : HomeUiState()
    data class Success(val services: List<ServiceStatus>) : HomeUiState()
    data class Error(val message: String) : HomeUiState()
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val notificationPreferences = NotificationPreferences(application)
    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages = _messages.asSharedFlow()

    init {
        fetchAllStatuses()
    }

    fun fetchAllStatuses() {
        viewModelScope.launch {
            val previous = (_uiState.value as? HomeUiState.Success)?.services.orEmpty()
            if (previous.isEmpty()) _uiState.value = HomeUiState.Loading
            val results = coroutineScope {
                DEFAULT_SERVICES.map { service ->
                    async {
                        val old = previous.firstOrNull { it.service.id == service.id }
                        try {
                            val (indicator, description) = if (service.id == "datadog") {
                                val status = withContext(Dispatchers.IO) {
                                    buildDatadogApi(service.baseUrl).getConfig().status()
                                }
                                status.indicator to status.description
                            } else if (service.usesPagerDutyApi) {
                                val impacted = withContext(Dispatchers.IO) {
                                    buildPagerDutyApi(service.baseUrl).getImpactedServices().impacted_services
                                }
                                if (impacted.isEmpty()) "none" to "All Systems Operational"
                                else "minor" to "${impacted.size} service(s) impacted"
                            } else {
                                val response = withContext(Dispatchers.IO) { buildApi(service.baseUrl).getStatus() }
                                response.status.indicator to response.status.description
                            }
                            ServiceStatus(
                                service = service,
                                indicator = indicator,
                                description = description,
                                isExpanded = old?.isExpanded ?: false,
                                detailsLoaded = old?.detailsLoaded ?: false,
                                recentIncidents = old?.recentIncidents.orEmpty(),
                                scheduledMaintenances = old?.scheduledMaintenances.orEmpty(),
                                affectedComponents = old?.affectedComponents.orEmpty(),
                                notificationEnabled = notificationPreferences.isEnabled(service.id),
                                lastCheckedTime = System.currentTimeMillis()
                            )
                        } catch (_: Exception) {
                            ServiceStatus(
                                service = service,
                                indicator = "error",
                                description = "Could not reach status page",
                                isExpanded = old?.isExpanded ?: false,
                                detailsLoaded = old?.detailsLoaded ?: false,
                                recentIncidents = old?.recentIncidents.orEmpty(),
                                scheduledMaintenances = old?.scheduledMaintenances.orEmpty(),
                                affectedComponents = old?.affectedComponents.orEmpty(),
                                notificationEnabled = notificationPreferences.isEnabled(service.id),
                                lastCheckedTime = old?.lastCheckedTime ?: System.currentTimeMillis()
                            )
                        }
                    }
                }
                    .awaitAll()
            }
            _uiState.value = HomeUiState.Success(results)
        }
    }

    fun toggleExpanded(serviceId: String) {
        val status = (_uiState.value as? HomeUiState.Success)?.services
            ?.firstOrNull { it.service.id == serviceId } ?: return
        val expanding = !status.isExpanded
        updateService(serviceId) { it.copy(isExpanded = expanding) }
        if (expanding && !status.detailsLoaded) {
            fetchServiceDetails(status.service)
        }
    }

    fun ensureServiceDetailsLoaded(serviceId: String) {
        val status = (_uiState.value as? HomeUiState.Success)?.services
            ?.firstOrNull { it.service.id == serviceId } ?: return
        if (!status.detailsLoaded && !status.detailsLoading) {
            fetchServiceDetails(status.service)
        }
    }

    fun setNotificationsEnabled(serviceId: String, enabled: Boolean) {
        viewModelScope.launch {
            val status = (_uiState.value as? HomeUiState.Success)?.services
                ?.firstOrNull { it.service.id == serviceId } ?: return@launch
            try {
                notificationPreferences.setEnabled(serviceId, enabled)
                updateService(serviceId) { it.copy(notificationEnabled = enabled) }
                _messages.emit(
                    if (enabled) "Notifications enabled for ${status.service.name}"
                    else "Notifications disabled for ${status.service.name}"
                )
            } catch (_: Exception) {
                _messages.emit("Could not save notification setting")
            }
        }
    }

    private fun fetchServiceDetails(service: MonitoredService) {
        updateService(service.id) { it.copy(detailsLoading = true) }
        viewModelScope.launch {
            val (incidents, components, maintenances) = if (service.id == "datadog") {
                runCatching {
                    val config = withContext(Dispatchers.IO) { buildDatadogApi(service.baseUrl).getConfig() }
                    Triple(config.recentIncidents(), config.affectedComponents(), emptyList<ScheduledMaintenance>())
                }.getOrElse { Triple(emptyList(), emptyList(), emptyList()) }
            } else if (service.usesPagerDutyApi) {
                fetchPagerDutyDetails(service)
            } else {
                fetchStatuspageDetails(service)
            }
            updateService(service.id) {
                it.copy(
                    detailsLoading = false,
                    detailsLoaded = true,
                    recentIncidents = incidents,
                    affectedComponents = components,
                    scheduledMaintenances = maintenances
                )
            }
        }
    }

    private suspend fun fetchStatuspageDetails(
        service: MonitoredService
    ): Triple<List<Incident>, List<ServiceComponent>, List<ScheduledMaintenance>> = coroutineScope {
        val api = buildApi(service.baseUrl)
        val incidentsTask = async {
            runCatching { withContext(Dispatchers.IO) { api.getIncidents().incidents.take(5) } }
                .getOrDefault(emptyList())
        }
        val componentsTask = async {
            runCatching {
                withContext(Dispatchers.IO) {
                    api.getComponents().components.filter { it.status != "operational" }
                }
            }.getOrDefault(emptyList())
        }
        val maintenancesTask = async {
            runCatching {
                withContext(Dispatchers.IO) {
                    api.getScheduledMaintenances().scheduledMaintenances.take(5)
                }
            }.getOrDefault(emptyList())
        }
        Triple(incidentsTask.await(), componentsTask.await(), maintenancesTask.await())
    }

    private suspend fun fetchPagerDutyDetails(
        service: MonitoredService
    ): Triple<List<Incident>, List<ServiceComponent>, List<ScheduledMaintenance>> = coroutineScope {
        val api = buildPagerDutyApi(service.baseUrl)
        val incidentsTask = async {
            runCatching {
                withContext(Dispatchers.IO) {
                    api.getPosts().posts.take(5).map {
                        Incident(
                            id = it.id,
                            name = it.title,
                            status = it.status,
                            impact = it.impact,
                            shortlink = service.baseUrl,
                            createdAt = it.starts_at,
                            updatedAt = it.updated_at
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
        val componentsTask = async {
            runCatching {
                withContext(Dispatchers.IO) {
                    api.getImpactedServices().impacted_services.map {
                        ServiceComponent(id = it.id, name = it.name, status = it.status)
                    }
                }
            }.getOrDefault(emptyList())
        }
        Triple(incidentsTask.await(), componentsTask.await(), emptyList())
    }

    private fun updateService(serviceId: String, update: (ServiceStatus) -> ServiceStatus) {
        val state = _uiState.value as? HomeUiState.Success ?: return
        _uiState.value = HomeUiState.Success(state.services.map {
            if (it.service.id == serviceId) update(it) else it
        })
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val original = chain.request()
            val url = original.url.toString()
            val base = url.substringBefore("/api/")
            val request = original.newBuilder()
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36")
                .header("Accept", "application/json, text/plain, */*")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Referer", if (base.isNotEmpty()) "$base/" else "https://status.datadoghq.com/")
                .header("Sec-Ch-Ua", "\"Chromium\";v=\"122\", \"Not(A:Brand\";v=\"24\", \"Google Chrome\";v=\"122\"")
                .header("Sec-Ch-Ua-Mobile", "?0")
                .header("Sec-Ch-Ua-Platform", "\"Windows\"")
                .build()
            chain.proceed(request)
        }
        .build()

    private fun buildApi(baseUrl: String): StatusApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StatusApi::class.java)
    }

    private fun buildDatadogApi(baseUrl: String): DatadogStatusApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(DatadogStatusApi::class.java)
    }

    private fun buildPagerDutyApi(baseUrl: String): PagerDutyApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PagerDutyApi::class.java)
    }
}