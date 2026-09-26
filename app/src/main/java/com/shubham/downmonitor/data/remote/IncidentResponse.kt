package com.shubham.downmonitor.data.remote

import com.google.gson.annotations.SerializedName

data class IncidentResponse(val incidents: List<Incident> = emptyList())

data class Incident(
    val id: String = "",
    val name: String = "",
    val status: String = "",
    val impact: String = "",
    val shortlink: String = "",
    @SerializedName("created_at") val createdAt: String = "",
    @SerializedName("updated_at") val updatedAt: String = ""
)