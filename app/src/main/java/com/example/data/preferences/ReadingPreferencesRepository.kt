package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.compose.runtime.Immutable
import com.example.data.model.RemoteAppConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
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
    ATARDECER_TEMPLO(5, "Atardecer del Templo", "Azul crepúsculo y luz ámbar"),
    PERGAMINO(0, "Vino y Pergamino", "Tono clásico del himnario"),
    AZUL_NOCHE(1, "Azul Celestial", "Sereno con acentos zafiro"),
    OLIVO_PAZ(2, "Verde Olivo", "Suave y natural para lectura"),
    MARFIL_DORADO(3, "Marfil Dorado", "Luminoso con detalles en oro"),
    SEPIA_ANTIGUO(4, "Sepia Cálido", "Descanso visual prolongado"),
    ESMERALDA(6, "Esmeralda", "Santuario profundo y dorado"),
    PURPURA_REAL(7, "Púrpura Real", "Ciruela imperial con marfil"),
    TERRACOTA(8, "Terracota", "Arcilla cálida y arena suave"),
    OBSIDIANA_COBRE(9, "Grafito y Cobre", "Minimalista de alto contraste");

    companion object {
        fun fromCode(code: Int): AppThemePalette =
            entries.firstOrNull { it.code == code } ?: ATARDECER_TEMPLO
    }
}

enum class LyricsTextAlignment(val code: Int, val label: String) {
    START(0, "Izquierda"),
    CENTER(1, "Centrado"),
    END(2, "Derecha");

    companion object {
        fun fromCode(code: Int): LyricsTextAlignment =
            entries.firstOrNull { it.code == code } ?: START
    }
}

@Immutable
data class ReadingPreferences(
    val fontSizeSp: Float = 20f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: AppThemePalette = AppThemePalette.ATARDECER_TEMPLO,
    val useRemoteTheme: Boolean = true,
    val keepScreenOn: Boolean = true,
    val openInFullscreen: Boolean = false,
    val lyricsAlignment: LyricsTextAlignment = LyricsTextAlignment.START
)

@Immutable
data class SyncMetadataPrefs(
    val catalogVersion: Long = 0L,
    val themeVersion: Long = 0L,
    val lastSyncMillis: Long = 0L,
    val appConfig: RemoteAppConfig = RemoteAppConfig()
)

class ReadingPreferencesRepository(private val context: Context) {
    private object Keys {
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val THEME_MODE = intPreferencesKey("theme_mode")
        val THEME_PALETTE = intPreferencesKey("theme_palette")
        val USE_REMOTE_THEME = booleanPreferencesKey("use_remote_theme")
        val CATALOG_VERSION = intPreferencesKey("catalog_version")
        val REMOTE_CATALOG_VERSION = longPreferencesKey("remote_catalog_version")
        val REMOTE_THEME_VERSION = longPreferencesKey("remote_theme_version")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val CLOUDFLARE_AUDIO_BASE_URL = stringPreferencesKey("cloudflare_audio_base_url")
        val CLOUDFLARE_ASSETS_BASE_URL = stringPreferencesKey("cloudflare_assets_base_url")
        val CLOUDFLARE_UPLOAD_WORKER_URL = stringPreferencesKey("cloudflare_upload_worker_url")
        val SEEN_ANNOUNCEMENT_IDS = stringSetPreferencesKey("seen_announcement_ids")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val OPEN_IN_FULLSCREEN = booleanPreferencesKey("open_in_fullscreen")
        val LYRICS_ALIGNMENT = intPreferencesKey("lyrics_text_alignment")
    }

