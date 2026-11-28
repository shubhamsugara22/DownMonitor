package com.shubham.downmonitor.data.remote

import retrofit2.http.GET

data class DatadogConfig(
    val components: List<DatadogComponent> = emptyList(),
    val incidents: List<DatadogIncident> = emptyList()
) {
    fun status(): StatusSummary {
        require(components.isNotEmpty()) { "Datadog status has no components" }
        val severities = components.map { component ->
            when (component.status) {
                "operational" -> 0
                "degraded", "maintenance" -> 1
                "partial_outage" -> 2
                "major_outage" -> 3
                else -> throw IllegalArgumentException("Unknown Datadog component status")
            }
        }
        val severity = maxOf(severities.maxOrNull() ?: 0, if (incidents.any { !it.resolved }) 1 else 0)
        return when (severity) {
            0 -> StatusSummary("none", "All Systems Operational")
            1 -> StatusSummary("minor", "Service disruption")
            2 -> StatusSummary("major", "Partial service outage")
            else -> StatusSummary("critical", "Major service outage")
        }
    }

    fun recentIncidents(): List<Incident> = incidents
        .sortedByDescending { it.publishedDate }
        .take(5)
        .map {
            Incident(
                id = it.id,
                name = it.title,
                status = it.currentStatus,
                impact = if (it.resolved) "resolved" else "minor",
                shortlink = "https://status.datadoghq.com/",
                createdAt = it.publishedDate,
                updatedAt = it.lastModifiedAt
            )
        }

    fun affectedComponents(): List<ServiceComponent> = components
        .filter { it.status != "operational" }
        .map { ServiceComponent(id = it.id, name = it.name, status = it.status) }
}

data class DatadogComponent(
    val id: String = "",
    val name: String = "",
    val status: String = ""
)

data class DatadogIncident(
    val id: String = "",
    val title: String = "",
    val currentStatus: String = "",
    val resolved: Boolean = false,
    val publishedDate: String = "",
    val lastModifiedAt: String = ""
)

interface DatadogStatusApi {
    @GET("config.json")
    suspend fun getConfig(): DatadogConfig
}