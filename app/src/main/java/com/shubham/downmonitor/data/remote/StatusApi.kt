// data/remote/StatusApi.kt
package com.shubham.downmonitor.data.remote

import retrofit2.http.GET

// Standard Atlassian Statuspage response format
// Used by GitHub, Datadog, Atlassian, Vercel, etc.
data class StatusResponse(
    val page: PageInfo,
    val status: StatusSummary
)

data class PageInfo(
    val id: String,
    val name: String,
    val url: String
)

data class StatusSummary(
    val indicator: String,   // "none" | "minor" | "major" | "critical"
    val description: String  // "All Systems Operational"
)

interface StatusApi {
    @GET("api/v2/status.json")
    suspend fun getStatus(): StatusResponse

    @GET("api/v2/incidents.json")
    suspend fun getIncidents(): IncidentResponse

    @GET("api/v2/components.json")
    suspend fun getComponents(): ComponentResponse

    @GET("api/v2/scheduled-maintenances.json")
    suspend fun getScheduledMaintenances(): ScheduledMaintenanceResponse
}