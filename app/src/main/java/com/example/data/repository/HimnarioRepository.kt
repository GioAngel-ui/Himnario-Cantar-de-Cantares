package com.example.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.room.withTransaction
import com.example.data.local.AppThemeEntity
import com.example.data.local.AudioCacheEntity
import com.example.data.local.CantoEntity
import com.example.data.local.CoritoEntity
import com.example.data.local.EstribilloEntity
import com.example.data.local.HimnarioDatabase
import com.example.data.local.HistorialEntity
import com.example.data.local.HymnPlaylistEntity
import com.example.data.local.HymnPlaylistItemEntity
import com.example.data.local.InstitucionalEntity
import com.example.data.model.AnnouncementStory
import com.example.data.model.AudioCacheItem
import com.example.data.model.Canto
import com.example.data.model.CantoJson
import com.example.data.model.Corito
import com.example.data.model.Estribillo
import com.example.data.model.Estrofa
import com.example.data.model.HimnarioBundleJson
import com.example.data.model.HistorialItem
import com.example.data.model.HymnNumberFormatter
import com.example.data.model.HymnPlaylist
import com.example.data.model.HymnPlaylistEntry
import com.example.data.model.InformacionInicial
import com.example.data.model.PortadaInfo
import com.example.data.model.RemoteAppConfig
import com.example.data.model.RemoteAppTheme
import com.example.data.model.SyncPhase
import com.example.data.model.SyncUiState
import com.example.data.preferences.ReadingPreferencesRepository
import com.example.data.remote.HimnarioRemoteDataSource
import com.example.data.remote.model.FirestoreDocParsers
import com.example.data.remote.model.RemoteHymnDoc
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class HimnarioRepository(
    private val context: Context,
    private val database: HimnarioDatabase,
    private val prefsRepo: ReadingPreferencesRepository,
    private val remoteDataSource: HimnarioRemoteDataSource? = null
) {
    private val cantoDao = database.cantoDao()
    private val estribilloDao = database.estribilloDao()
    private val coritoDao = database.coritoDao()
    private val appThemeDao = database.appThemeDao()
    private val audioCacheDao = database.audioCacheDao()
    private val institucionalDao = database.institucionalDao()
    private val historialDao = database.historialDao()
    private val playlistDao = database.playlistDao()

    // Moshi sin KotlinJsonAdapterFactory: usa adaptadores KSP (@JsonClass(generateAdapter = true))
    // evitando reflexión en tiempo de ejecución y permitiendo que R8 elimine kotlin-reflect en Release.
    private val moshi: Moshi = Moshi.Builder().build()

    private val bundleAdapter = moshi.adapter(HimnarioBundleJson::class.java)
    private val portadaAdapter = moshi.adapter(PortadaInfo::class.java)
    private val infoInicialAdapter = moshi.adapter(InformacionInicial::class.java)
    private val estrofaListType = Types.newParameterizedType(List::class.java, Estrofa::class.java)
    private val estrofaAdapter = moshi.adapter<List<Estrofa>>(estrofaListType)
    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter = moshi.adapter<List<String>>(stringListType)

    // Caché en memoria de estrofas y tags ya deserializados: cuando cambia favoritos o vecesUsado
    // de 1 canto, Room vuelve a emitir la tabla pero los otros 636 cantos no re-parsean JSON.
    private val parsedEstrofasCache = ConcurrentHashMap<String, List<Estrofa>>(700)
    private val parsedTagsCache = ConcurrentHashMap<String, List<String>>(700)
    private val syncMutex = Mutex()

    private val _portada = MutableStateFlow<PortadaInfo?>(null)
    val portada: StateFlow<PortadaInfo?> = _portada.asStateFlow()

    private val _informacionInicial = MutableStateFlow<InformacionInicial?>(null)
    val informacionInicial: StateFlow<InformacionInicial?> = _informacionInicial.asStateFlow()

    private val _syncState = MutableStateFlow(SyncUiState())
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    private val _activeAnnouncements = MutableStateFlow<List<AnnouncementStory>>(emptyList())
    val activeAnnouncements: StateFlow<List<AnnouncementStory>> = _activeAnnouncements.asStateFlow()

    val allCantos: Flow<List<Canto>> = cantoDao.observeAllCantos()
        .distinctUntilChanged()
        .map { entities -> entities.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val favoriteCantos: Flow<List<Canto>> = cantoDao.observeFavorites()
        .distinctUntilChanged()
        .map { entities -> entities.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val estribillos: Flow<List<Estribillo>> = estribilloDao.observeAllEstribillos()
        .distinctUntilChanged()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val allCoritos: Flow<List<Corito>> = coritoDao.observeAllCoritos()
        .distinctUntilChanged()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val favoriteCoritos: Flow<List<Corito>> = coritoDao.observeFavoriteCoritos()
        .distinctUntilChanged()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val remoteThemes: Flow<List<RemoteAppTheme>> = appThemeDao.observeAllThemes()
        .distinctUntilChanged()
        .map { list -> list.map { it.toDomain() } }
        .flowOn(Dispatchers.Default)

    val activeRemoteTheme: Flow<RemoteAppTheme?> = appThemeDao.observeActiveTheme()
        .distinctUntilChanged()
        .map { it?.toDomain() }
        .flowOn(Dispatchers.Default)

    val cloudflareAudioBaseUrl: Flow<String> = prefsRepo.syncMetadata
        .map { it.appConfig.cloudflareAudioBaseUrl }
        .distinctUntilChanged()

    val audioCacheMap: Flow<Map<String, AudioCacheItem>> = audioCacheDao.observeAllAudioCache()
        .distinctUntilChanged()
        .map { list ->
            list.associate { entity ->
                entity.docId to AudioCacheItem(
                    docId = entity.docId,
                    audioUrl = entity.audioUrl,
                    localFilePath = entity.localFilePath,
                    sizeBytes = entity.sizeBytes,
                    contentVersion = entity.contentVersion,
                    downloadedAtMillis = entity.downloadedAtMillis
                )
            }
        }
        .flowOn(Dispatchers.Default)

    val historyItems: Flow<List<HistorialItem>> = historialDao.observeRecentHistory()
        .distinctUntilChanged()
        .map { list ->
            list.map {
                HistorialItem(
                    id = it.id,
                    cantoId = it.cantoId,
                    docId = it.docId,
                    numero = it.numero,
                    titulo = it.titulo,
                    timestampMillis = it.timestampMillis
                )
            }
        }
        .flowOn(Dispatchers.Default)

    val customPlaylists: Flow<List<HymnPlaylist>> = combine(
        playlistDao.observeAllPlaylists(),
        playlistDao.observeAllPlaylistItems()
    ) { playlists, items ->
        val itemsByPlaylist = items.groupBy { it.playlistId }
        playlists.map { pl ->
            HymnPlaylist(
                id = pl.id,
                name = pl.name,
                entries = itemsByPlaylist[pl.id].orEmpty().map { item ->
                    HymnPlaylistEntry(
                        playlistId = item.playlistId,
                        songDocId = item.songDocId,
                        section = item.section,
                        addedAtMillis = item.addedAtMillis,
                        sortOrder = item.sortOrder
                    )
                },
                createdAtMillis = pl.createdAtMillis,
                updatedAtMillis = pl.updatedAtMillis
            )
        }
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    /**
     * Consulta avisos temporales vigentes en /announcements (máx. 20, filtro de expiración en cliente).
     */
    suspend fun refreshAnnouncements(): Result<List<AnnouncementStory>> = withContext(Dispatchers.IO) {
        val remote = remoteDataSource ?: return@withContext Result.success(emptyList())
        if (!isNetworkAvailable()) {
            // Si estamos sin conexión, filtramos expirados de los avisos ya cargados en memoria
            val now = System.currentTimeMillis()
            _activeAnnouncements.value = _activeAnnouncements.value.filter { it.isCurrentlyValid(now) }
            return@withContext Result.success(_activeAnnouncements.value)
        }
        val appConfig = prefsRepo.syncMetadata.first().appConfig
        val res = remote.fetchActiveAnnouncements()
        res.map { stories ->
            val resolved = stories.map { story ->
                story.copy(
                    mediaUrl = FirestoreDocParsers.resolveMediaUrl(
                        story.mediaUrl,
                        appConfig.cloudflareAssetsBaseUrl
                    ),
                    attachmentUrl = FirestoreDocParsers.resolveMediaUrl(
                        story.attachmentUrl,
                        appConfig.cloudflareAssetsBaseUrl
                    )
                )
            }
            _activeAnnouncements.value = resolved
            resolved
        }
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    /**
     * Inicialización Offline-First con sincronización obligatoria inicial desde Firestore:
     * 1. Si localCatalogVersion == 0 o no existe lastSyncTimestamp guardado (primera vez en esta versión),
     *    descarga toda la colección /hymns desde Firestore y sobrescribe por completo los cantos locales.
     * 2. En aperturas posteriores, usa la base local como caché offline inmediata y consulta /catalogMeta/hymnal
     *    para descargar solo documentos con updatedAt > lastSyncTimestamp (o recarga completa si la diferencia es grande).
     */
    suspend fun initializeOfflineFirst() = withContext(Dispatchers.IO) {
        loadInstitutionalFromCacheOrSeed()
        ensureEstribillosPopulatedForLegacyUpgrades()

        val metaPrefs = prefsRepo.syncMetadata.first()
        val hasLocalHymns = cantoDao.getCount() > 0
        val online = isNetworkAvailable()
        val needsMandatoryFirstFullSync = metaPrefs.catalogVersion == 0L ||
            metaPrefs.lastSyncMillis == 0L ||
            !hasLocalHymns

        _syncState.value = _syncState.value.copy(
            catalogVersion = metaPrefs.catalogVersion,
            themeVersion = metaPrefs.themeVersion,
            lastSyncMillis = metaPrefs.lastSyncMillis,
            isOnline = online
        )

        if (needsMandatoryFirstFullSync) {
            if (!online || remoteDataSource == null) {
                _syncState.value = _syncState.value.copy(
                    phase = if (hasLocalHymns) SyncPhase.IDLE else SyncPhase.OFFLINE_INITIAL_REQUIRED,
                    progress = 0f,
                    isOnline = online,
                    statusMessage = if (hasLocalHymns) "" else "Sin conexión a internet."
                )
                return@withContext
            }
            syncFromRemote(forceFull = true, isInitial = !hasLocalHymns)
        } else {
            // La base local actualizada funciona como caché offline inmediata.
            _syncState.value = _syncState.value.copy(
                phase = SyncPhase.IDLE,
                statusMessage = ""
            )
            if (online && remoteDataSource != null) {
                syncFromRemote(forceFull = false, isInitial = false)
            }
        }
    }

    /**
     * Borra la caché de versión/timestamp y descarga todo /hymns y temas desde Firestore,
     * sobrescribiendo por completo la copia local.
     */
    suspend fun forceFullCatalogResync(): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) {
            _syncState.value = _syncState.value.copy(
                phase = SyncPhase.ERROR,
                isOnline = false,
                statusMessage = "Sin conexión a internet.",
                errorDetail = "Sin conexión a internet"
            )
            return@withContext Result.failure(IllegalStateException("Sin conexión a internet"))
        }
        prefsRepo.clearSyncVersionCache()
        _syncState.value = _syncState.value.copy(
            catalogVersion = 0L,
            themeVersion = 0L,
            lastSyncMillis = 0L
        )
        syncFromRemote(forceFull = true, isInitial = false)
    }

    /**
     * Respaldo de emergencia: permite inicializar la base local desde assets/himnario.json
     * (por ejemplo, si el usuario instala sin señal o si Firebase aún no tiene documentos cargados).
     */
    suspend fun seedFromLocalBackup(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonText = context.assets.open("himnario.json").bufferedReader().use { it.readText() }
            val bundle = bundleAdapter.fromJson(jsonText)
                ?: throw IllegalStateException("No se pudo leer el respaldo local")

            bundle.portada?.let { saveInstitutional("portada", portadaAdapter.toJson(it)); _portada.value = it }
            bundle.informacion_inicial?.let {
                saveInstitutional("informacion_inicial", infoInicialAdapter.toJson(it))
                _informacionInicial.value = it
            }

            val existingByDocId = cantoDao.getAllSnapshot()
                .filter { it.docId.isNotBlank() }
                .associateBy { it.docId }
            var nextId = (cantoDao.getAllSnapshot().maxOfOrNull { it.id } ?: 0) + 1
            val mergedCantos = bundle.cantos.map { cj ->
                val entity = cj.toEntity()
                val prev = existingByDocId[entity.docId]
                entity.copy(
                    id = prev?.id ?: nextId++,
                    favoritos = prev?.favoritos ?: cj.favoritos,
                    vecesUsado = prev?.vecesUsado ?: cj.veces_usado
                )
            }
            val estribilloEntities = bundle.estribillos.map { est ->
                val cleanSuffix = HymnNumberFormatter.normalizeSuffix(est.numberSuffix)
                    .ifEmpty { HymnNumberFormatter.extractSuffixFromDocId(est.docId) }
                EstribilloEntity(
                    docId = est.docId.ifBlank {
                        HymnNumberFormatter.buildDocId("refrains", est.numero, cleanSuffix)
                    },
                    numero = est.numero,
                    numberSuffix = cleanSuffix,
                    titulo = est.titulo,
                    subtitulo = est.subtitulo,
                    letra = est.letra,
                    audioUrl = est.audioUrl,
                    audioDurationSec = est.audioDurationSec,
                    reviewStatus = est.reviewStatus,
                    contentVersion = est.version,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }

            database.withTransaction {
                cantoDao.insertAll(mergedCantos)
                if (estribilloEntities.isNotEmpty()) {
                    estribilloDao.insertAll(estribilloEntities)
                }
            }
            prefsRepo.setCatalogVersion(bundle.version)
            _syncState.value = _syncState.value.copy(
                phase = SyncPhase.SUCCESS,
                progress = 1f,
                statusMessage = "Repertorio base cargado localmente (${mergedCantos.size} himnos)",
                errorDetail = null
            )
            mergedCantos.size
        }
    }

    /**
     * Sincronización inteligente contra Firebase Firestore (database ai-studio-b853ba4a-81c7-4f32-ab2d-a2409bb450da).
     * - Primera vez (localCatalogVersion == 0 o lastSyncMillis == 0) o forceFull: descarga TODO /hymns y sobrescribe local.
     * - Posteriores: si remoteCatalogVersion > localCatalogVersion, descarga docs con updatedAt > lastSyncTimestamp
     *   (o recarga completa si la diferencia es grande).
     * - Guarda catalogVersion y timestamp del servidor SOLO después de completar la descarga y escritura local.
     */
    suspend fun syncFromRemote(
        forceFull: Boolean = false,
        isInitial: Boolean = false
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!forceFull && syncMutex.isLocked) {
            return@withContext Result.success(false)
        }
        syncMutex.withLock {
            syncFromRemoteLocked(forceFull = forceFull, isInitial = isInitial)
        }
    }

    private suspend fun syncFromRemoteLocked(
        forceFull: Boolean,
        isInitial: Boolean
    ): Result<Boolean> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Cliente de Firebase no inicializado")
        )
        val online = isNetworkAvailable()
        if (!online) {
            val hasLocal = cantoDao.getCount() > 0
            _syncState.value = _syncState.value.copy(
                phase = if (hasLocal) SyncPhase.IDLE else SyncPhase.OFFLINE_INITIAL_REQUIRED,
                isOnline = false,
                statusMessage = if (hasLocal) "" else "Sin conexión a internet."
            )
            return Result.failure(IllegalStateException("Sin conexión a internet"))
        }

        val localPrefs = prefsRepo.syncMetadata.first()
        val localHymnsCount = cantoDao.getCount()
        val isMandatoryFirstFullSync = forceFull ||
            isInitial ||
            localPrefs.catalogVersion == 0L ||
            localPrefs.lastSyncMillis == 0L ||
            localHymnsCount == 0

        _syncState.value = _syncState.value.copy(
            phase = if (isInitial) SyncPhase.INITIAL_SYNCING else SyncPhase.CHECKING,
            progress = 0.15f,
            isOnline = true,
            statusMessage = "",
            errorDetail = null
        )

        val metaResult = remote.fetchCatalogMeta()
        if (metaResult.isFailure) {
            val errMsg = metaResult.exceptionOrNull()?.localizedMessage ?: "No se pudieron cargar los datos."
            return handleSyncFailure(isInitial, errMsg)
        }
        val remoteMeta = metaResult.getOrNull()
        val remoteCatalogVer = remoteMeta?.catalogVersion ?: 0L
        val remoteThemeVer = remoteMeta?.themeVersion ?: 0L

        val localEstribillosCount = estribilloDao.getCount()
        val localCoritosCount = coritoDao.getAllSnapshot().size
        val localTotalCount = localHymnsCount + localEstribillosCount + localCoritosCount
        val remoteTotalCount = (remoteMeta?.hymnsCount ?: 0) +
            (remoteMeta?.refrainsCount ?: 0) +
            (remoteMeta?.chorusesCount ?: 0)

        val needsCatalogSync = isMandatoryFirstFullSync ||
            (remoteCatalogVer > localPrefs.catalogVersion) ||
            (remoteTotalCount > 0 && remoteTotalCount != localTotalCount)

        val needsThemeSync = isMandatoryFirstFullSync ||
            localPrefs.themeVersion == 0L ||
            (remoteThemeVer > localPrefs.themeVersion)

        if (!needsCatalogSync && !needsThemeSync) {
            refreshAnnouncements()
            _syncState.value = _syncState.value.copy(
                phase = SyncPhase.SUCCESS,
                progress = 1f,
                lastSyncMillis = localPrefs.lastSyncMillis,
                catalogVersion = localPrefs.catalogVersion,
                themeVersion = localPrefs.themeVersion,
                statusMessage = "Himnario actualizado",
                errorDetail = null
            )
            return Result.success(false)
        }

        var updatedAppConfig = localPrefs.appConfig
        var anyDataChanged = false
        var maxDocUpdatedAtMillis = 0L

        // 1. Configuración y Temas remotos (/appConfig/active y /appThemes/{activeThemeId})
        if (needsThemeSync) {
            _syncState.value = _syncState.value.copy(
                phase = if (isInitial) SyncPhase.INITIAL_SYNCING else SyncPhase.UPDATING,
                progress = 0.25f,
                statusMessage = ""
            )
            val cfgRes = remote.fetchAppConfig()
            val cfg = cfgRes.getOrNull()
            if (cfg != null) {
                updatedAppConfig = cfg
                val themesRes = remote.fetchAppThemes(cfg.activeThemeId)
                val themesList = themesRes.getOrNull().orEmpty().toMutableList()
                if (cfg.activeThemeId.isNotBlank() && themesList.none { it.id == cfg.activeThemeId }) {
                    remote.fetchAppThemeById(cfg.activeThemeId).getOrNull()?.let { activeDoc ->
                        themesList.add(activeDoc)
                    }
                }
                if (themesRes.isSuccess || themesList.isNotEmpty()) {
                    val resolvedEntities = themesList.map { theme ->
                        AppThemeEntity(
                            id = theme.id,
                            name = theme.name,
                            occasion = theme.occasion,
                            motto = theme.motto,
                            primaryColor = theme.primaryColor,
                            accentColor = theme.accentColor,
                            surfaceMode = theme.surfaceMode,
                            bannerImageUrl = FirestoreDocParsers.resolveMediaUrl(
                                theme.bannerImageUrl,
                                cfg.cloudflareAssetsBaseUrl
                            ),
                            logoImageUrl = FirestoreDocParsers.resolveMediaUrl(
                                theme.logoImageUrl,
                                cfg.cloudflareAssetsBaseUrl
                            ),
                            announcementText = theme.announcementText,
                            isActive = theme.id == cfg.activeThemeId
                        )
                    }
                    database.withTransaction {
                        appThemeDao.clearAll()
                        if (resolvedEntities.isNotEmpty()) {
                            appThemeDao.insertAll(resolvedEntities)
                        }
                    }
                    anyDataChanged = true
                }
            }
        }

        // 2. Himnos, Estribillos y Coritos (/hymns)
        if (needsCatalogSync) {
            val versionGap = remoteCatalogVer - localPrefs.catalogVersion
            val canTryIncremental = !isMandatoryFirstFullSync &&
                localPrefs.lastSyncMillis > 0L &&
                versionGap in 1L..25L &&
                (remoteTotalCount == 0 || remoteTotalCount >= localTotalCount)

            _syncState.value = _syncState.value.copy(
                phase = if (isInitial) SyncPhase.INITIAL_SYNCING else SyncPhase.UPDATING,
                progress = 0.50f,
                statusMessage = ""
            )

            var replaceAllLocal = false
            val remoteDocs: List<RemoteHymnDoc> = if (canTryIncremental) {
                val deltaRes = remote.fetchUpdatedHymnsSinceTimestamp(localPrefs.lastSyncMillis)
                val deltaDocs = deltaRes.getOrNull().orEmpty()
                // Si el delta incluye variantes con sufijo (ej. hymn-315 pasó a hymn-315-A) o falla,
                // hacemos recarga completa para purgar cualquier ID antiguo que ya no exista en Firestore.
                val hasSuffixedVariantUpdate = deltaDocs.any { it.numberSuffix.isNotEmpty() }
                if (deltaRes.isSuccess && deltaDocs.isNotEmpty() && !hasSuffixedVariantUpdate) {
                    deltaDocs
                } else {
                    replaceAllLocal = true
                    val fullRes = remote.fetchAllHymns()
                    if (fullRes.isFailure) {
                        return handleSyncFailure(
                            isInitial,
                            fullRes.exceptionOrNull()?.localizedMessage ?: "No se pudieron cargar los datos."
                        )
                    }
                    fullRes.getOrThrow()
                }
            } else {
                replaceAllLocal = true
                val fullRes = remote.fetchAllHymns()
                if (fullRes.isFailure) {
                    return handleSyncFailure(
                        isInitial,
                        fullRes.exceptionOrNull()?.localizedMessage ?: "No se pudieron cargar los datos."
                    )
                }
                fullRes.getOrThrow()
            }

            if (remoteDocs.isEmpty() && localHymnsCount == 0) {
                // Si Firestore aún no tiene documentos cargados, usar respaldo local sin marcar catalogVersion remoto.
                seedFromLocalBackup()
                return Result.success(true)
            }

            maxDocUpdatedAtMillis = remoteDocs.maxOfOrNull { it.updatedAtMillis } ?: 0L

            _syncState.value = _syncState.value.copy(
                progress = 0.85f,
                statusMessage = ""
            )

            applyRemoteHymnsAtomically(
                remoteDocs = remoteDocs,
                audioBaseUrl = updatedAppConfig.cloudflareAudioBaseUrl,
                replaceAllLocal = replaceAllLocal
            )
            anyDataChanged = true
        }

        // Guardar catalogVersion y timestamp del servidor SOLO después de completar toda la descarga y escritura local.
        val serverTimestamp = maxOf(
            remoteMeta?.updatedAtMillis ?: 0L,
            maxDocUpdatedAtMillis
        ).let { if (it > 0L) it else System.currentTimeMillis() }

        val finalCatalogVer = if (remoteCatalogVer > 0L) remoteCatalogVer else localPrefs.catalogVersion.coerceAtLeast(1L)
        val finalThemeVer = if (remoteThemeVer > 0L) remoteThemeVer else localPrefs.themeVersion
        prefsRepo.updateRemoteSyncMetadata(
            catalogVersion = finalCatalogVer,
            themeVersion = finalThemeVer,
            lastSyncMillis = serverTimestamp,
            appConfig = updatedAppConfig
        )

        refreshAnnouncements()

        _syncState.value = _syncState.value.copy(
            phase = SyncPhase.SUCCESS,
            progress = 1f,
            lastSyncMillis = serverTimestamp,
            catalogVersion = finalCatalogVer,
            themeVersion = finalThemeVer,
            statusMessage = "Himnario actualizado",
            errorDetail = null
        )
        return Result.success(anyDataChanged)
    }

    private suspend fun applyRemoteHymnsAtomically(
        remoteDocs: List<RemoteHymnDoc>,
        audioBaseUrl: String,
        replaceAllLocal: Boolean
    ) {
        val validDocs = remoteDocs.filter { it.docId.isNotBlank() && it.title.isNotBlank() }
        if (validDocs.isEmpty()) return

        val hymnDocs = validDocs.filter { it.section == "hymns" }
        val refrainDocs = validDocs.filter { it.section == "refrains" }
        val chorusDocs = validDocs.filter { it.section == "choruses" }

        val existingCantos = cantoDao.getAllSnapshot()
        // Clave única siempre por docId de Firestore para evitar que 315-A y 315-B se sobrescriban.
        val existingByDocId = existingCantos.filter { it.docId.isNotBlank() }.associateBy { it.docId }
        val legacyByFormattedNumber = existingCantos
            .filter { it.docId.isBlank() }
            .associateBy { HymnNumberFormatter.formatNumber(it.numeroBase, it.numberSuffix) }
        val usedRowIds = mutableSetOf<Int>()
        var nextId = (existingCantos.maxOfOrNull { it.id } ?: 0) + 1

        val newCantoEntities = hymnDocs.map { doc ->
            val (resolvedNum, resolvedSuffix) = HymnNumberFormatter.resolveNumberAndSuffix(
                rawNumber = if (doc.numberInt > 0) doc.numberInt else doc.number,
                explicitSuffix = doc.numberSuffix,
                docId = doc.docId
            )
            val formattedNum = HymnNumberFormatter.formatNumber(resolvedNum, resolvedSuffix)
            val prev = existingByDocId[doc.docId]
                ?: legacyByFormattedNumber[formattedNum]
            val assignedId = if (prev != null && usedRowIds.add(prev.id)) {
                prev.id
            } else {
                while (!usedRowIds.add(nextId)) {
                    nextId++
                }
                nextId++
            }
            val estrofas = FirestoreDocParsers.toEstrofas(doc)
            // Guardar category exactamente como llega de Firestore, sin lowercase ni reformateo.
            val tags = if (doc.category.isNotBlank()) listOf(doc.category) else emptyList()

            CantoEntity(
                id = assignedId,
                numero = formattedNum,
                numeroBase = resolvedNum,
                numberSuffix = resolvedSuffix,
                titulo = doc.title,
                letraJson = estrofaAdapter.toJson(estrofas),
                tagsJson = stringListAdapter.toJson(tags),
                favoritos = prev?.favoritos ?: false,
                vecesUsado = prev?.vecesUsado ?: 0,
                docId = doc.docId,
                category = doc.category,
                audioUrl = FirestoreDocParsers.resolveMediaUrl(doc.audioUrl, audioBaseUrl),
                audioDurationSec = doc.audioDurationSec,
                reviewStatus = doc.reviewStatus,
                contentVersion = doc.version,
                updatedAtMillis = doc.updatedAtMillis
            )
        }

        val newEstribilloEntities = refrainDocs.map { doc ->
            val (resolvedNum, resolvedSuffix) = HymnNumberFormatter.resolveNumberAndSuffix(
                rawNumber = if (doc.numberInt > 0) doc.numberInt else doc.number,
                explicitSuffix = doc.numberSuffix,
                docId = doc.docId
            )
            val bodyText = doc.lyricsPlain.ifBlank {
                doc.stanzas.joinToString("\n\n") { it.text }
            }
            EstribilloEntity(
                docId = doc.docId,
                numero = resolvedNum,
                numberSuffix = resolvedSuffix,
                titulo = doc.title,
                subtitulo = doc.category,
                letra = bodyText,
                audioUrl = FirestoreDocParsers.resolveMediaUrl(doc.audioUrl, audioBaseUrl),
                audioDurationSec = doc.audioDurationSec,
                reviewStatus = doc.reviewStatus,
                contentVersion = doc.version,
                updatedAtMillis = doc.updatedAtMillis
            )
        }

        val existingCoritosById = coritoDao.getAllSnapshot().associateBy { it.docId }
        val newCoritoEntities = chorusDocs.map { doc ->
            val prev = existingCoritosById[doc.docId]
            val (resolvedNum, resolvedSuffix) = HymnNumberFormatter.resolveNumberAndSuffix(
                rawNumber = if (doc.numberInt > 0) doc.numberInt else doc.number,
                explicitSuffix = doc.numberSuffix,
                docId = doc.docId
            )
            val formattedNum = HymnNumberFormatter.formatNumber(resolvedNum, resolvedSuffix)
            val estrofas = FirestoreDocParsers.toEstrofas(doc)
            val plain = doc.lyricsPlain.ifBlank {
                estrofas.joinToString("\n\n") { it.texto }
            }
            CoritoEntity(
                docId = doc.docId,
                numero = formattedNum,
                numeroBase = resolvedNum,
                numberSuffix = resolvedSuffix,
                titulo = doc.title,
                category = doc.category,
                letraJson = estrofaAdapter.toJson(estrofas),
                lyricsPlain = plain,
                audioUrl = FirestoreDocParsers.resolveMediaUrl(doc.audioUrl, audioBaseUrl),
                audioDurationSec = doc.audioDurationSec,
                reviewStatus = doc.reviewStatus,
                contentVersion = doc.version,
                updatedAtMillis = doc.updatedAtMillis,
                favoritos = prev?.favoritos ?: false,
                vecesUsado = prev?.vecesUsado ?: 0
            )
        }

        database.withTransaction {
            if (replaceAllLocal) {
                parsedEstrofasCache.clear()
                parsedTagsCache.clear()
                // Reemplazo total: elimina de caché local cualquier docId que ya no exista en Firestore
                // (por ejemplo, el antiguo hymn-315 cuando pasó a hymn-315-A).
                if (newCantoEntities.isNotEmpty()) {
                    cantoDao.deleteAll()
                    cantoDao.insertAll(newCantoEntities)
                }
                if (newEstribilloEntities.isNotEmpty()) {
                    estribilloDao.deleteAll()
                    estribilloDao.insertAll(newEstribilloEntities)
                }
                coritoDao.deleteAll()
                if (newCoritoEntities.isNotEmpty()) {
                    coritoDao.insertAll(newCoritoEntities)
                }
            } else {
                if (newCantoEntities.isNotEmpty()) {
                    cantoDao.insertAll(newCantoEntities)
                }
                if (newEstribilloEntities.isNotEmpty()) {
                    estribilloDao.insertAll(newEstribilloEntities)
                }
                if (newCoritoEntities.isNotEmpty()) {
                    coritoDao.insertAll(newCoritoEntities)
                }
            }
        }
    }

    private suspend fun handleSyncFailure(isInitial: Boolean, message: String): Result<Boolean> {
        val hasLocal = cantoDao.getCount() > 0
        _syncState.value = _syncState.value.copy(
            phase = if (!hasLocal && isInitial) SyncPhase.OFFLINE_INITIAL_REQUIRED else SyncPhase.ERROR,
            progress = 0f,
            statusMessage = if (hasLocal) {
                ""
            } else {
                "No se pudieron cargar los datos del himnario. Inténtalo de nuevo."
            },
            errorDetail = message
        )
        return Result.failure(IllegalStateException(message))
    }

    private suspend fun loadInstitutionalFromCacheOrSeed() {
        val cachedPortada = institucionalDao.getByKey("portada")
        val cachedInfo = institucionalDao.getByKey("informacion_inicial")
        if (cachedPortada != null && cachedInfo != null) {
            _portada.value = runCatching { portadaAdapter.fromJson(cachedPortada.jsonPayload) }.getOrNull()
            _informacionInicial.value = runCatching { infoInicialAdapter.fromJson(cachedInfo.jsonPayload) }.getOrNull()
            if (_portada.value != null && _informacionInicial.value != null) return
        }

        runCatching {
            val jsonText = context.assets.open("himnario.json").bufferedReader().use { it.readText() }
            val bundle = bundleAdapter.fromJson(jsonText) ?: return@runCatching
            bundle.portada?.let {
                _portada.value = it
                saveInstitutional("portada", portadaAdapter.toJson(it))
            }
            bundle.informacion_inicial?.let {
                _informacionInicial.value = it
                saveInstitutional("informacion_inicial", infoInicialAdapter.toJson(it))
            }
        }
    }

    private suspend fun ensureEstribillosPopulatedForLegacyUpgrades() {
        // Si el usuario viene de v1.0 (tenía cantos en Room pero estribillos aún no existían en tabla Room)
        if (cantoDao.getCount() > 0 && estribilloDao.getCount() == 0) {
            runCatching {
                val jsonText = context.assets.open("himnario.json").bufferedReader().use { it.readText() }
                val bundle = bundleAdapter.fromJson(jsonText) ?: return@runCatching
                val entities = bundle.estribillos.map { est ->
                    EstribilloEntity(
                        docId = "refrain-${est.numero.toString().padStart(3, '0')}",
                        numero = est.numero,
                        titulo = est.titulo,
                        subtitulo = est.subtitulo,
                        letra = est.letra
                    )
                }
                if (entities.isNotEmpty()) {
                    estribilloDao.insertAll(entities)
                }
            }
        }
    }

    private suspend fun saveInstitutional(key: String, payload: String) {
        institucionalDao.upsert(
            InstitucionalEntity(
                key = key,
                jsonPayload = payload,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun getCantoById(id: Int): Canto? = withContext(Dispatchers.IO) {
        cantoDao.getCantoById(id)?.toDomain()
    }

    suspend fun getCantoByDocId(docId: String): Canto? = withContext(Dispatchers.IO) {
        cantoDao.getCantoByDocId(docId)?.toDomain()
    }

    suspend fun toggleFavorite(id: Int, newFavorite: Boolean) = withContext(Dispatchers.IO) {
        cantoDao.updateFavorite(id, newFavorite)
    }

    suspend fun toggleFavoriteByDocId(docId: String, newFavorite: Boolean) = withContext(Dispatchers.IO) {
        cantoDao.updateFavoriteByDocId(docId, newFavorite)
    }

    suspend fun toggleCoritoFavorite(docId: String, newFavorite: Boolean) = withContext(Dispatchers.IO) {
        coritoDao.updateFavorite(docId, newFavorite)
    }

    suspend fun recordView(canto: Canto) = withContext(Dispatchers.IO) {
        if (canto.docId.isNotBlank()) {
            cantoDao.incrementUsageByDocId(canto.docId)
        } else {
            cantoDao.incrementUsage(canto.id)
        }
        historialDao.insertHistory(
            HistorialEntity(
                cantoId = canto.id,
                docId = canto.docId,
                numero = canto.displayNumber,
                titulo = canto.titulo,
                timestampMillis = System.currentTimeMillis()
            )
        )
        historialDao.trimToLast50()
    }

    suspend fun recordCoritoView(docId: String) = withContext(Dispatchers.IO) {
        coritoDao.incrementUsage(docId)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        historialDao.clearHistory()
    }

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        val cleanName = name.trim().take(80)
        if (cleanName.isEmpty()) return@withContext -1L
        val now = System.currentTimeMillis()
        playlistDao.insertPlaylist(
            HymnPlaylistEntity(
                name = cleanName,
                createdAtMillis = now,
                updatedAtMillis = now
            )
        )
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) = withContext(Dispatchers.IO) {
        val cleanName = newName.trim().take(80)
        if (cleanName.isEmpty()) return@withContext
        playlistDao.renamePlaylist(playlistId, cleanName, System.currentTimeMillis())
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addSongToPlaylist(playlistId: Long, songDocId: String, section: String) = withContext(Dispatchers.IO) {
        if (songDocId.isBlank()) return@withContext
        val now = System.currentTimeMillis()
        val order = playlistDao.nextSortOrder(playlistId)
        playlistDao.insertPlaylistItem(
            HymnPlaylistItemEntity(
                playlistId = playlistId,
                songDocId = songDocId,
                section = section,
                addedAtMillis = now,
                sortOrder = order
            )
        )
        playlistDao.touchPlaylist(playlistId, now)
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songDocId: String) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylistItem(playlistId, songDocId)
        playlistDao.touchPlaylist(playlistId, System.currentTimeMillis())
    }

    suspend fun saveAudioCacheEntry(entry: AudioCacheEntity) = withContext(Dispatchers.IO) {
        audioCacheDao.upsert(entry)
    }

    suspend fun deleteAudioCacheEntry(docId: String) = withContext(Dispatchers.IO) {
        val existing = audioCacheDao.getByDocId(docId)
        if (existing != null) {
            runCatching { File(existing.localFilePath).delete() }
            audioCacheDao.deleteByDocId(docId)
        }
    }

    suspend fun getAudioCacheEntry(docId: String): AudioCacheEntity? = withContext(Dispatchers.IO) {
        audioCacheDao.getByDocId(docId)
    }

    suspend fun importCantosFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val bundle = bundleAdapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Formato JSON inválido")
            val existingMap = cantoDao.getAllSnapshot()
                .filter { it.docId.isNotBlank() }
                .associateBy { it.docId }
            var nextId = (cantoDao.getAllSnapshot().maxOfOrNull { it.id } ?: 0) + 1
            val merged = bundle.cantos.map { cj ->
                val entity = cj.toEntity()
                val prev = existingMap[entity.docId]
                entity.copy(
                    id = prev?.id ?: nextId++,
                    favoritos = prev?.favoritos ?: cj.favoritos,
                    vecesUsado = prev?.vecesUsado ?: cj.veces_usado
                )
            }
            database.withTransaction {
                cantoDao.insertAll(merged)
                if (bundle.estribillos.isNotEmpty()) {
                    estribilloDao.insertAll(
                        bundle.estribillos.map { est ->
                            val cleanSuffix = HymnNumberFormatter.normalizeSuffix(est.numberSuffix)
                                .ifEmpty { HymnNumberFormatter.extractSuffixFromDocId(est.docId) }
                            EstribilloEntity(
                                docId = est.docId.ifBlank {
                                    HymnNumberFormatter.buildDocId("refrains", est.numero, cleanSuffix)
                                },
                                numero = est.numero,
                                numberSuffix = cleanSuffix,
                                titulo = est.titulo,
                                subtitulo = est.subtitulo,
                                letra = est.letra,
                                audioUrl = est.audioUrl,
                                audioDurationSec = est.audioDurationSec,
                                reviewStatus = est.reviewStatus,
                                contentVersion = est.version
                            )
                        }
                    )
                }
            }
            bundle.portada?.let {
                _portada.value = it
                saveInstitutional("portada", portadaAdapter.toJson(it))
            }
            bundle.informacion_inicial?.let {
                _informacionInicial.value = it
                saveInstitutional("informacion_inicial", infoInicialAdapter.toJson(it))
            }
            merged.size
        }
    }

    /**
     * Resuelve la URL de audio usando siempre `audioUrl` del documento. Si se solicita construir
     * una ruta de respaldo desde el número, incluye el sufijo antes de `.mp3` (ej. `/himnos/315-A.mp3`).
     */
    fun resolveAudioUrl(
        docAudioUrl: String,
        section: String,
        number: Int,
        numberSuffix: String,
        audioBaseUrl: String,
        allowNumericFallback: Boolean = false
    ): String {
        val direct = FirestoreDocParsers.resolveMediaUrl(docAudioUrl, audioBaseUrl)
        if (direct.isNotBlank() || !allowNumericFallback) return direct
        val fallbackPath = HymnNumberFormatter.buildFallbackAudioPath(section, number, numberSuffix)
        return FirestoreDocParsers.resolveMediaUrl(fallbackPath, audioBaseUrl)
    }

    private fun buildOfficialHymnDocId(numero: String, numberSuffix: String = ""): String {
        val (base, suffix) = HymnNumberFormatter.resolveNumberAndSuffix(
            rawNumber = numero,
            explicitSuffix = numberSuffix,
            docId = ""
        )
        return HymnNumberFormatter.buildDocId("hymns", base, suffix)
    }

    private fun CantoJson.toEntity(): CantoEntity {
        val (baseNum, suffix) = HymnNumberFormatter.resolveNumberAndSuffix(
            rawNumber = numero,
            explicitSuffix = "",
            docId = ""
        )
        val formatted = HymnNumberFormatter.formatNumber(baseNum, suffix)
        return CantoEntity(
            id = id,
            numero = formatted,
            numeroBase = baseNum,
            numberSuffix = suffix,
            titulo = titulo,
            letraJson = estrofaAdapter.toJson(letra_completa),
            tagsJson = stringListAdapter.toJson(tags),
            favoritos = favoritos,
            vecesUsado = veces_usado,
            docId = buildOfficialHymnDocId(numero, suffix)
        )
    }

    private fun parseEstrofasCached(cacheKey: String, json: String): List<Estrofa> {
        if (json.isBlank()) return emptyList()
        return parsedEstrofasCache.getOrPut(cacheKey) {
            runCatching { estrofaAdapter.fromJson(json) }.getOrNull().orEmpty()
        }
    }

    private fun parseTagsCached(cacheKey: String, json: String): List<String> {
        if (json.isBlank() || json == "[]") return emptyList()
        return parsedTagsCache.getOrPut(cacheKey) {
            runCatching { stringListAdapter.fromJson(json) }.getOrNull().orEmpty()
        }
    }

    private fun CantoEntity.toDomain(): Canto {
        val resolvedDocId = docId.ifBlank { buildOfficialHymnDocId(numero, numberSuffix) }
        val estrofasKey = "h|$resolvedDocId|$contentVersion|${letraJson.hashCode()}"
        val tagsKey = "t|$resolvedDocId|$contentVersion|${tagsJson.hashCode()}"
        val estrofas = parseEstrofasCached(estrofasKey, letraJson)
        val tagsList = parseTagsCached(tagsKey, tagsJson)
        val resolvedSuffix = HymnNumberFormatter.normalizeSuffix(numberSuffix)
            .ifEmpty { HymnNumberFormatter.extractSuffixFromDocId(resolvedDocId) }
        val resolvedNumber = HymnNumberFormatter.formatNumber(numeroBase, resolvedSuffix)
            .ifBlank { numero }
        return Canto(
            id = id,
            numero = resolvedNumber,
            numeroBase = numeroBase,
            numberSuffix = resolvedSuffix,
            titulo = titulo,
            letra_completa = estrofas,
            tags = tagsList,
            favoritos = favoritos,
            veces_usado = vecesUsado,
            docId = resolvedDocId,
            category = category,
            audioUrl = audioUrl,
            audioDurationSec = audioDurationSec,
            reviewStatus = reviewStatus,
            version = contentVersion
        )
    }

    private fun EstribilloEntity.toDomain(): Estribillo {
        val resolvedSuffix = HymnNumberFormatter.normalizeSuffix(numberSuffix)
            .ifEmpty { HymnNumberFormatter.extractSuffixFromDocId(docId) }
        return Estribillo(
            numero = numero,
            numberSuffix = resolvedSuffix,
            titulo = titulo,
            subtitulo = subtitulo,
            letra = letra,
            docId = docId,
            audioUrl = audioUrl,
            audioDurationSec = audioDurationSec,
            reviewStatus = reviewStatus,
            version = contentVersion
        )
    }

    private fun CoritoEntity.toDomain(): Corito {
        val estrofasKey = "c|$docId|$contentVersion|${letraJson.hashCode()}"
        val estrofas = parseEstrofasCached(estrofasKey, letraJson)
        val resolvedSuffix = HymnNumberFormatter.normalizeSuffix(numberSuffix)
            .ifEmpty { HymnNumberFormatter.extractSuffixFromDocId(docId) }
        val resolvedNumber = HymnNumberFormatter.formatNumber(numeroBase, resolvedSuffix)
            .ifBlank { numero }
        return Corito(
            docId = docId,
            numero = resolvedNumber,
            numeroBase = numeroBase,
            numberSuffix = resolvedSuffix,
            titulo = titulo,
            category = category,
            letra_completa = estrofas,
            lyricsPlain = lyricsPlain,
            audioUrl = audioUrl,
            audioDurationSec = audioDurationSec,
            reviewStatus = reviewStatus,
            version = contentVersion,
            favoritos = favoritos,
            veces_usado = vecesUsado
        )
    }

    private fun AppThemeEntity.toDomain(): RemoteAppTheme = RemoteAppTheme(
        id = id,
        name = name,
        occasion = occasion,
        motto = motto,
        primaryColor = primaryColor,
        accentColor = accentColor,
        surfaceMode = surfaceMode,
        bannerImageUrl = bannerImageUrl,
        logoImageUrl = logoImageUrl,
        announcementText = announcementText,
        isActive = isActive
    )
}
