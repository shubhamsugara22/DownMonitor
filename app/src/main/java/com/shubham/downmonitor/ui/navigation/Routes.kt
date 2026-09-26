package com.shubham.downmonitor.ui.navigation

sealed class Route(val route: String) {
    object Home : Route("home")
    object IncidentDetail : Route("incident_detail/{serviceId}/{incidentId}") {
        fun createRoute(serviceId: String, incidentId: String) =
            "incident_detail/$serviceId/$incidentId"
    }
}
