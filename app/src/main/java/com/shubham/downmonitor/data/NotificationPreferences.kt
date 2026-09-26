package com.shubham.downmonitor.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.notificationDataStore by preferencesDataStore(name = "notification_preferences")

class NotificationPreferences(context: Context) {
    private val dataStore = context.applicationContext.notificationDataStore

    suspend fun isEnabled(serviceId: String): Boolean =
        dataStore.data.first()[booleanPreferencesKey("notifications_$serviceId")] ?: false

    suspend fun setEnabled(serviceId: String, enabled: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("notifications_$serviceId")] = enabled }
    }
}