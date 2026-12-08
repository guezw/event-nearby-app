package ru.eventnearby.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class AppSettingsStore(private val context: Context) {

    @Volatile
    var themeMode: ThemeMode = ThemeMode.SYSTEM
        private set

    @Volatile
    var radiusKm: Float = 5f
        private set

    private val themeKey = stringPreferencesKey("theme_mode")
    private val radiusKey = floatPreferencesKey("radius_km")

    suspend fun load() {
        val prefs = context.settingsDataStore.data.first()
        themeMode = runCatching {
            ThemeMode.valueOf(prefs[themeKey] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)
        radiusKm = prefs[radiusKey] ?: 5f
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        themeMode = mode
        context.settingsDataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setRadiusKm(km: Float) {
        radiusKm = km
        context.settingsDataStore.edit { it[radiusKey] = km }
    }
}