// ui/home/HomeScreen.kt
package com.shubham.downmonitor.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import coil.compose.AsyncImage
import com.shubham.downmonitor.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onNavigateToIncident: (serviceId: String, incidentId: String) -> Unit = { _, _ -> }
) {

    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var pendingNotificationServiceId by remember { mutableStateOf<String?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val serviceId = pendingNotificationServiceId
        pendingNotificationServiceId = null
        if (granted && serviceId != null) {
            viewModel.setNotificationsEnabled(serviceId, true)
        } else if (!granted) {
            Toast.makeText(context, "Notification permission is required for alerts", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "DownMonitor",
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://shubhamsugara22.github.io/DownMonitor/privacy-policy.html"))
                        )
                    }) {
                        Text("Privacy")
                    }
                    IconButton(onClick = { viewModel.fetchAllStatuses() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (val state = uiState) {

                is HomeUiState.Loading -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Checking all services...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                is HomeUiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Something went wrong", fontWeight = FontWeight.SemiBold)
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.fetchAllStatuses() }) {
                            Text("Retry")
                        }
                    }
                }

                is HomeUiState.Success -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Summary header
                        item {
                            val allGood = state.services.all { it.indicator == "none" }
                            val hasIssues = state.services.any {
                                it.indicator in listOf("minor", "major", "critical")
                            }

                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = when {
                                    allGood  -> Color(0xFF1B3B22)
                                    hasIssues -> Color(0xFF4A321A)
                                    else     -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = when {
                                        allGood   -> "✅ All systems operational"
                                        hasIssues -> "⚠️ Some services have issues"
                                        else      -> "🔄 Checking services..."
                                    },
                                    modifier = Modifier.padding(14.dp),
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = when {
                                        allGood   -> Color(0xFF00FF88)
                                        hasIssues -> Color(0xFFFF9F00)
                                        else      -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        // Service cards
                        items(state.services) { serviceStatus ->
                            ServiceCard(
                                serviceStatus = serviceStatus,
                                onExpand = { viewModel.toggleExpanded(serviceStatus.service.id) },
                                onNotificationChange = { enabled ->
                                    if (!enabled) {
                                        viewModel.setNotificationsEnabled(serviceStatus.service.id, false)
                                    } else if (
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        pendingNotificationServiceId = serviceStatus.service.id
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.setNotificationsEnabled(serviceStatus.service.id, true)
                                    }
                                },
                                onNavigateToIncident = { incidentId ->
                                    onNavigateToIncident(serviceStatus.service.id, incidentId)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceCard(
    serviceStatus: ServiceStatus,
    onExpand: () -> Unit,
    onNotificationChange: (Boolean) -> Unit,
    onNavigateToIncident: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val indicatorColor = when (serviceStatus.indicator) {
        "none"     -> StatusGreen
        "minor"    -> StatusYellow
        "major"    -> StatusOrange
        "critical" -> StatusRed
        else       -> StatusGray
    }

    val statusLabel = when (serviceStatus.indicator) {
        "none"     -> "Operational"
        "minor"    -> "Minor Issue"
        "major"    -> "Major Outage"
        "critical" -> "Critical"
        "error"    -> "Unreachable"
        else       -> "Checking..."
    }

    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onExpand).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = serviceStatus.service.iconUrl,
                    contentDescription = serviceStatus.service.name,
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        serviceStatus.service.name,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        serviceStatus.description,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Surface(shape = MaterialTheme.shapes.small, color = indicatorColor.copy(alpha = 0.12f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(Modifier.size(7.dp), shape = MaterialTheme.shapes.small, color = indicatorColor) {}
                        Text(statusLabel, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = indicatorColor)
                    }
                }
            }

            AnimatedVisibility(visible = serviceStatus.isExpanded) {
                Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Notify me about status changes", modifier = Modifier.weight(1f), fontSize = 14.sp)
                        Switch(
                            checked = serviceStatus.notificationEnabled,
                            onCheckedChange = onNotificationChange
                        )
                    }
                    Text(
                        "Last checked ${DateFormat.getTimeFormat(context).format(java.util.Date(serviceStatus.lastCheckedTime))}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Recent incidents", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    if (serviceStatus.detailsLoading) {
                        CircularProgressIndicator(Modifier.padding(8.dp).size(20.dp), strokeWidth = 2.dp)
                    } else if (serviceStatus.recentIncidents.isEmpty()) {
                        Text("No recent incidents reported", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    } else {
                        serviceStatus.recentIncidents.forEach { incident ->
                            Text(
                                "${incident.impact.replaceFirstChar { it.uppercase() }} · ${incident.name}",
                                modifier = Modifier
                                    .padding(top = 5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onNavigateToIncident(incident.id) }
                                    .padding(4.dp),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Scheduled maintenance", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    if (serviceStatus.scheduledMaintenances.isEmpty()) {
                        Text("No scheduled maintenance reported", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    } else {
                        serviceStatus.scheduledMaintenances.forEach { maintenance ->
                            Text(
                                "${maintenance.name} · ${maintenance.scheduledFor}",
                                modifier = Modifier.padding(top = 5.dp),
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Affected components", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    if (serviceStatus.affectedComponents.isEmpty()) {
                        Text("All components operational", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    } else {
                        serviceStatus.affectedComponents.forEach { component ->
                            Text(
                                "${component.name} · ${component.status.replace('_', ' ')}",
                                modifier = Modifier.padding(top = 5.dp),
                                fontSize = 12.sp
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(serviceStatus.service.baseUrl)))
                        }) { Text("Status page") }
                        TextButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(serviceStatus.service.websiteUrl)))
                        }) { Text("Website") }
                    }
                }
            }
        }
    }
}