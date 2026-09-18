// How to get real service icons — add to app/build.gradle.kts first:
// implementation("io.coil-kt:coil-compose:2.5.0")

// data/ServiceConfig.kt — updated with real icon URLs
package com.shubham.downmonitor.data

data class MonitoredService(
    val name: String,
    val baseUrl: String,
    val iconUrl: String      // real logo URL — Coil loads it async
)

val DEFAULT_SERVICES = listOf(
    MonitoredService(
        name    = "GitHub",
        baseUrl = "https://www.githubstatus.com/",
        iconUrl = "https://github.githubassets.com/favicons/favicon.svg"
    ),
    MonitoredService(
        name    = "Cloudflare",
        baseUrl = "https://www.cloudflarestatus.com/",
        iconUrl = "https://www.cloudflare.com/favicon.ico"
    ),
    MonitoredService(
        name    = "Datadog",
        baseUrl = "https://status.datadoghq.com/",
        iconUrl = "https://imgix.datadoghq.com/img/favicons/favicon-32x32.png"
    ),
    MonitoredService(
        name    = "Atlassian",
        baseUrl = "https://jira-software.status.atlassian.com/",
        iconUrl = "https://wac-cdn.atlassian.com/assets/img/favicons/atlassian/favicon-32x32.png"
    ),
    MonitoredService(
        name    = "Vercel",
        baseUrl = "https://www.vercel-status.com/",
        iconUrl = "https://assets.vercel.com/image/upload/front/favicon/vercel/favicon.ico"
    ),
    MonitoredService(
        name    = "MongoDB",
        baseUrl = "https://status.mongodb.com/",
        iconUrl = "https://www.mongodb.com/assets/images/global/favicon.ico"
    ),
    MonitoredService(
        name    = "CircleCI",
        baseUrl = "https://status.circleci.com/",
        iconUrl = "https://assets.circleci.com/favicon.ico"
    )
)

// In HomeScreen.kt — replace the emoji Text() with this Composable:
//
// import coil.compose.AsyncImage
//
// AsyncImage(
//     model = serviceStatus.service.iconUrl,
//     contentDescription = serviceStatus.service.name,
//     modifier = Modifier
//         .size(36.dp)
//         .clip(RoundedCornerShape(8.dp))
// )