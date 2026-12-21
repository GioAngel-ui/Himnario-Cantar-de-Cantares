package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackState
import com.example.audio.HymnAudioManager
import com.example.data.local.HimnarioDatabase
import com.example.data.model.AnnouncementStory
import com.example.data.model.AudioCacheItem
import com.example.data.model.Canto
import com.example.data.model.Corito
import com.example.data.model.Estribillo
import com.example.data.model.Estrofa
import com.example.data.model.HistorialItem
import com.example.data.model.HymnNumberFormatter
import com.example.data.model.HymnPlaylist
import com.example.data.model.InformacionInicial
import com.example.data.model.PortadaInfo
import com.example.data.model.RemoteAppTheme
import com.example.data.model.SyncUiState
import com.example.data.preferences.AppThemePalette
import com.example.data.preferences.ReadingPreferences
import com.example.data.preferences.ReadingPreferencesRepository
import com.example.data.preferences.ThemeMode
import com.example.data.remote.CloudflareR2Uploader
import com.example.data.remote.HimnarioRemoteDataSource
import com.example.data.remote.R2UploadResult
import com.example.data.repository.HimnarioRepository
import com.example.search.HymnSearchEngine
import com.example.search.IndexedHymn
import com.example.search.SearchResponse
import androidx.compose.runtime.Immutable
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val totalCantos: Int = 0,
    val selectedTag: String? = null,
    val availableTags: List<String> = emptyList(),
    val filteredCantos: List<Canto> = emptyList(),
    val favoriteCantos: List<Canto> = emptyList(),
    val historyItems: List<HistorialItem> = emptyList(),
    val estribillos: List<Estribillo> = emptyList(),
    val coritos: List<Corito> = emptyList(),
    val matchingCoritos: List<Corito> = emptyList(),
    val matchingEstribillos: List<Estribillo> = emptyList(),
    val searchQuery: String = "",
    val searchResponse: SearchResponse? = null,
    val portada: PortadaInfo? = null,
    val informacionInicial: InformacionInicial? = null,
    val activeRemoteTheme: RemoteAppTheme? = null,
    val remoteThemes: List<RemoteAppTheme> = emptyList(),
    val syncState: SyncUiState = SyncUiState(),
    val activeAnnouncements: List<AnnouncementStory> = emptyList(),
    val seenAnnouncementIds: Set<String> = emptySet()
)

class HimnarioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = HimnarioDatabase.getInstance(application)
    private val prefsRepo = ReadingPreferencesRepository(application)
    private val remoteDataSource: HimnarioRemoteDataSource? = runCatching {
        HimnarioRemoteDataSource(application)
    }.onFailure { err ->
        Log.w("HimnarioViewModel", "Firebase no inicializado en este entorno; operando offline.", err)
    }.getOrNull()

    private val repository = HimnarioRepository(
        context = application,
        database = database,
        prefsRepo = prefsRepo,
        remoteDataSource = remoteDataSource
    )

    private val audioManager = HymnAudioManager(
        context = application,
        repository = repository,
        scope = viewModelScope
    )

    private val r2Uploader = CloudflareR2Uploader(application)

    private val _isLoading = MutableStateFlow(true)
    private val _selectedTag = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    val searchQueryFlow: StateFlow<String> = _searchQuery.asStateFlow()
    private val _importMessage = MutableStateFlow<String?>(null)
    val importMessage: StateFlow<String?> = _importMessage.asStateFlow()
    private var lastResumeCheckMillis: Long = System.currentTimeMillis()

    val readingPreferences: StateFlow<ReadingPreferences> = prefsRepo.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReadingPreferences()
        )

    val audioPlaybackState: StateFlow<AudioPlaybackState> = audioManager.state
    val audioPositionMs: StateFlow<Int> = audioManager.positionMs

    private val _isAudioPlayerExpanded = MutableStateFlow(false)
    val isAudioPlayerExpanded: StateFlow<Boolean> = _isAudioPlayerExpanded.asStateFlow()
    private var skipAudioJob: Job? = null

    val audioCacheMap: StateFlow<Map<String, AudioCacheItem>> = repository.audioCacheMap
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allCantosFlow: StateFlow<List<Canto>> = repository.allCantos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val estribillosFlow: StateFlow<List<Estribillo>> = repository.estribillos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coritosFlow: StateFlow<List<Corito>> = repository.allCoritos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val remoteThemesFlow: StateFlow<List<RemoteAppTheme>> = repository.remoteThemes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeRemoteThemeFlow: StateFlow<RemoteAppTheme?> = repository.activeRemoteTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val syncStateFlow: StateFlow<SyncUiState> = repository.syncState

    val activeAnnouncementsFlow: StateFlow<List<AnnouncementStory>> = repository.activeAnnouncements

    val seenAnnouncementIdsFlow: StateFlow<Set<String>> = prefsRepo.seenAnnouncementIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val cloudflareUploadWorkerUrlFlow: StateFlow<String> = prefsRepo.cloudflareUploadWorkerUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val cloudflareAudioBaseUrlFlow: StateFlow<String> = repository.cloudflareAudioBaseUrl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val customPlaylistsFlow: StateFlow<List<HymnPlaylist>> = repository.customPlaylists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Solo reconstruye el índice de búsqueda cuando cambia el contenido real (nunca al abrir un canto o marcar favorito).
    private val indexedHymnsFlow: StateFlow<List<IndexedHymn>> = allCantosFlow
        .distinctUntilChanged { old, new ->
            if (old.size != new.size) return@distinctUntilChanged false
            for (i in old.indices) {
                val a = old[i]
                val b = new[i]
                if (a.docId != b.docId ||
                    a.version != b.version ||
                    a.displayNumber != b.displayNumber ||
                    a.titulo != b.titulo ||
                    a.tags != b.tags ||
                    a.letra_completa.size != b.letra_completa.size
                ) {
                    return@distinctUntilChanged false
                }
            }
            true
        }
        .map { HymnSearchEngine.buildIndex(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(FlowPreview::class)
    private val debouncedSearchQueryFlow = _searchQuery
        .debounce { q ->
            val t = q.trim()
            when {
                t.isEmpty() -> 0L
                HymnNumberFormatter.parseNumericQuery(t) != null -> 25L
                else -> 75L
            }
        }
        .distinctUntilChanged()

    private val searchResponseFlow: StateFlow<SearchResponse?> = combine(
        debouncedSearchQueryFlow,
        indexedHymnsFlow
    ) { query, index ->
        if (query.isBlank() || index.isEmpty()) {
            null
        } else {
            HymnSearchEngine.search(query, index)
        }
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val bundleMetaFlow = combine(
        repository.portada,
        estribillosFlow,
        repository.informacionInicial,
        coritosFlow,
        activeRemoteThemeFlow
    ) { portada, estribillos, infoInicial, coritos, activeTheme ->
        BundleMeta(portada, estribillos, infoInicial, coritos, activeTheme)
    }

    private val remoteAndThemesFlow = combine(
        remoteThemesFlow,
        repository.syncState,
        activeAnnouncementsFlow,
        seenAnnouncementIdsFlow
    ) { themes, sync, announcements, seenIds ->
        RemoteMetaBundle(themes, sync, announcements, seenIds)
    }

    private val availableTagsFlow: StateFlow<List<String>> = allCantosFlow
        .map { cantos ->
            cantos.flatMap { it.tags }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .map { it.key }
                .take(12)
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val homeUiState: StateFlow<HomeUiState> = combine(
        _isLoading,
        allCantosFlow,
        repository.favoriteCantos,
        repository.historyItems,
        availableTagsFlow,
        _selectedTag,
        debouncedSearchQueryFlow,
        searchResponseFlow,
        bundleMetaFlow,
        remoteAndThemesFlow
    ) { values ->
        val loading = values[0] as Boolean
        @Suppress("UNCHECKED_CAST")
        val allCantos = values[1] as List<Canto>
        @Suppress("UNCHECKED_CAST")
        val favorites = values[2] as List<Canto>
        @Suppress("UNCHECKED_CAST")
        val history = values[3] as List<HistorialItem>
        @Suppress("UNCHECKED_CAST")
        val tags = values[4] as List<String>
        val tag = values[5] as String?
        val query = values[6] as String
        val searchResp = values[7] as SearchResponse?
        val meta = values[8] as BundleMeta
        val remoteMeta = values[9] as RemoteMetaBundle

        val filtered = if (tag == null) {
            allCantos
        } else {
            allCantos.filter { tag in it.tags }
        }

        val normalizedQuery = HymnSearchEngine.normalizeText(query)
        val parsedNumericQuery = HymnNumberFormatter.parseNumericQuery(query)
        val matchingCoritos = if (normalizedQuery.isBlank()) {
            emptyList()
        } else {
            meta.coritos.filter { corito ->
                val matchesNumber = parsedNumericQuery != null &&
                    corito.numeroBase == parsedNumericQuery.first &&
                    (parsedNumericQuery.second == null ||
                        corito.numberSuffix.equals(parsedNumericQuery.second, ignoreCase = true))
                matchesNumber ||
                    corito.displayNumber.equals(query.trim(), ignoreCase = true) ||
                    HymnSearchEngine.normalizeText(corito.titulo).contains(normalizedQuery) ||
                    HymnSearchEngine.normalizeText(corito.lyricsPlain).contains(normalizedQuery)
            }
                .sortedWith(compareBy<Corito> { it.numeroBase }.thenBy { it.numberSuffix })
                .take(8)
        }
        val matchingEstribillos = if (normalizedQuery.isBlank()) {
            emptyList()
        } else {
            meta.estribillos.filter { est ->
                val matchesNumber = parsedNumericQuery != null &&
                    est.numero == parsedNumericQuery.first &&
                    (parsedNumericQuery.second == null ||
                        est.numberSuffix.equals(parsedNumericQuery.second, ignoreCase = true))
                matchesNumber ||
                    est.displayNumber.equals(query.trim(), ignoreCase = true) ||
                    HymnSearchEngine.normalizeText(est.titulo).contains(normalizedQuery) ||
                    HymnSearchEngine.normalizeText(est.letra).contains(normalizedQuery)
            }
                .sortedWith(compareBy<Estribillo> { it.numero }.thenBy { it.numberSuffix })
                .take(6)
        }

        val nowMillis = System.currentTimeMillis()
        val validAnnouncements = remoteMeta.announcements.filter { it.isCurrentlyValid(nowMillis) }

        HomeUiState(
            isLoading = loading && allCantos.isEmpty(),
            totalCantos = allCantos.size,
            selectedTag = tag,
            availableTags = tags,
            filteredCantos = filtered,
            favoriteCantos = favorites,
            historyItems = history,
            estribillos = meta.estribillos,
            coritos = meta.coritos,
            matchingCoritos = matchingCoritos,
            matchingEstribillos = matchingEstribillos,
            searchQuery = query,
            searchResponse = searchResp,
            portada = meta.portada,
            informacionInicial = meta.infoInicial,
            activeRemoteTheme = meta.activeRemoteTheme,
            remoteThemes = remoteMeta.themes,
            syncState = remoteMeta.syncState,
            activeAnnouncements = validAnnouncements,
            seenAnnouncementIds = remoteMeta.seenAnnouncementIds
        )
    }
        .conflate()
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = HomeUiState()
        )

    init {
        audioManager.onAutoAdvanceRequested = {
            skipAdjacentAudio(forward = true)
        }
        viewModelScope.launch {
            repository.initializeOfflineFirst()
            _isLoading.value = false
        }
    }

    override fun onCleared() {
        audioManager.release()
        super.onCleared()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun selectTag(tag: String?) {
        _selectedTag.value = if (_selectedTag.value == tag) null else tag
    }

    fun applySuggestion(suggestion: String) {
        val numMatch = Regex("^(\\d+(?:[-\\s]?[A-Za-z0-9]{1,4})?)\\s+-\\s+").find(suggestion)
        _searchQuery.value = numMatch?.groupValues?.get(1) ?: suggestion
    }

    fun onCantoOpenedByDocId(docId: String, @Suppress("UNUSED_PARAMETER") highlightTerms: Set<String> = emptySet()) {
        viewModelScope.launch {
            val canto = repository.getCantoByDocId(docId) ?: return@launch
            repository.recordView(canto)
        }
    }

    fun onCoritoOpened(docId: String) {
        viewModelScope.launch {
            repository.recordCoritoView(docId)
        }
    }

    fun toggleFavorite(canto: Canto) {
        viewModelScope.launch {
            if (canto.docId.isNotBlank()) {
                repository.toggleFavoriteByDocId(canto.docId, !canto.favoritos)
            } else {
                repository.toggleFavorite(canto.id, !canto.favoritos)
            }
        }
    }

    fun toggleCoritoFavorite(corito: Corito) {
        viewModelScope.launch {
            repository.toggleCoritoFavorite(corito.docId, !corito.favoritos)
        }
    }

    fun markAnnouncementSeen(announcementId: String) {
        viewModelScope.launch {
            prefsRepo.markAnnouncementSeen(announcementId)
        }
    }

    fun refreshAnnouncements() {
        viewModelScope.launch {
            repository.refreshAnnouncements()
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun adjustFontSize(delta: Float) {
        viewModelScope.launch {
            prefsRepo.adjustFontSize(delta)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setThemePalette(palette: AppThemePalette) {
        viewModelScope.launch {
            prefsRepo.setThemePalette(palette)
        }
    }

    fun setUseRemoteTheme(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setUseRemoteTheme(enabled)
        }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setKeepScreenOn(enabled)
        }
    }

    fun setOpenInFullscreen(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setOpenInFullscreen(enabled)
        }
    }

    fun setLyricsAlignment(alignment: com.example.data.preferences.LyricsTextAlignment) {
        viewModelScope.launch {
            prefsRepo.setLyricsAlignment(alignment)
        }
    }

    fun createPlaylist(name: String, initialSongDocId: String? = null, initialSongSection: String = "hymns") {
        viewModelScope.launch {
            val newId = repository.createPlaylist(name)
            if (newId > 0L && !initialSongDocId.isNullOrBlank()) {
                repository.addSongToPlaylist(newId, initialSongDocId, initialSongSection)
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
        }
    }

    fun toggleSongInPlaylist(playlistId: Long, songDocId: String, section: String, isCurrentlyInPlaylist: Boolean) {
        viewModelScope.launch {
            if (isCurrentlyInPlaylist) {
                repository.removeSongFromPlaylist(playlistId, songDocId)
            } else {
                repository.addSongToPlaylist(playlistId, songDocId, section)
            }
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songDocId: String) {
        viewModelScope.launch {
            repository.removeSongFromPlaylist(playlistId, songDocId)
        }
    }

    fun triggerManualSync(forceFull: Boolean = false) {
        viewModelScope.launch {
            audioManager.clearAvailabilityCache()
            lastResumeCheckMillis = System.currentTimeMillis()
            val isInitial = allCantosFlow.value.isEmpty()
            repository.syncFromRemote(forceFull = forceFull, isInitial = isInitial)
        }
    }

    fun checkForUpdatesOnResume() {
        val now = System.currentTimeMillis()
        if (now - lastResumeCheckMillis < 45_000L) return
        if (allCantosFlow.value.isEmpty()) return
        lastResumeCheckMillis = now
        viewModelScope.launch {
            repository.syncFromRemote(forceFull = false, isInitial = false)
        }
    }

    fun resyncFullCatalog() {
        viewModelScope.launch {
            audioManager.clearAvailabilityCache()
            lastResumeCheckMillis = System.currentTimeMillis()
            repository.forceFullCatalogResync()
        }
    }

    fun seedLocalBackup() {
        viewModelScope.launch {
            _isLoading.value = true
            val res = repository.seedFromLocalBackup()
            _isLoading.value = false
            _importMessage.value = res.fold(
                onSuccess = { count -> "Se cargaron $count himnos del respaldo local." },
                onFailure = { "Error cargando respaldo local: ${it.localizedMessage ?: "desconocido"}" }
            )
        }
    }

    // Audio controls
    fun setAudioPlayerExpanded(expanded: Boolean) {
        _isAudioPlayerExpanded.value = expanded
    }

    fun openAudioPlayerForSong(
        docId: String,
        title: String,
        subtitle: String,
        audioUrl: String,
        durationSecHint: Int,
        contentVersion: Long,
        section: String = "hymns"
    ) {
        audioManager.playOrEnsureActive(
            docId = docId,
            title = title,
            subtitle = subtitle,
            audioUrl = audioUrl,
            durationSecHint = durationSecHint,
            contentVersion = contentVersion,
            section = section
        )
        _isAudioPlayerExpanded.value = true
    }

    fun toggleCurrentAudioPlayPause() {
        audioManager.toggleCurrentPlayPause()
    }

    fun toggleAudioShuffle() {
        audioManager.toggleShuffle()
    }

    fun cycleAudioRepeatMode() {
        audioManager.cycleRepeatMode()
    }

    fun skipToPreviousAudio() {
        if (audioManager.positionMs.value > 3_000) {
            audioManager.seekTo(0)
            return
        }
        skipAdjacentAudio(forward = false)
    }

    fun skipToNextAudio() {
        skipAdjacentAudio(forward = true)
    }

    fun seekAudio(positionMs: Int) {
        audioManager.seekTo(positionMs)
    }

    fun downloadAudioForOffline(docId: String, audioUrl: String, contentVersion: Long) {
        audioManager.downloadForOffline(docId, audioUrl, contentVersion)
    }

    fun deleteOfflineAudio(docId: String) {
        audioManager.deleteOfflineAudio(docId)
    }

    fun stopAudio() {
        skipAudioJob?.cancel()
        _isAudioPlayerExpanded.value = false
        audioManager.stop()
    }

    suspend fun checkAudioUrlAvailable(url: String): Boolean {
        return audioManager.checkAudioExists(url)
    }

    private data class CandidateAudioTrack(
        val docId: String,
        val section: String,
        val title: String,
        val subtitle: String,
        val explicitOrCachedUrl: String,
        val autoR2Url: String,
        val durationSecHint: Int,
        val contentVersion: Long
    )

    private fun skipAdjacentAudio(forward: Boolean) {
        val currentState = audioPlaybackState.value
        val activeDocId = currentState.activeDocId ?: return
        val section = currentState.activeSection.ifBlank { "hymns" }
        val audioBaseUrl = cloudflareAudioBaseUrlFlow.value
        val cacheMap = audioCacheMap.value

        val candidates: List<CandidateAudioTrack> = when (section) {
            "refrains" -> estribillosFlow.value.map { est ->
                val id = est.docId.ifBlank {
                    HymnNumberFormatter.buildDocId("refrains", est.numero, est.numberSuffix)
                }
                val explicit = est.audioUrl.trim().ifBlank { cacheMap[id]?.audioUrl.orEmpty() }
                val auto = if (explicit.isBlank()) {
                    HymnNumberFormatter.buildAutoR2AudioUrl("refrains", est.numero, est.numberSuffix, audioBaseUrl)
                } else ""
                CandidateAudioTrack(
                    docId = id,
                    section = "refrains",
                    title = HymnSearchEngine.formatDisplayTitle(est.titulo),
                    subtitle = "Estribillo Oficial ${est.displayNumber}",
                    explicitOrCachedUrl = explicit,
                    autoR2Url = auto,
                    durationSecHint = est.audioDurationSec,
                    contentVersion = est.version
                )
            }
            "choruses" -> coritosFlow.value.map { co ->
                val explicit = co.audioUrl.trim().ifBlank { cacheMap[co.docId]?.audioUrl.orEmpty() }
                val auto = if (explicit.isBlank()) {
                    HymnNumberFormatter.buildAutoR2AudioUrl("choruses", co.numeroBase, co.numberSuffix, audioBaseUrl)
                } else ""
                CandidateAudioTrack(
                    docId = co.docId,
                    section = "choruses",
                    title = HymnSearchEngine.formatDisplayTitle(co.titulo),
                    subtitle = if (co.displayNumber.isNotBlank()) "Estribillo ${co.displayNumber}" else "Estribillo",
                    explicitOrCachedUrl = explicit,
                    autoR2Url = auto,
                    durationSecHint = co.audioDurationSec,
                    contentVersion = co.version
                )
            }
            else -> allCantosFlow.value.map { c ->
                val explicit = c.audioUrl.trim().ifBlank { cacheMap[c.docId]?.audioUrl.orEmpty() }
                val auto = if (explicit.isBlank()) {
                    HymnNumberFormatter.buildAutoR2AudioUrl("hymns", c.numeroBase, c.numberSuffix, audioBaseUrl)
                } else ""
                CandidateAudioTrack(
                    docId = c.docId,
                    section = "hymns",
                    title = HymnSearchEngine.formatDisplayTitle(c.titulo),
                    subtitle = "Canto ${c.displayNumber}",
                    explicitOrCachedUrl = explicit,
                    autoR2Url = auto,
                    durationSecHint = c.audioDurationSec,
                    contentVersion = c.version
                )
            }
        }

        if (candidates.size <= 1) {
            audioManager.seekTo(0)
            return
        }

        val currentIdx = candidates.indexOfFirst { it.docId == activeDocId }
        val orderedToTry: List<CandidateAudioTrack> = if (currentState.shuffleEnabled) {
            candidates.filter { it.docId != activeDocId }.shuffled()
        } else {
            val size = candidates.size
            val startIdx = if (currentIdx >= 0) currentIdx else 0
            (1 until size).map { step ->
                val idx = if (forward) {
                    (startIdx + step) % size
                } else {
                    (startIdx - step + size) % size
                }
                candidates[idx]
            }
        }

        skipAudioJob?.cancel()
        skipAudioJob = viewModelScope.launch {
            var probes = 0
            for (track in orderedToTry) {
                val resolvedUrl = when {
                    track.explicitOrCachedUrl.isNotBlank() -> track.explicitOrCachedUrl
                    track.autoR2Url.isNotBlank() && probes < 16 -> {
                        probes++
                        if (audioManager.checkAudioExists(track.autoR2Url)) track.autoR2Url else ""
                    }
                    else -> ""
                }
                if (resolvedUrl.isNotBlank()) {
                    audioManager.playOrEnsureActive(
                        docId = track.docId,
                        title = track.title,
                        subtitle = track.subtitle,
                        audioUrl = resolvedUrl,
                        durationSecHint = track.durationSecHint,
                        contentVersion = track.contentVersion,
                        section = track.section
                    )
                    return@launch
                }
            }
            audioManager.seekTo(0)
        }
    }

    // Admin actions (protegidos por Google Sign-In + Firestore rules)
    suspend fun checkAdminAccess(user: FirebaseUser): Result<Boolean> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Firebase no está disponible en este dispositivo.")
        )
        return remote.checkIsAdmin(user)
    }

    suspend fun adminSaveSong(
        docId: String,
        section: String,
        number: String,
        title: String,
        category: String,
        estrofas: List<Estrofa>,
        audioUrl: String,
        audioDurationSec: Int,
        reviewStatus: String,
        currentVersion: Long,
        isNew: Boolean,
        numberSuffix: String = ""
    ): Result<Unit> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Firebase no está disponible.")
        )
        val nextVer = maxOf(currentVersion + 1L, syncStateFlow.value.catalogVersion + 1L)
        val res = remote.adminSaveHymn(
            docId = docId,
            section = section,
            number = number,
            title = title,
            category = category,
            estrofas = estrofas,
            audioUrl = audioUrl,
            audioDurationSec = audioDurationSec,
            reviewStatus = reviewStatus,
            nextVersion = nextVer,
            isNew = isNew,
            numberSuffix = numberSuffix
        )
        if (res.isSuccess) {
            repository.syncFromRemote(forceFull = false, isInitial = false)
        }
        return res
    }

    suspend fun adminDeleteCorito(docId: String): Result<Unit> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Firebase no está disponible.")
        )
        val res = remote.adminDeleteCorito(docId)
        if (res.isSuccess) {
            repository.syncFromRemote(forceFull = true, isInitial = false)
        }
        return res
    }

    suspend fun adminSetActiveTheme(themeId: String, announcementText: String?): Result<Unit> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Firebase no está disponible.")
        )
        val res = remote.adminSetActiveTheme(themeId, announcementText)
        if (res.isSuccess) {
            prefsRepo.setUseRemoteTheme(true)
            repository.syncFromRemote(forceFull = false, isInitial = false)
        }
        return res
    }

    fun saveCloudflareUploadWorkerUrl(url: String) {
        viewModelScope.launch {
            prefsRepo.setCloudflareUploadWorkerUrl(url)
        }
    }

    suspend fun adminFetchAnnouncements(): Result<List<AnnouncementStory>> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Firebase no está disponible.")
        )
        return remote.fetchAdminAnnouncements()
    }

    suspend fun adminSaveAnnouncement(
        story: AnnouncementStory,
        isNew: Boolean,
        recalculateExpiry: Boolean
    ): Result<String> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Firebase no está disponible.")
        )
        val res = remote.adminSaveAnnouncement(story, isNew, recalculateExpiry)
        if (res.isSuccess) {
            repository.refreshAnnouncements()
        }
        return res
    }

    suspend fun adminToggleAnnouncementActive(announcementId: String, isActive: Boolean): Result<Unit> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Firebase no está disponible.")
        )
        val res = remote.adminToggleAnnouncementActive(announcementId, isActive)
        if (res.isSuccess) {
            repository.refreshAnnouncements()
        }
        return res
    }

    suspend fun adminDeleteAnnouncement(announcementId: String): Result<Unit> {
        val remote = remoteDataSource ?: return Result.failure(
            IllegalStateException("Firebase no está disponible.")
        )
        val res = remote.adminDeleteAnnouncement(announcementId)
        if (res.isSuccess) {
            repository.refreshAnnouncements()
        }
        return res
    }

    suspend fun adminUploadStoryMedia(
        uri: Uri,
        mediaType: String,
        folder: String
    ): Result<R2UploadResult> {
        val workerUrl = cloudflareUploadWorkerUrlFlow.value
        return r2Uploader.uploadFromUri(
            workerUploadUrl = workerUrl,
            uri = uri,
            mediaType = mediaType,
            folder = folder
        )
    }

    fun clearImportMessage() {
        _importMessage.value = null
    }

    private data class BundleMeta(
        val portada: PortadaInfo?,
        val estribillos: List<Estribillo>,
        val infoInicial: InformacionInicial?,
        val coritos: List<Corito>,
        val activeRemoteTheme: RemoteAppTheme?
    )

    private data class RemoteMetaBundle(
        val themes: List<RemoteAppTheme>,
        val syncState: SyncUiState,
        val announcements: List<AnnouncementStory>,
        val seenAnnouncementIds: Set<String>
    )

    companion object {
        fun formatShareText(canto: Canto): String {
            val cleanTitle = HymnSearchEngine.formatDisplayTitle(canto.titulo)
            val sb = StringBuilder()
            sb.append("*").append(canto.displayNumber).append(" - ").append(cleanTitle).append("*\n\n")
            canto.letra_completa.forEachIndexed { idx, estrofa ->
                if (estrofa.es_coro) {
                    sb.append("CORO:\n")
                } else {
                    sb.append(estrofa.numero_estrofa).append("\n")
                }
                sb.append(estrofa.texto.trim())
                if (idx < canto.letra_completa.lastIndex) {
                    sb.append("\n\n")
                }
            }
            sb.append("\n\n— Himnario EBP (El Buen Pastor)")
            return sb.toString()
        }

        fun formatEstribilloShareText(estribillo: Estribillo): String {
            val cleanTitle = HymnSearchEngine.formatDisplayTitle(estribillo.titulo)
            val sb = StringBuilder()
            sb.append("*Estribillo Oficial ").append(estribillo.displayNumber).append(" - ").append(cleanTitle).append("*\n")
            if (estribillo.subtitulo.isNotBlank()) {
                sb.append("(").append(estribillo.subtitulo).append(")\n")
            }
            sb.append("\n").append(estribillo.letra.trim())
            sb.append("\n\n— Himnario EBP (El Buen Pastor)")
            return sb.toString()
        }

        fun formatCoritoShareText(corito: Corito): String {
            val cleanTitle = HymnSearchEngine.formatDisplayTitle(corito.titulo)
            val sb = StringBuilder()
            val formattedNum = corito.displayNumber
            val numPrefix = if (formattedNum.isNotBlank()) "Estribillo $formattedNum - " else "Estribillo - "
            sb.append("*").append(numPrefix).append(cleanTitle).append("*\n\n")
            if (corito.letra_completa.isNotEmpty()) {
                corito.letra_completa.forEachIndexed { idx, estrofa ->
                    if (estrofa.es_coro) {
                        sb.append("CORO:\n")
                    } else if (corito.letra_completa.size > 1) {
                        sb.append(estrofa.numero_estrofa).append("\n")
                    }
                    sb.append(estrofa.texto.trim())
                    if (idx < corito.letra_completa.lastIndex) {
                        sb.append("\n\n")
                    }
                }
            } else {
                sb.append(corito.lyricsPlain.trim())
            }
            sb.append("\n\n— Himnario EBP (El Buen Pastor)")
            return sb.toString()
        }
    }
}
