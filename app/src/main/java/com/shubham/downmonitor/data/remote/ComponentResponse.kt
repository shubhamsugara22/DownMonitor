package com.shubham.downmonitor.data.remote

data class ComponentResponse(val components: List<ServiceComponent> = emptyList())

data class ServiceComponent(
    val id: String = "",
    val name: String = "",
    val status: String = "operational",
    val description: String? = null
)