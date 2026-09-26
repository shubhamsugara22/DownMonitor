package com.shubham.downmonitor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.shubham.downmonitor.notifications.StatusCheckWorker
import com.shubham.downmonitor.ui.home.HomeScreen
import com.shubham.downmonitor.ui.incident.IncidentDetailScreen
import com.shubham.downmonitor.ui.navigation.Route
import com.shubham.downmonitor.ui.theme.DownMonitorTheme
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val statusCheck = PeriodicWorkRequestBuilder<StatusCheckWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
            StatusCheckWorker.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            statusCheck
        )
        setContent {
            DownMonitorTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = Route.Home.route) {
                        composable(route = Route.Home.route) {
                            HomeScreen(onNavigateToIncident = { serviceId, incidentId ->
                                navController.navigate(Route.IncidentDetail.createRoute(serviceId, incidentId))
                            })
                        }
                        composable(
                            route = Route.IncidentDetail.route,
                            arguments = listOf(
                                androidx.navigation.navArgument("serviceId") { type = androidx.navigation.NavType.StringType },
                                androidx.navigation.navArgument("incidentId") { type = androidx.navigation.NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val serviceId = backStackEntry.arguments?.getString("serviceId") ?: ""
                            val incidentId = backStackEntry.arguments?.getString("incidentId") ?: ""
                            IncidentDetailScreen(
                                serviceId = serviceId,
                                incidentId = incidentId,
                                onBackClick = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}