package com.shubham.downmonitor.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.statusSnapshotDataStore by preferencesDataStore(name = "status_snapshots")

class StatusSnapshotStore(context: Context) {
    private val dataStore = context.applicationContext.statusSnapshotDataStore

    suspend fun get(serviceId: String): String? =
        dataStore.data.first()[stringPreferencesKey("status_$serviceId")]

    suspend fun set(serviceId: String, indicator: String) {
        dataStore.edit { it[stringPreferencesKey("status_$serviceId")] = indicator }
    }
}