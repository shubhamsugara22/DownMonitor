// ui/home/HomeViewModel.kt
package com.shubham.downmonitor.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import com.shubham.downmonitor.data.DEFAULT_SERVICES
import com.shubham.downmonitor.data.MonitoredService
import com.shubham.downmonitor.data.remote.StatusApi
import com.shubham.downmonitor.data.remote.StatusResponse

// Represents the state of one service card on screen
data class ServiceStatus(
    val service: MonitoredService,
    val indicator: String = "loading",   // "loading" | "none" | "minor" | "major" | "critical" | "error"
    val description: String = "Checking..."
)

// Overall screen state
sealed class HomeUiState {
    object Loading : HomeUiState()
    data class Success(val services: List<ServiceStatus>) : HomeUiState()
    data class Error(val message: String) : HomeUiState()
}

class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState

    init {
        fetchAllStatuses()
    }

    fun fetchAllStatuses() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading

            // Fetch all services concurrently using async
            val results = DEFAULT_SERVICES.map { service ->
                async {
                    try {
                        val api = buildApi(service.baseUrl)
                        val response = api.getStatus()
                        ServiceStatus(
                            service = service,
                            indicator = response.status.indicator,
                            description = response.status.description
                        )
                    } catch (e: Exception) {
                        ServiceStatus(
                            service = service,
                            indicator = "error",
                            description = "Could not reach status page"
                        )
                    }
                }
            }.map { it.await() }

            _uiState.value = HomeUiState.Success(results)
        }
    }

    private fun buildApi(baseUrl: String): StatusApi {
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StatusApi::class.java)
    }
}