package com.shubham.downmonitor.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.shubham.downmonitor.MainActivity
import com.shubham.downmonitor.R
import com.shubham.downmonitor.data.DEFAULT_SERVICES
import com.shubham.downmonitor.data.NotificationPreferences
import com.shubham.downmonitor.data.StatusSnapshotStore
import com.shubham.downmonitor.data.remote.DatadogStatusApi
import com.shubham.downmonitor.data.remote.PagerDutyApi
import com.shubham.downmonitor.data.remote.StatusApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class StatusCheckWorker(context: Context, workerParameters: WorkerParameters) :
    CoroutineWorker(context, workerParameters) {

    override suspend fun doWork(): Result = try {
        val preferences = NotificationPreferences(applicationContext)
        val snapshots = StatusSnapshotStore(applicationContext)
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val original = chain.request()
                val url = original.url.toString()
                val base = url.substringBefore("/api/")
                val request = original.newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36")
                    .header("Accept", "application/json, text/plain, */*")
                    .header("Accept-Language", "en-US,en;q=0.9")
                    .header("Referer", if (base.isNotEmpty()) "$base/" else "https://status.datadoghq.com/")
                    .header("Sec-Ch-Ua", "\"Chromium\";v=\"122\", \"Not(A:Brand\";v=\"24\", \"Google Chrome\";v=\"122\"")
                    .header("Sec-Ch-Ua-Mobile", "?0")
                    .header("Sec-Ch-Ua-Platform", "\"Windows\"")
                    .build()
                chain.proceed(request)
            }
            .build()
        coroutineScope {
            DEFAULT_SERVICES.map { service ->
                async {
                    try {
                        val current = withContext(Dispatchers.IO) {
                            if (service.id == "datadog") {
                                Retrofit.Builder()
                                    .baseUrl(service.baseUrl)
                                    .client(okHttpClient)
                                    .addConverterFactory(GsonConverterFactory.create())
                                    .build()
                                    .create(DatadogStatusApi::class.java)
                                    .getConfig()
                                    .status().indicator
                            } else if (service.usesPagerDutyApi) {
                                val impacted = Retrofit.Builder()
                                    .baseUrl(service.baseUrl)
                                    .client(okHttpClient)
                                    .addConverterFactory(GsonConverterFactory.create())
                                    .build()
                                    .create(PagerDutyApi::class.java)
                                    .getImpactedServices()
                                    .impacted_services
                                if (impacted.isEmpty()) "none" else "minor"
                            } else {
                                Retrofit.Builder()
                                    .baseUrl(service.baseUrl)
                                    .client(okHttpClient)
                                    .addConverterFactory(GsonConverterFactory.create())
                                    .build()
                                    .create(StatusApi::class.java)
                                    .getStatus()
                                    .status.indicator
                            }
                        }
                        val previous = snapshots.get(service.id)
                        if (previous != null && previous != current && preferences.isEnabled(service.id)) {
                            val description = if (current in ISSUE_STATUSES) "Issues detected" else "All Systems Operational"
                            when {
                                previous == "none" && current in ISSUE_STATUSES -> postNotification(
                                    service.id, "${service.name} is experiencing issues", description, false
                                )
                                previous in ISSUE_STATUSES && current == "none" -> postNotification(
                                    service.id, "${service.name} has recovered", description, true
                                )
                            }
                        }
                        if (current in TRACKED_STATUSES) snapshots.set(service.id, current)
                    } catch (_: Exception) {
                        // Retain the last successful snapshot across transient network errors.
                    }
                }
            }.awaitAll()
        }
        Result.success()
    } catch (_: Exception) {
        Result.retry()
    }

    private fun postNotification(serviceId: String, title: String, text: String, isRecovery: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val channelId = if (isRecovery) RECOVERY_CHANNEL_ID else DOWNTIME_CHANNEL_ID
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId,
                    if (isRecovery) "Recovery Alerts" else "Downtime Alerts",
                    if (isRecovery) NotificationManager.IMPORTANCE_DEFAULT else NotificationManager.IMPORTANCE_HIGH
                )
            )
        }

        val intent = Intent(applicationContext, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            serviceId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(if (isRecovery) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(serviceId.hashCode(), notification)
    }

    companion object {
        const val UNIQUE_WORK_NAME = "downmonitor_status_poll"
        private const val DOWNTIME_CHANNEL_ID = "downtime_alerts"
        private const val RECOVERY_CHANNEL_ID = "recovery_alerts"
        private val ISSUE_STATUSES = setOf("minor", "major", "critical")
        private val TRACKED_STATUSES = ISSUE_STATUSES + "none"
    }
}