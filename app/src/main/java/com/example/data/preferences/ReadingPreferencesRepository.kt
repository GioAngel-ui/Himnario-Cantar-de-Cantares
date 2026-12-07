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

enum class ThemeMode(val code: Int, val label: String) {
    SYSTEM(0, "Sistema"),
    LIGHT(1, "Claro"),
    DARK(2, "Oscuro");

    companion object {
        fun fromCode(code: Int): ThemeMode = entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class AppThemePalette(val code: Int, val displayName: String, val subtitle: String) {
    PERGAMINO(0, "Pergamino y Vino", "Tono clásico del himnario"),
    AZUL_NOCHE(1, "Azul Celestial", "Sereno con acentos zafiro"),
    OLIVO_PAZ(2, "Verde Olivo", "Suave y natural para lectura"),
    MARFIL_DORADO(3, "Marfil Dorado", "Luminoso con detalles en oro"),
    SEPIA_ANTIGUO(4, "Sepia Cálido", "Descanso visual prolongado");

    companion object {
        fun fromCode(code: Int): AppThemePalette =
            entries.firstOrNull { it.code == code } ?: PERGAMINO
    }
}

data class ReadingPreferences(
    val fontSizeSp: Float = 20f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: AppThemePalette = AppThemePalette.PERGAMINO
)

class ReadingPreferencesRepository(private val context: Context) {
    private object Keys {
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val THEME_MODE = intPreferencesKey("theme_mode")
        val THEME_PALETTE = intPreferencesKey("theme_palette")
        val CATALOG_VERSION = intPreferencesKey("catalog_version")
    }

    val preferences: Flow<ReadingPreferences> = context.readingDataStore.data.map { prefs ->
        ReadingPreferences(
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 20f).coerceIn(14f, 38f),
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.code),
            themePalette = AppThemePalette.fromCode(
                prefs[Keys.THEME_PALETTE] ?: AppThemePalette.PERGAMINO.code
            )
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

    suspend fun setThemePalette(palette: AppThemePalette) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.THEME_PALETTE] = palette.code
        }
    }
}
