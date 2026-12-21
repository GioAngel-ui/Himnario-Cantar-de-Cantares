package com.example.data.remote.model

import androidx.annotation.Keep
import com.example.data.model.AnnouncementStory
import com.example.data.model.Estrofa
import com.example.data.model.HymnNumberFormatter
import com.example.data.model.RemoteAppConfig
import com.example.data.model.RemoteAppTheme
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class RemoteStanza(
    val id: String = "",
    val type: String = "verse",
    val label: String = "",
    val text: String = ""
)

@Keep
@IgnoreExtraProperties
data class RemoteHymnDoc(
    val docId: String = "",
    val section: String = "hymns",
    val number: String = "",
    val numberInt: Int = 0,
    val numberSuffix: String = "",
    val title: String = "",
    val category: String = "",
    val stanzas: List<RemoteStanza> = emptyList(),
    val lyricsPlain: String = "",
    val audioUrl: String = "",
    val audioDurationSec: Int = 0,
    val reviewStatus: String = "verified",
    val issueCount: Int = 0,
    val version: Long = 1L,
    val updatedBy: String = "",
    val updatedAtMillis: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class RemoteCatalogMeta(
    val catalogVersion: Long = 0L,
    val themeVersion: Long = 0L,
    val hymnsCount: Int = 0,
    val refrainsCount: Int = 0,
    val chorusesCount: Int = 0,
    val updatedAtMillis: Long = 0L
)

object FirestoreDocParsers {

    fun parseCatalogMeta(doc: DocumentSnapshot): RemoteCatalogMeta {
        val data = doc.data.orEmpty()
        val countsMap = data["counts"] as? Map<*, *>
        return RemoteCatalogMeta(
            catalogVersion = (data["catalogVersion"] as? Number)?.toLong() ?: 0L,
            themeVersion = (data["themeVersion"] as? Number)?.toLong() ?: 0L,
            hymnsCount = (data["hymnsCount"] as? Number)?.toInt()
                ?: (countsMap?.get("hymns") as? Number)?.toInt()
                ?: (data["totalHymns"] as? Number)?.toInt()
                ?: 0,
            refrainsCount = (data["refrainsCount"] as? Number)?.toInt()
                ?: (countsMap?.get("refrains") as? Number)?.toInt()
                ?: (data["totalRefrains"] as? Number)?.toInt()
                ?: 0,
            chorusesCount = (data["chorusesCount"] as? Number)?.toInt()
                ?: (countsMap?.get("choruses") as? Number)?.toInt()
                ?: (data["totalChoruses"] as? Number)?.toInt()
                ?: 0,
            updatedAtMillis = extractTimestampMillis(
                doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            )
        )
    }

    fun parseAppConfig(doc: DocumentSnapshot): RemoteAppConfig {
        val data = doc.data.orEmpty()
        return RemoteAppConfig(
            activeThemeId = (data["activeThemeId"] as? String).orEmpty().trim(),
            cloudflareAudioBaseUrl = (data["cloudflareAudioBaseUrl"] as? String).orEmpty().trim(),
            cloudflareAssetsBaseUrl = (data["cloudflareAssetsBaseUrl"] as? String).orEmpty().trim()
        )
    }

    fun parseAppTheme(doc: DocumentSnapshot, activeThemeId: String): RemoteAppTheme {
        val data = doc.data.orEmpty()
        return RemoteAppTheme(
            id = doc.id,
            name = (data["name"] as? String).orEmpty().ifBlank { doc.id },
            occasion = (data["occasion"] as? String).orEmpty(),
            motto = (data["motto"] as? String).orEmpty(),
            primaryColor = (data["primaryColor"] as? String).orEmpty().ifBlank { "#7B2828" },
            accentColor = (data["accentColor"] as? String).orEmpty().ifBlank { "#8B691E" },
            surfaceMode = (data["surfaceMode"] as? String).orEmpty().ifBlank { "warm" },
            bannerImageUrl = (data["bannerImageUrl"] as? String).orEmpty(),
            logoImageUrl = (data["logoImageUrl"] as? String).orEmpty(),
            announcementText = (data["announcementText"] as? String).orEmpty(),
            isActive = doc.id == activeThemeId
        )
    }

    fun parseHymnDoc(doc: DocumentSnapshot): RemoteHymnDoc {
        val data = doc.data.orEmpty()
        val (resolvedNum, resolvedSuffix) = HymnNumberFormatter.resolveNumberAndSuffix(
            rawNumber = data["number"],
            explicitSuffix = data["numberSuffix"] as? String,
            docId = doc.id
        )
        val formattedNumber = if (resolvedNum > 0) {
            HymnNumberFormatter.formatNumber(resolvedNum, resolvedSuffix)
        } else {
            (data["number"] as? String)?.trim().orEmpty()
        }

        val rawStanzas = data["stanzas"] as? List<*>
        val parsedStanzas = rawStanzas?.mapIndexedNotNull { idx, item ->
            val m = item as? Map<*, *> ?: return@mapIndexedNotNull null
            val text = (m["text"] as? String).orEmpty()
            if (text.isBlank()) return@mapIndexedNotNull null
            RemoteStanza(
                id = (m["id"] as? String).orEmpty().ifBlank { "s_${idx + 1}" },
                type = (m["type"] as? String).orEmpty().ifBlank { "verse" },
                label = (m["label"] as? String).orEmpty(),
                text = text
            )
        }.orEmpty()

        val lyricsPlain = (data["lyricsPlain"] as? String).orEmpty()
        val inferredSection = (data["section"] as? String)?.lowercase()?.trim()?.ifBlank { null }
            ?: when {
                doc.id.startsWith("refrain", ignoreCase = true) -> "refrains"
                doc.id.startsWith("chorus", ignoreCase = true) -> "choruses"
                else -> "hymns"
            }

        val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        return RemoteHymnDoc(
            docId = doc.id,
            section = inferredSection,
            number = formattedNumber,
            numberInt = resolvedNum,
            numberSuffix = resolvedSuffix,
            title = (data["title"] as? String).orEmpty(),
            category = (data["category"] as? String).orEmpty(),
            stanzas = parsedStanzas,
            lyricsPlain = lyricsPlain,
            audioUrl = (data["audioUrl"] as? String).orEmpty().trim(),
            audioDurationSec = (data["audioDurationSec"] as? Number)?.toInt() ?: 0,
            reviewStatus = (data["reviewStatus"] as? String).orEmpty().ifBlank { "verified" },
            issueCount = (data["issueCount"] as? Number)?.toInt() ?: 0,
            version = (data["version"] as? Number)?.toLong() ?: 1L,
            updatedBy = (data["updatedBy"] as? String).orEmpty(),
            updatedAtMillis = extractTimestampMillis(updatedTs)
        )
    }

    fun parseAnnouncement(doc: DocumentSnapshot): AnnouncementStory {
        val data = doc.data.orEmpty()
        val mediaType = (data["mediaType"] as? String)?.trim()?.lowercase()
            ?.takeIf { it in setOf("text", "image", "video") }
            ?: "text"
        val fontStyle = (data["fontStyle"] as? String)?.trim()?.lowercase()
            ?.takeIf { it in setOf("sans", "serif", "bold") }
            ?: "sans"

        val expiresTs = doc.getTimestamp("expiresAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val createdTs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        return AnnouncementStory(
            id = doc.id,
            mediaType = mediaType,
            title = (data["title"] as? String).orEmpty(),
            text = (data["text"] as? String).orEmpty(),
            mediaUrl = (data["mediaUrl"] as? String).orEmpty().trim(),
            attachmentUrl = (data["attachmentUrl"] as? String).orEmpty().trim(),
            attachmentName = (data["attachmentName"] as? String).orEmpty().trim(),
            attachmentSizeLabel = (data["attachmentSizeLabel"] as? String).orEmpty().trim(),
            backgroundColor = (data["backgroundColor"] as? String).orEmpty().trim().ifBlank { "#1F385C" },
            backgroundGradientEnd = (data["backgroundGradientEnd"] as? String).orEmpty().trim(),
            textColor = (data["textColor"] as? String).orEmpty().trim().ifBlank { "#FFFFFF" },
            fontStyle = fontStyle,
            durationHours = (data["durationHours"] as? Number)?.toInt() ?: 24,
            slideDurationSec = ((data["slideDurationSec"] as? Number)?.toInt() ?: 7).coerceIn(3, 60),
            isActive = (data["isActive"] as? Boolean) ?: false,
            expiresAtMillis = extractTimestampMillis(expiresTs),
            createdAtMillis = extractTimestampMillis(createdTs),
            updatedAtMillis = extractTimestampMillis(updatedTs)
        )
    }

    fun toEstrofas(remote: RemoteHymnDoc): List<Estrofa> {
        if (remote.stanzas.isNotEmpty()) {
            var verseCounter = 0
            return remote.stanzas.map { st ->
                val isChorus = st.type.equals("chorus", ignoreCase = true) ||
                    st.type.equals("coro", ignoreCase = true) ||
                    st.type.equals("refrain", ignoreCase = true) ||
                    st.label.contains("coro", ignoreCase = true)
                val exactLabel = when {
                    st.label.isNotEmpty() -> st.label
                    isChorus -> "CORO"
                    else -> (++verseCounter).toString()
                }
                Estrofa(
                    numero_estrofa = exactLabel,
                    texto = st.text,
                    es_coro = isChorus
                )
            }
        }

        if (remote.lyricsPlain.isBlank()) return emptyList()
        val blocks = remote.lyricsPlain.split(Regex("\\n\\s*\\n"))
            .filter { it.isNotBlank() }
        var verseCounter = 0
        return blocks.map { block ->
            val firstLine = block.lineSequence().firstOrNull().orEmpty().trim()
            val isChorus = firstLine.startsWith("CORO", ignoreCase = true)
            val body = if (isChorus && firstLine.length <= 8) {
                block.lineSequence().drop(1).joinToString("\n").ifBlank { block }
            } else {
                block
            }
            Estrofa(
                numero_estrofa = if (isChorus) firstLine.removeSuffix(":").ifBlank { "CORO" } else (++verseCounter).toString(),
                texto = body,
                es_coro = isChorus
            )
        }
    }

    fun resolveMediaUrl(rawUrl: String, baseUrl: String): String {
        val clean = rawUrl.trim()
        if (clean.isEmpty()) return ""
        if (clean.startsWith("https://", ignoreCase = true) || clean.startsWith("http://", ignoreCase = true)) {
            return clean
        }
        val cleanBase = baseUrl.trim().trimEnd('/')
        if (cleanBase.isEmpty()) return clean
        return "$cleanBase/${clean.trimStart('/')}"
    }

    private fun extractTimestampMillis(ts: Timestamp?): Long {
        return ts?.toDate()?.time ?: 0L
    }
}
