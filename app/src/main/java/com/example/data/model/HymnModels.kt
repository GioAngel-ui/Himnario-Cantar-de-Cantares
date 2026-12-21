package com.example.data.model

import androidx.compose.runtime.Immutable
import com.squareup.moshi.JsonClass

@Immutable
@JsonClass(generateAdapter = true)
data class Estrofa(
    val numero_estrofa: String,
    val texto: String,
    val es_coro: Boolean
)

@Immutable
@JsonClass(generateAdapter = true)
data class PortadaInfo(
    val titulo: String,
    val subtitulo: String,
    val templo: String,
    val epigrafe_cita: String,
    val epigrafe_referencia: String,
    val historia: String,
    val creditos_autor: String,
    val creditos_app: String = "",
    val contacto: String,
    val sitio_web: String,
    val agradecimientos: List<String>,
    val nota_adicional: String = ""
)

@Immutable
@JsonClass(generateAdapter = true)
data class Estribillo(
    val numero: Int,
    val titulo: String,
    val subtitulo: String = "",
    val letra: String,
    val docId: String = "",
    val numberSuffix: String = "",
    val audioUrl: String = "",
    val audioDurationSec: Int = 0,
    val reviewStatus: String = "verified",
    val version: Long = 1L
) {
    val displayNumber: String
        get() = HymnNumberFormatter.formatNumber(numero, numberSuffix)
}

@Immutable
@JsonClass(generateAdapter = true)
data class ZonaObispado(
    val numero: Int,
    val nombre: String
)

@Immutable
@JsonClass(generateAdapter = true)
data class SeccionDoctrinal(
    val titulo: String,
    val contenido: String
)

@Immutable
@JsonClass(generateAdapter = true)
data class InformacionInicial(
    val titulo_oficial: String,
    val templo_nombre: String,
    val templo_cita: String,
    val proposito_alabanza: String,
    val alabanza_cita_texto: String,
    val alabanza_cita_referencia: String,
    val directorio_titulo: String,
    val zonas: List<ZonaObispado>,
    val secciones_doctrinales: List<SeccionDoctrinal>,
    val colofon_estribillos: String = ""
)

@JsonClass(generateAdapter = true)
data class CantoJson(
    val id: Int,
    val numero: String,
    val titulo: String,
    val letra_completa: List<Estrofa>,
    val tags: List<String> = emptyList(),
    val favoritos: Boolean = false,
    val veces_usado: Int = 0
)

@JsonClass(generateAdapter = true)
data class HimnarioBundleJson(
    val version: Int = 1,
    val portada: PortadaInfo? = null,
    val cantos: List<CantoJson>,
    val estribillos: List<Estribillo> = emptyList(),
    val informacion_inicial: InformacionInicial? = null
)

@Immutable
data class Canto(
    val id: Int,
    val numero: String,
    val numeroBase: Int,
    val numberSuffix: String = "",
    val titulo: String,
    val letra_completa: List<Estrofa>,
    val tags: List<String> = emptyList(),
    val favoritos: Boolean = false,
    val veces_usado: Int = 0,
    val docId: String = "",
    val category: String = "",
    val audioUrl: String = "",
    val audioDurationSec: Int = 0,
    val reviewStatus: String = "verified",
    val version: Long = 1L
) {
    val displayNumber: String
        get() = if (numeroBase > 0) {
            HymnNumberFormatter.formatNumber(numeroBase, numberSuffix)
        } else {
            HymnNumberFormatter.formatNumber(numero, numberSuffix)
        }
}

@Immutable
data class Corito(
    val docId: String,
    val numero: String,
    val numeroBase: Int,
    val numberSuffix: String = "",
    val titulo: String,
    val category: String = "",
    val letra_completa: List<Estrofa> = emptyList(),
    val lyricsPlain: String = "",
    val audioUrl: String = "",
    val audioDurationSec: Int = 0,
    val reviewStatus: String = "verified",
    val version: Long = 1L,
    val favoritos: Boolean = false,
    val veces_usado: Int = 0
) {
    val displayNumber: String
        get() = if (numeroBase > 0) {
            HymnNumberFormatter.formatNumber(numeroBase, numberSuffix)
        } else {
            HymnNumberFormatter.formatNumber(numero, numberSuffix)
        }
}

@Immutable
data class AnnouncementStory(
    val id: String,
    val mediaType: String = "text", // "text" | "image" | "video"
    val title: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val attachmentUrl: String = "",
    val attachmentName: String = "",
    val attachmentSizeLabel: String = "",
    val backgroundColor: String = "#1F385C",
    val backgroundGradientEnd: String = "",
    val textColor: String = "#FFFFFF",
    val fontStyle: String = "sans", // "sans" | "serif" | "bold"
    val durationHours: Int = 24,
    val slideDurationSec: Int = 7,
    val isActive: Boolean = true,
    val expiresAtMillis: Long = 0L,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
) {
    fun isCurrentlyValid(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isActive && expiresAtMillis > nowMillis
    }
}

@Immutable
data class RemoteAppTheme(
    val id: String,
    val name: String,
    val occasion: String = "",
    val motto: String = "",
    val primaryColor: String = "#7B2828",
    val accentColor: String = "#8B691E",
    val surfaceMode: String = "warm",
    val bannerImageUrl: String = "",
    val logoImageUrl: String = "",
    val announcementText: String = "",
    val isActive: Boolean = false
)

@Immutable
data class RemoteAppConfig(
    val activeThemeId: String = "",
    val cloudflareAudioBaseUrl: String = "",
    val cloudflareAssetsBaseUrl: String = ""
)

@Immutable
data class AudioCacheItem(
    val docId: String,
    val audioUrl: String,
    val localFilePath: String,
    val sizeBytes: Long,
    val contentVersion: Long,
    val downloadedAtMillis: Long
)

@Immutable
data class HistorialItem(
    val id: Long,
    val cantoId: Int,
    val docId: String = "",
    val numero: String,
    val titulo: String,
    val timestampMillis: Long
)

enum class SyncPhase {
    IDLE,
    CHECKING,
    INITIAL_SYNCING,
    UPDATING,
    OFFLINE_INITIAL_REQUIRED,
    SUCCESS,
    ERROR
}

@Immutable
data class SyncUiState(
    val phase: SyncPhase = SyncPhase.IDLE,
    val progress: Float = 0f,
    val statusMessage: String = "",
    val lastSyncMillis: Long = 0L,
    val catalogVersion: Long = 0L,
    val themeVersion: Long = 0L,
    val isOnline: Boolean = true,
    val errorDetail: String? = null
)

@Immutable
data class HymnPlaylistEntry(
    val playlistId: Long,
    val songDocId: String,
    val section: String, // "hymns" | "refrains" | "choruses"
    val addedAtMillis: Long = 0L,
    val sortOrder: Int = 0
)

@Immutable
data class HymnPlaylist(
    val id: Long,
    val name: String,
    val entries: List<HymnPlaylistEntry> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

