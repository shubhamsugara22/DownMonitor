package com.shubham.downmonitor.data.remote

import com.google.gson.annotations.SerializedName

data class ScheduledMaintenanceResponse(
    @SerializedName("scheduled_maintenances")
    val scheduledMaintenances: List<ScheduledMaintenance> = emptyList()
)

data class ScheduledMaintenance(
    val id: String = "",
    val name: String = "",
    val status: String = "",
    val impact: String = "",
    @SerializedName("scheduled_for") val scheduledFor: String = "",
    @SerializedName("scheduled_until") val scheduledUntil: String = ""
)