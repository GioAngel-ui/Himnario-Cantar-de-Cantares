package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.readingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "reading_preferences"
)

enum class ThemeMode(val code: Int) {
    SYSTEM(0),
    LIGHT(1),
    DARK(2);

    companion object {
        fun fromCode(code: Int): ThemeMode = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

data class ReadingPreferences(
    val fontSizeSp: Float = 20f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

class ReadingPreferencesRepository(private val context: Context) {
    private object Keys {
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val THEME_MODE = intPreferencesKey("theme_mode")
        val CATALOG_VERSION = intPreferencesKey("catalog_version")
    }

    val preferences: Flow<ReadingPreferences> = context.readingDataStore.data.map { prefs ->
        ReadingPreferences(
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 20f).coerceIn(14f, 38f),
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.code)
        )
    }

    val catalogVersion: Flow<Int> = context.readingDataStore.data.map { prefs ->
        prefs[Keys.CATALOG_VERSION] ?: 0
    }

    suspend fun setCatalogVersion(version: Int) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.CATALOG_VERSION] = version
        }
    }

    suspend fun setFontSize(sizeSp: Float) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(14f, 38f)
        }
    }

    suspend fun adjustFontSize(delta: Float) {
        context.readingDataStore.edit { prefs ->
            val current = prefs[Keys.FONT_SIZE_SP] ?: 20f
            prefs[Keys.FONT_SIZE_SP] = (current + delta).coerceIn(14f, 38f)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.code
        }
    }
}
