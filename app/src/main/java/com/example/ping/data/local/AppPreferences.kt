package com.example.ping.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ping.domain.model.AppSettings
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.pingDataStore: DataStore<Preferences> by preferencesDataStore(name = "ping_prefs")

class DataStoreLocalStore(
    private val context: Context
) : LocalStore {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val SNAPSHOT = stringPreferencesKey("local_snapshot_json")
        val SETTINGS = stringPreferencesKey("app_settings_json")
    }

    override suspend fun readSnapshot(): LocalSnapshot? {
        val raw = context.pingDataStore.data.first()[Keys.SNAPSHOT] ?: return null
        return runCatching { json.decodeFromString<LocalSnapshot>(raw) }.getOrNull()
    }

    override suspend fun writeSnapshot(snapshot: LocalSnapshot) {
        val encoded = json.encodeToString(snapshot)
        context.pingDataStore.edit { prefs ->
            prefs[Keys.SNAPSHOT] = encoded
            prefs[Keys.SETTINGS] = json.encodeToString(snapshot.settings)
        }
    }

    override suspend fun readSettings(): AppSettings {
        val raw = context.pingDataStore.data.first()[Keys.SETTINGS] ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
    }

    override suspend fun writeSettings(settings: AppSettings) {
        context.pingDataStore.edit { prefs ->
            prefs[Keys.SETTINGS] = json.encodeToString(settings)
        }
    }

    override suspend fun clearSnapshot() {
        context.pingDataStore.edit { prefs ->
            prefs.remove(Keys.SNAPSHOT)
        }
    }
}
