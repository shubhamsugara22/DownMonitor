// ui/home/HomeScreen.kt
package com.shubham.downmonitor.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(viewModel: HomeViewModel = viewModel()) {

    val uiState by viewModel.uiState.collectAsState()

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
                                    allGood  -> Color(0xFFE8F5E9)
                                    hasIssues -> Color(0xFFFFF3E0)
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
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        // Service cards
                        items(state.services) { serviceStatus ->
                            ServiceCard(serviceStatus = serviceStatus)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ServiceCard(serviceStatus: ServiceStatus) {
    val indicatorColor = when (serviceStatus.indicator) {
        "none"     -> Color(0xFF2E7D32) // green
        "minor"    -> Color(0xFFF9A825) // amber
        "major"    -> Color(0xFFE65100) // orange
        "critical" -> Color(0xFFC62828) // red
        "error"    -> Color(0xFF9E9E9E) // grey
        else       -> Color(0xFF9E9E9E) // loading/grey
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
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Emoji logo
            Text(
                text = serviceStatus.service.logoEmoji,
                fontSize = 28.sp,
                modifier = Modifier.size(40.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            // Service name + description
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = serviceStatus.service.name,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Text(
                    text = serviceStatus.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Status badge
            Surface(
                shape = MaterialTheme.shapes.small,
                color = indicatorColor.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(7.dp),
                        shape = MaterialTheme.shapes.small,
                        color = indicatorColor
                    ) {}
                    Text(
                        text = statusLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = indicatorColor
                    )
                }
            }
        }
    }
}