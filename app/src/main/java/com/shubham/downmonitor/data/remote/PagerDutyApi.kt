// data/remote/PagerDutyApi.kt
package com.shubham.downmonitor.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

// PagerDuty's own status page is a custom-built app, not Atlassian Statuspage,
// so it needs its own endpoints/response shapes instead of StatusApi.
data class PagerDutyImpactedServicesResponse(
    val impacted_services: List<PagerDutyImpactedService> = emptyList()
)

data class PagerDutyImpactedService(
    val id: String = "",
    val name: String = "",
    val status: String = ""
)

data class PagerDutyPostsResponse(val posts: List<PagerDutyPost> = emptyList())

data class PagerDutyPost(
    val id: String = "",
    val title: String = "",
    val status: String = "",
    val impact: String = "",
    val starts_at: String = "",
    val updated_at: String = ""
)

interface PagerDutyApi {
    @GET("api/impacted_services")
    suspend fun getImpactedServices(): PagerDutyImpactedServicesResponse

    @GET("api/posts")
    suspend fun getPosts(
        @Query("statuses[]") statuses: List<String> = listOf(
            "investigating", "identified", "monitoring", "scheduled", "in_progress", "verifying"
        ),
        @Query("limit") limit: Int = 20
    ): PagerDutyPostsResponse
}
