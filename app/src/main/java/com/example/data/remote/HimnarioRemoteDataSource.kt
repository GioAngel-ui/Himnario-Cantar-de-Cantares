package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AnnouncementStory
import com.example.data.model.Estrofa
import com.example.data.model.HymnNumberFormatter
import com.example.data.model.RemoteAppConfig
import com.example.data.model.RemoteAppTheme
import com.example.data.remote.model.FirestoreDocParsers
import com.example.data.remote.model.RemoteCatalogMeta
import com.example.data.remote.model.RemoteHymnDoc
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Date

class HimnarioRemoteDataSource(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            FirebaseApp.getInstance(),
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        const val SUPERADMIN_EMAIL = "giovanniangeliturralde@gmail.com"
        const val COL_HYMNS = "hymns"
        const val COL_CATALOG_META = "catalogMeta"
        const val DOC_HYMNAL_META = "hymnal"
        const val COL_APP_CONFIG = "appConfig"
        const val DOC_ACTIVE_CONFIG = "active"
        const val COL_APP_THEMES = "appThemes"
        const val COL_ADMINS = "admins"
        const val COL_ANNOUNCEMENTS = "announcements"
    }

    /**
     * Consulta ligera de 1 sola lectura al puntero de sincronización /catalogMeta/hymnal.
     */
    suspend fun fetchCatalogMeta(): Result<RemoteCatalogMeta?> {
        val path = "$COL_CATALOG_META/$DOC_HYMNAL_META"
        return try {
            val snap = db.collection(COL_CATALOG_META).document(DOC_HYMNAL_META).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(FirestoreDocParsers.parseCatalogMeta(snap))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAppConfig(): Result<RemoteAppConfig?> {
        val path = "$COL_APP_CONFIG/$DOC_ACTIVE_CONFIG"
        return try {
            val snap = db.collection(COL_APP_CONFIG).document(DOC_ACTIVE_CONFIG).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(FirestoreDocParsers.parseAppConfig(snap))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAppThemes(activeThemeId: String): Result<List<RemoteAppTheme>> {
        return try {
            val snap = db.collection(COL_APP_THEMES).get().await()
            val themes = snap.documents.map { doc ->
                FirestoreDocParsers.parseAppTheme(doc, activeThemeId)
            }
            Result.success(themes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COL_APP_THEMES)
            Result.failure(e)
        }
    }

    suspend fun fetchAppThemeById(themeId: String): Result<RemoteAppTheme?> {
        if (themeId.isBlank()) return Result.success(null)
        val path = "$COL_APP_THEMES/$themeId"
        return try {
            val snap = db.collection(COL_APP_THEMES).document(themeId).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(FirestoreDocParsers.parseAppTheme(snap, themeId))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAllHymns(): Result<List<RemoteHymnDoc>> {
        return try {
            val snap = db.collection(COL_HYMNS).get().await()
            val docs = snap.documents.map { FirestoreDocParsers.parseHymnDoc(it) }
            Result.success(docs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COL_HYMNS)
            Result.failure(e)
        }
    }

    suspend fun fetchUpdatedHymnsSinceTimestamp(lastSyncMillis: Long): Result<List<RemoteHymnDoc>> {
        val safeMillis = (lastSyncMillis - 2_000L).coerceAtLeast(0L)
        val sinceTs = Timestamp(Date(safeMillis))
        return try {
            val snap = db.collection(COL_HYMNS)
                .whereGreaterThanOrEqualTo("updatedAt", sinceTs)
                .get()
                .await()
            val docs = snap.documents.map { FirestoreDocParsers.parseHymnDoc(it) }
            Result.success(docs)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "$COL_HYMNS?updatedAt>=$safeMillis")
            Result.failure(e)
        }
    }

    /**
     * Consulta ligera sin índice compuesto en /announcements:
     * ordena por createdAt descendente con límite de 20 y filtra vigentes en el cliente
     * (isActive == true && expiresAtMillis > now).
     */
    suspend fun fetchActiveAnnouncements(): Result<List<AnnouncementStory>> {
        return try {
            val snap = db.collection(COL_ANNOUNCEMENTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .get()
                .await()
            val nowMillis = System.currentTimeMillis()
            val validStories = snap.documents
                .map { FirestoreDocParsers.parseAnnouncement(it) }
                .filter { it.isCurrentlyValid(nowMillis) }
            Result.success(validStories)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COL_ANNOUNCEMENTS)
            Result.failure(e)
        }
    }

    /**
     * Lectura administrativa de los últimos 30 avisos/historias en /announcements
     * (incluye vigentes, pausados y expirados para gestionarlos desde el Modo Administrador).
     */
    suspend fun fetchAdminAnnouncements(): Result<List<AnnouncementStory>> {
        return try {
            val snap = db.collection(COL_ANNOUNCEMENTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .await()
            val stories = snap.documents.map { FirestoreDocParsers.parseAnnouncement(it) }
            Result.success(stories)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, COL_ANNOUNCEMENTS)
            Result.failure(e)
        }
    }

    /**
     * Crea o actualiza un aviso temporal en /announcements/{announcementId} siguiendo
     * exactamente el esquema de la colección.
     */
    suspend fun adminSaveAnnouncement(
        story: AnnouncementStory,
        isNew: Boolean,
        recalculateExpiry: Boolean
    ): Result<String> {
        val docRef = if (isNew || story.id.isBlank()) {
            db.collection(COL_ANNOUNCEMENTS).document()
        } else {
            db.collection(COL_ANNOUNCEMENTS).document(story.id.trim())
        }
        val path = "$COL_ANNOUNCEMENTS/${docRef.id}"
        return try {
            val user = requireAuthenticatedAdmin()
            require(docRef.id.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "ID de aviso inválido."
            }

            val cleanMediaType = story.mediaType.trim().lowercase()
                .takeIf { it in setOf("text", "image", "video") } ?: "text"
            val cleanTitle = story.title.trim().take(100)
            val cleanText = story.text.trim().take(1000)
            val cleanMediaUrl = if (cleanMediaType == "text") "" else story.mediaUrl.trim().take(1000)
            val cleanAttachmentUrl = story.attachmentUrl.trim().take(1000)
            val cleanAttachmentName = if (cleanAttachmentUrl.isNotEmpty()) {
                story.attachmentName.trim().take(120)
            } else {
                ""
            }
            val cleanAttachmentSize = if (cleanAttachmentUrl.isNotEmpty()) {
                story.attachmentSizeLabel.trim().take(32)
            } else {
                ""
            }
            val cleanBg = sanitizeHexColor(story.backgroundColor, "#1F385C")
            val cleanBgEnd = if (story.backgroundGradientEnd.isBlank()) {
                ""
            } else {
                sanitizeHexColor(story.backgroundGradientEnd, "")
            }
            val cleanTextColor = sanitizeHexColor(story.textColor, "#FFFFFF")
            val cleanFontStyle = story.fontStyle.trim().lowercase()
                .takeIf { it in setOf("sans", "serif", "bold") } ?: "sans"
            val validDurationHours = story.durationHours.coerceIn(1, 720)
            val validSlideSec = story.slideDurationSec.coerceIn(3, 60)

            if (cleanMediaType == "text") {
                require(cleanText.isNotEmpty() || cleanAttachmentUrl.isNotEmpty()) {
                    "Escribe un mensaje principal para la historia de texto."
                }
            } else {
                require(cleanMediaUrl.startsWith("https://", ignoreCase = true)) {
                    "Sube un archivo multimedia o ingresa una URL HTTPS válida."
                }
            }

            if (cleanAttachmentUrl.isNotEmpty()) {
                require(cleanAttachmentUrl.startsWith("https://", ignoreCase = true)) {
                    "La URL del archivo adjunto debe iniciar con https://."
                }
            }

            val nowMillis = System.currentTimeMillis()
            val expiresMillis = if (isNew || recalculateExpiry || story.expiresAtMillis <= nowMillis) {
                nowMillis + validDurationHours * 3_600_000L
            } else {
                story.expiresAtMillis
            }

            // Alineado 1:1 con isValidAnnouncement() en firestore.rules (18 campos exactos en create)
            val payload = mutableMapOf<String, Any>(
                "mediaType" to cleanMediaType,
                "title" to cleanTitle,
                "text" to cleanText,
                "mediaUrl" to cleanMediaUrl,
                "attachmentUrl" to cleanAttachmentUrl,
                "attachmentName" to cleanAttachmentName,
                "attachmentSizeLabel" to cleanAttachmentSize,
                "backgroundColor" to cleanBg,
                "backgroundGradientEnd" to cleanBgEnd,
                "textColor" to cleanTextColor,
                "fontStyle" to cleanFontStyle,
                "durationHours" to validDurationHours,
                "slideDurationSec" to validSlideSec,
                "isActive" to story.isActive,
                "expiresAt" to Timestamp(Date(expiresMillis)),
                "updatedBy" to user.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (isNew || story.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                val snap = docRef.get().await()
                if (snap.exists()) {
                    docRef.update(payload).await()
                } else {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    docRef.set(payload).await()
                }
            }

            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleAnnouncementActive(announcementId: String, isActive: Boolean): Result<Unit> {
        val cleanId = announcementId.trim()
        val path = "$COL_ANNOUNCEMENTS/$cleanId"
        return try {
            val user = requireAuthenticatedAdmin()
            require(cleanId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "ID de aviso inválido." }
            db.collection(COL_ANNOUNCEMENTS).document(cleanId)
                .update(
                    mapOf(
                        "isActive" to isActive,
                        "updatedBy" to user.uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteAnnouncement(announcementId: String): Result<Unit> {
        val cleanId = announcementId.trim()
        val path = "$COL_ANNOUNCEMENTS/$cleanId"
        return try {
            requireAuthenticatedAdmin()
            require(cleanId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "ID de aviso inválido." }
            db.collection(COL_ANNOUNCEMENTS).document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeHexColor(raw: String, fallback: String): String {
        val clean = raw.trim().uppercase()
        val normalized = if (clean.startsWith("#")) clean else "#$clean"
        return if (normalized.matches(Regex("^#[0-9A-F]{6}$"))) normalized else fallback
    }

    /**
     * Valida si el usuario autenticado con Google Sign-In tiene permisos de administrador:
     * superadministrador (giovanniangeliturralde@gmail.com) o existencia de /admins/{uid}.
     */
    suspend fun checkIsAdmin(user: FirebaseUser): Result<Boolean> {
        if (user.email.equals(SUPERADMIN_EMAIL, ignoreCase = true)) {
            return Result.success(true)
        }
        val path = "$COL_ADMINS/${user.uid}"
        return try {
            val snap = db.collection(COL_ADMINS).document(user.uid).get().await()
            Result.success(snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    private fun requireAuthenticatedAdmin(): FirebaseUser {
        return auth.currentUser
            ?: throw IllegalStateException("Debes iniciar sesión con Google como administrador.")
    }

    /**
     * Crea o actualiza un himno, estribillo o corito en /hymns/{docId} cumpliendo
     * estrictamente todas las validaciones de firestore.rules (number: Int, updatedBy: uid,
     * createdAt inmutable, stanzas válidas y /catalogMeta/hymnal completo).
     */
    suspend fun adminSaveHymn(
        docId: String,
        section: String,
        number: String,
        title: String,
        category: String,
        estrofas: List<Estrofa>,
        audioUrl: String,
        audioDurationSec: Int,
        reviewStatus: String,
        nextVersion: Long,
        isNew: Boolean,
        numberSuffix: String = ""
    ): Result<Unit> {
        val path = "$COL_HYMNS/$docId"
        return try {
            val user = requireAuthenticatedAdmin()
            val cleanDocId = docId.trim()
            val cleanSection = section.trim().lowercase()
            val cleanTitle = title.trim()
            val cleanCategory = category.trim().take(80)
            val cleanAudioUrl = audioUrl.trim()

            require(cleanDocId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "ID de documento inválido (solo letras, números, guion y guion bajo)."
            }
            require(cleanSection in setOf("hymns", "refrains", "choruses")) {
                "Apartado inválido: $cleanSection"
            }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 200) {
                "El título debe tener entre 1 y 200 caracteres."
            }
            require(
                cleanAudioUrl.isEmpty() ||
                    (cleanAudioUrl.length <= 1000 && cleanAudioUrl.startsWith("https://", ignoreCase = true))
            ) {
                "La URL de audio debe iniciar con https:// o dejarse vacía."
            }

            val (resolvedNum, resolvedSuffix) = HymnNumberFormatter.resolveNumberAndSuffix(
                rawNumber = number,
                explicitSuffix = numberSuffix,
                docId = cleanDocId
            )
            val validNumber = resolvedNum.coerceIn(1, 9999)
            val cleanSuffix = HymnNumberFormatter.normalizeSuffix(resolvedSuffix)

            val nonBlankEstrofas = estrofas.filter { it.texto.isNotBlank() }.take(40)
            require(nonBlankEstrofas.isNotEmpty()) {
                "La letra debe tener al menos una estrofa."
            }

            val stanzasPayload = nonBlankEstrofas.mapIndexed { idx, st ->
                val rawLabel = st.numero_estrofa.trim()
                val label = when {
                    st.es_coro -> rawLabel.ifBlank { "Coro" }
                    rawLabel.isEmpty() -> "Estrofa ${idx + 1}"
                    rawLabel.all { it.isDigit() } -> "Estrofa $rawLabel"
                    else -> rawLabel
                }.take(60)
                mapOf(
                    "id" to "s_${idx + 1}",
                    "type" to if (st.es_coro) "chorus" else "verse",
                    "label" to label,
                    "text" to st.texto.trim().take(3000)
                )
            }

            val lyricsPlain = nonBlankEstrofas.joinToString("\n\n") { st ->
                if (st.es_coro) "CORO:\n${st.texto.trim()}" else st.texto.trim()
            }.take(15000)
            require(lyricsPlain.isNotBlank()) { "La letra no puede estar vacía." }

            val validReviewStatus = if (reviewStatus in setOf("pending", "needs_fix", "verified")) {
                reviewStatus
            } else {
                "verified"
            }
            val validDuration = audioDurationSec.coerceIn(0, 3600)
            val validVersion = nextVersion.coerceIn(1L, 1_000_000L).toInt()

            val docRef = db.collection(COL_HYMNS).document(cleanDocId)
            val existingSnap = docRef.get().await()
            val actuallyExists = existingSnap.exists()

            val existingIssueCount = (existingSnap.get("issueCount") as? Number)?.toInt()?.coerceIn(0, 500) ?: 0
            val existingDocVersion = (existingSnap.get("version") as? Number)?.toInt() ?: 0
            val finalVersion = maxOf(validVersion, existingDocVersion + 1).coerceIn(1, 1_000_000)

            val payload = mutableMapOf<String, Any>(
                "section" to cleanSection,
                "number" to validNumber,
                "title" to cleanTitle,
                "category" to cleanCategory,
                "stanzas" to stanzasPayload,
                "lyricsPlain" to lyricsPlain,
                "audioUrl" to cleanAudioUrl,
                "audioDurationSec" to validDuration,
                "reviewStatus" to validReviewStatus,
                "issueCount" to existingIssueCount,
                "version" to finalVersion,
                "updatedBy" to user.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanSuffix.isNotEmpty() || existingSnap.contains("numberSuffix")) {
                payload["numberSuffix"] = cleanSuffix
            }

            if (!actuallyExists) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                // update() mantiene intacto createdAt (exigido por incoming().createdAt == existing().createdAt)
                docRef.update(payload).await()
            }

            val deltaChoruses = if (!actuallyExists && cleanSection == "choruses") 1 else 0
            bumpCatalogMeta(
                userUid = user.uid,
                bumpCatalogVersion = true,
                bumpThemeVersion = false,
                deltaChoruses = deltaChoruses
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteCorito(docId: String): Result<Unit> {
        val path = "$COL_HYMNS/$docId"
        return try {
            val user = requireAuthenticatedAdmin()
            val cleanDocId = docId.trim()
            require(cleanDocId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) { "ID inválido" }
            db.collection(COL_HYMNS).document(cleanDocId).delete().await()
            bumpCatalogMeta(
                userUid = user.uid,
                bumpCatalogVersion = true,
                bumpThemeVersion = false,
                deltaChoruses = -1
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetActiveTheme(
        themeId: String,
        announcementText: String? = null
    ): Result<Unit> {
        val path = "$COL_APP_CONFIG/$DOC_ACTIVE_CONFIG"
        return try {
            val user = requireAuthenticatedAdmin()
            val cleanThemeId = themeId.trim()
            require(cleanThemeId.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Selecciona un tema válido."
            }

            val cfgRef = db.collection(COL_APP_CONFIG).document(DOC_ACTIVE_CONFIG)
            val cfgSnap = cfgRef.get().await()
            val existingAudioBase = (cfgSnap.get("cloudflareAudioBaseUrl") as? String).orEmpty()
            val existingAssetsBase = (cfgSnap.get("cloudflareAssetsBaseUrl") as? String).orEmpty()

            val cfgPayload = mapOf(
                "activeThemeId" to cleanThemeId,
                "cloudflareAudioBaseUrl" to existingAudioBase,
                "cloudflareAssetsBaseUrl" to existingAssetsBase,
                "updatedBy" to user.uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cfgSnap.exists()) {
                cfgRef.update(cfgPayload).await()
            } else {
                cfgRef.set(cfgPayload).await()
            }

            if (announcementText != null) {
                val trimmedAnnouncement = announcementText.trim().take(300)
                val themeRef = db.collection(COL_APP_THEMES).document(cleanThemeId)
                val themeSnap = themeRef.get().await()
                if (themeSnap.exists()) {
                    val existingAnnouncement = (themeSnap.get("announcementText") as? String).orEmpty().trim()
                    if (trimmedAnnouncement != existingAnnouncement) {
                        themeRef.update(
                            mapOf(
                                "announcementText" to trimmedAnnouncement,
                                "updatedBy" to user.uid,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            bumpCatalogMeta(
                userUid = user.uid,
                bumpCatalogVersion = false,
                bumpThemeVersion = true
            )

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Actualiza /catalogMeta/hymnal respetando exactamente los 10 campos obligatorios de isValidCatalogMeta
     * (catalogVersion, themeVersion, totalHymns, hymnsCount, refrainsCount, chorusesCount,
     * verifiedHymns, audioCount, updatedBy == uid, updatedAt == request.time).
     */
    private suspend fun bumpCatalogMeta(
        userUid: String,
        bumpCatalogVersion: Boolean,
        bumpThemeVersion: Boolean,
        deltaChoruses: Int = 0
    ) {
        val metaRef = db.collection(COL_CATALOG_META).document(DOC_HYMNAL_META)
        val snap = metaRef.get().await()

        val curCatalogVer = (snap.get("catalogVersion") as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
        val curThemeVer = (snap.get("themeVersion") as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
        val curHymnsCount = (snap.get("hymnsCount") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val curRefrainsCount = (snap.get("refrainsCount") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val curChorusesCount = (snap.get("chorusesCount") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val curTotalHymns = (snap.get("totalHymns") as? Number)?.toInt()?.coerceAtLeast(0)
            ?: (curHymnsCount + curRefrainsCount + curChorusesCount)
        val curVerified = (snap.get("verifiedHymns") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val curAudioCount = (snap.get("audioCount") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0

        val nextCatalogVer = (if (bumpCatalogVersion) curCatalogVer + 1 else curCatalogVer).coerceIn(1, 1_000_000)
        val nextThemeVer = (if (bumpThemeVersion) curThemeVer + 1 else curThemeVer).coerceIn(1, 1_000_000)
        val nextChoruses = (curChorusesCount + deltaChoruses).coerceIn(0, 10_000)
        val nextTotal = (curTotalHymns + deltaChoruses).coerceIn(0, 10_000)

        val metaPayload = mapOf(
            "catalogVersion" to nextCatalogVer,
            "themeVersion" to nextThemeVer,
            "totalHymns" to nextTotal,
            "hymnsCount" to curHymnsCount.coerceIn(0, 10_000),
            "refrainsCount" to curRefrainsCount.coerceIn(0, 10_000),
            "chorusesCount" to nextChoruses,
            "verifiedHymns" to curVerified.coerceIn(0, 10_000),
            "audioCount" to curAudioCount.coerceIn(0, 10_000),
            "updatedBy" to userUid,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        if (snap.exists()) {
            metaRef.update(metaPayload).await()
        } else {
            metaRef.set(metaPayload).await()
        }
    }
}