    val preferences: Flow<ReadingPreferences> = context.readingDataStore.data.map { prefs ->
        ReadingPreferences(
            fontSizeSp = (prefs[Keys.FONT_SIZE_SP] ?: 20f).coerceIn(14f, 38f),
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.code),
            themePalette = AppThemePalette.fromCode(
                prefs[Keys.THEME_PALETTE] ?: AppThemePalette.ATARDECER_TEMPLO.code
            ),
            useRemoteTheme = prefs[Keys.USE_REMOTE_THEME] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            openInFullscreen = prefs[Keys.OPEN_IN_FULLSCREEN] ?: false,
            lyricsAlignment = LyricsTextAlignment.fromCode(
                prefs[Keys.LYRICS_ALIGNMENT] ?: LyricsTextAlignment.START.code
            )
        )
    }.distinctUntilChanged()

    val catalogVersion: Flow<Int> = context.readingDataStore.data.map { prefs ->
        prefs[Keys.CATALOG_VERSION] ?: 0
    }.distinctUntilChanged()

    val syncMetadata: Flow<SyncMetadataPrefs> = context.readingDataStore.data.map { prefs ->
        SyncMetadataPrefs(
            catalogVersion = prefs[Keys.REMOTE_CATALOG_VERSION] ?: 0L,
            themeVersion = prefs[Keys.REMOTE_THEME_VERSION] ?: 0L,
            lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
            appConfig = RemoteAppConfig(
                activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: "",
                cloudflareAudioBaseUrl = prefs[Keys.CLOUDFLARE_AUDIO_BASE_URL] ?: "",
                cloudflareAssetsBaseUrl = prefs[Keys.CLOUDFLARE_ASSETS_BASE_URL] ?: ""
            )
        )
    }.distinctUntilChanged()

    val seenAnnouncementIds: Flow<Set<String>> = context.readingDataStore.data.map { prefs ->
        prefs[Keys.SEEN_ANNOUNCEMENT_IDS] ?: emptySet()
    }.distinctUntilChanged()

    val cloudflareUploadWorkerUrl: Flow<String> = context.readingDataStore.data.map { prefs ->
        prefs[Keys.CLOUDFLARE_UPLOAD_WORKER_URL].orEmpty()
    }.distinctUntilChanged()

    suspend fun setCloudflareUploadWorkerUrl(url: String) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.CLOUDFLARE_UPLOAD_WORKER_URL] = url.trim()
        }
    }

    suspend fun markAnnouncementSeen(announcementId: String) {
        val cleanId = announcementId.trim()
        if (cleanId.isEmpty()) return
        context.readingDataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_ANNOUNCEMENT_IDS] ?: emptySet()
            if (cleanId !in current) {
                // Conservamos un conjunto acotado para evitar crecimiento indefinido
                val updated = (current + cleanId).toList().takeLast(200).toSet()
                prefs[Keys.SEEN_ANNOUNCEMENT_IDS] = updated
            }
        }
    }

    suspend fun setCatalogVersion(version: Int) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.CATALOG_VERSION] = version
        }
    }

    suspend fun updateRemoteSyncMetadata(
        catalogVersion: Long? = null,
        themeVersion: Long? = null,
        lastSyncMillis: Long? = null,
        appConfig: RemoteAppConfig? = null
    ) {
        context.readingDataStore.edit { prefs ->
            catalogVersion?.let { prefs[Keys.REMOTE_CATALOG_VERSION] = it }
            themeVersion?.let { prefs[Keys.REMOTE_THEME_VERSION] = it }
            lastSyncMillis?.let { prefs[Keys.LAST_SYNC_MILLIS] = it }
            appConfig?.let { cfg ->
                prefs[Keys.ACTIVE_THEME_ID] = cfg.activeThemeId
                prefs[Keys.CLOUDFLARE_AUDIO_BASE_URL] = cfg.cloudflareAudioBaseUrl
                prefs[Keys.CLOUDFLARE_ASSETS_BASE_URL] = cfg.cloudflareAssetsBaseUrl
            }
        }
    }

    suspend fun clearSyncVersionCache() {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.REMOTE_CATALOG_VERSION] = 0L
            prefs[Keys.REMOTE_THEME_VERSION] = 0L
            prefs[Keys.LAST_SYNC_MILLIS] = 0L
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
            prefs[Keys.USE_REMOTE_THEME] = false
        }
    }

    suspend fun setUseRemoteTheme(useRemote: Boolean) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.USE_REMOTE_THEME] = useRemote
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.KEEP_SCREEN_ON] = enabled
        }
    }

    suspend fun setOpenInFullscreen(enabled: Boolean) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.OPEN_IN_FULLSCREEN] = enabled
        }
    }

    suspend fun setLyricsAlignment(alignment: LyricsTextAlignment) {
        context.readingDataStore.edit { prefs ->
            prefs[Keys.LYRICS_ALIGNMENT] = alignment.code
        }
    }
}

