package com.shubham.downmonitor.data

data class MonitoredService(
    val id: String,
    val name: String,
    val baseUrl: String,
    val iconUrl: String,
    val websiteUrl: String,
    // PagerDuty's status page is a custom app, not the standard Statuspage.io API.
    val usesPagerDutyApi: Boolean = false
)

val DEFAULT_SERVICES = listOf(
    MonitoredService(
        id = "github",
        name    = "GitHub",
        baseUrl = "https://www.githubstatus.com/",
        iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=github.com",
        websiteUrl = "https://github.com/"
    ),
    MonitoredService(
        id = "cloudflare",
        name    = "Cloudflare",
        baseUrl = "https://www.cloudflarestatus.com/",
        iconUrl = "https://www.cloudflare.com/favicon.ico",
        websiteUrl = "https://www.cloudflare.com/"
    ),
    MonitoredService(
        id = "datadog",
        name    = "Datadog",
        baseUrl = "https://status.datadoghq.com/",
        iconUrl = "https://imgix.datadoghq.com/img/favicons/favicon-32x32.png",
        websiteUrl = "https://www.datadoghq.com/"
    ),
    MonitoredService(
        id = "atlassian",
        name    = "Atlassian",
        baseUrl = "https://jira-software.status.atlassian.com/",
        iconUrl = "https://wac-cdn.atlassian.com/assets/img/favicons/atlassian/favicon-32x32.png",
        websiteUrl = "https://www.atlassian.com/"
    ),
    MonitoredService(
        id = "vercel",
        name    = "Vercel",
        baseUrl = "https://www.vercel-status.com/",
        iconUrl = "https://assets.vercel.com/image/upload/front/favicon/vercel/favicon.ico",
        websiteUrl = "https://vercel.com/"
    ),
    MonitoredService(
        id = "mongodb",
        name    = "MongoDB",
        baseUrl = "https://status.mongodb.com/",
        iconUrl = "https://www.mongodb.com/assets/images/global/favicon.ico",
        websiteUrl = "https://www.mongodb.com/"
    ),
    MonitoredService(
        id = "circleci",
        name    = "CircleCI",
        baseUrl = "https://status.circleci.com/",
        iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=circleci.com",
        websiteUrl = "https://circleci.com/"
    ),
    MonitoredService(
        id = "pagerduty",
        name    = "PagerDuty",
        baseUrl = "https://status.pagerduty.com/",
        iconUrl = "https://www.google.com/s2/favicons?sz=128&domain=pagerduty.com",
        websiteUrl = "https://pagerduty.com/",
        usesPagerDutyApi = true
    )
)