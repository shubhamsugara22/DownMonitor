// data/ServiceConfig.kt
package com.shubham.downmonitor.data

// Each service we monitor — baseUrl must end with /
data class MonitoredService(
    val name: String,
    val baseUrl: String,
    val logoEmoji: String  // simple emoji for v1, replace with icons later
)

val DEFAULT_SERVICES = listOf(
    MonitoredService(
        name = "GitHub",
        baseUrl = "https://www.githubstatus.com/",
        logoEmoji = "🐙"
    ),
    MonitoredService(
        name = "Datadog",
        baseUrl = "https://status.datadoghq.com/",
        logoEmoji = "🐶"
    ),
    MonitoredService(
        name = "Atlassian",
        baseUrl = "https://jira-software.status.atlassian.com/",
        logoEmoji = "🔷"
    ),
    MonitoredService(
        name = "Vercel",
        baseUrl = "https://www.vercel-status.com/",
        logoEmoji = "▲"
    ),
    MonitoredService(
        name = "Cloudflare",
        baseUrl = "https://www.cloudflarestatus.com/",
        logoEmoji = "🔶"
    ),
    MonitoredService(
        name = "PagerDuty",
        baseUrl = "https://status.pagerduty.com/",
        logoEmoji = "📟"
    )
)