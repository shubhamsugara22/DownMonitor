package com.shubham.downmonitor

import com.google.gson.Gson
import com.shubham.downmonitor.data.remote.DatadogComponent
import com.shubham.downmonitor.data.remote.DatadogConfig
import com.shubham.downmonitor.data.remote.DatadogIncident
import org.junit.Assert.assertEquals
import org.junit.Test

class DatadogStatusTest {
    @Test
    fun mapsComponentStatusesToIndicators() {
        val statuses = mapOf(
            "operational" to "none",
            "degraded" to "minor",
            "maintenance" to "minor",
            "partial_outage" to "major",
            "major_outage" to "critical"
        )
        statuses.forEach { (status, indicator) ->
            assertEquals(indicator, DatadogConfig(listOf(DatadogComponent(status = status))).status().indicator)
        }
    }

    @Test
    fun activeIncidentPreventsOperationalStatus() {
        val config = DatadogConfig(
            components = listOf(DatadogComponent(status = "operational")),
            incidents = listOf(DatadogIncident(resolved = false))
        )
        assertEquals("minor", config.status().indicator)
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownStatusDoesNotReportOperational() {
        DatadogConfig(listOf(DatadogComponent(status = "unknown"))).status()
    }

    @Test(expected = IllegalArgumentException::class)
    fun missingComponentsDoNotReportOperational() {
        DatadogConfig().status()
    }

    @Test
    fun parsesIncidentHistoryFromConfig() {
        val json = """{"components":[{"id":"api","name":"API","status":"degraded"}],"incidents":[{"id":"incident","title":"API issue","currentStatus":"investigating","resolved":false,"publishedDate":"2026-11-24T20:51:20Z","lastModifiedAt":"2026-11-24T21:32:29Z"}]}"""
        val config = Gson().fromJson(json, DatadogConfig::class.java)
        assertEquals("minor", config.status().indicator)
        assertEquals("API", config.affectedComponents().single().name)
        assertEquals("API issue", config.recentIncidents().single().name)
        assertEquals("investigating", config.recentIncidents().single().status)
    }
}