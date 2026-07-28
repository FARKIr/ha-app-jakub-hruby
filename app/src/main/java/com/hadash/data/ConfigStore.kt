package com.hadash.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hadash.data.model.AppConfig
import com.hadash.data.model.HaConnection
import com.hadash.data.net.HaJson
import com.hadash.data.net.HaJsonPretty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.preferences: DataStore<Preferences> by preferencesDataStore(name = "hadash")

/**
 * Persists the connection and the whole dashboard configuration as JSON in
 * app-private storage. Keeping it as one document makes export / import and
 * config migrations trivial.
 */
class ConfigStore(private val context: Context) {

    val connection: Flow<HaConnection> = context.preferences.data.map { prefs ->
        prefs[KEY_CONNECTION]?.let { raw ->
            runCatching { HaJson.decodeFromString(HaConnection.serializer(), raw) }.getOrNull()
        } ?: HaConnection()
    }

    val config: Flow<AppConfig> = context.preferences.data.map { prefs ->
        prefs[KEY_CONFIG]?.let { raw ->
            runCatching { HaJson.decodeFromString(AppConfig.serializer(), raw) }.getOrNull()
        } ?: DefaultConfig.starter()
    }

    suspend fun saveConnection(connection: HaConnection) {
        context.preferences.edit { prefs ->
            prefs[KEY_CONNECTION] = HaJson.encodeToString(HaConnection.serializer(), connection)
        }
    }

    suspend fun saveConfig(config: AppConfig) {
        context.preferences.edit { prefs ->
            prefs[KEY_CONFIG] = HaJson.encodeToString(AppConfig.serializer(), config)
        }
    }

    suspend fun clearAll() {
        context.preferences.edit { it.clear() }
    }

    fun export(config: AppConfig): String = HaJsonPretty.encodeToString(AppConfig.serializer(), config)

    fun import(raw: String): Result<AppConfig> = runCatching {
        HaJson.decodeFromString(AppConfig.serializer(), raw)
    }

    private companion object {
        val KEY_CONNECTION = stringPreferencesKey("connection")
        val KEY_CONFIG = stringPreferencesKey("config")
    }
}

/** The dashboard a fresh install starts with. */
object DefaultConfig {
    fun starter(): AppConfig = AppConfig()
}
