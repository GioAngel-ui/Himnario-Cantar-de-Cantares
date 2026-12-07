package com.example.ui.viewmodel

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.HimnarioDatabase
import com.example.data.model.Canto
import com.example.data.model.Estribillo
import com.example.data.model.HistorialItem
import com.example.data.model.InformacionInicial
import com.example.data.model.PortadaInfo
import com.example.data.preferences.AppThemePalette
import com.example.data.preferences.ReadingPreferences
import com.example.data.preferences.ReadingPreferencesRepository
import com.example.data.preferences.ThemeMode
import com.example.data.repository.HimnarioRepository
import com.example.search.HymnSearchEngine
import com.example.search.IndexedHymn
import com.example.search.SearchResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab {
    ALL_HYMNS,
    FAVORITES,
    HISTORY,
    ESTRIBILLOS
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val totalCantos: Int = 0,
    val activeTab: MainTab = MainTab.ALL_HYMNS,
    val selectedTag: String? = null,
    val availableTags: List<String> = emptyList(),
    val filteredCantos: List<Canto> = emptyList(),
    val favoriteCantos: List<Canto> = emptyList(),
    val historyItems: List<HistorialItem> = emptyList(),
    val estribillos: List<Estribillo> = emptyList(),
    val searchQuery: String = "",
    val searchResponse: SearchResponse? = null,
    val portada: PortadaInfo? = null,
    val informacionInicial: InformacionInicial? = null
)

class HimnarioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = HimnarioDatabase.getInstance(application)
    private val repository = HimnarioRepository(
        context = application,
        cantoDao = database.cantoDao(),
        historialDao = database.historialDao()
    )
    private val prefsRepo = ReadingPreferencesRepository(application)

    private val _isLoading = MutableStateFlow(true)
    private val _activeTab = MutableStateFlow(MainTab.ALL_HYMNS)
    private val _selectedTag = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _lastHighlightTerms = MutableStateFlow<Set<String>>(emptySet())
    private val _importMessage = MutableStateFlow<String?>(null)
    val importMessage: StateFlow<String?> = _importMessage.asStateFlow()

    val readingPreferences: StateFlow<ReadingPreferences> = prefsRepo.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ReadingPreferences()
        )

    private val allCantosFlow: StateFlow<List<Canto>> = repository.allCantos
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val indexedHymnsFlow: StateFlow<List<IndexedHymn>> = allCantosFlow
        .map { HymnSearchEngine.buildIndex(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val searchResponseFlow: StateFlow<SearchResponse?> = combine(
        _searchQuery,
        indexedHymnsFlow
    ) { query, index ->
        if (query.isBlank() || index.isEmpty()) {
            null
        } else {
            HymnSearchEngine.search(query, index)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val bundleMetaFlow = combine(
        repository.portada,
        repository.estribillos,
        repository.informacionInicial
    ) { portada, estribillos, infoInicial ->
        Triple(portada, estribillos, infoInicial)
    }

    val homeUiState: StateFlow<HomeUiState> = combine(
        _isLoading,
        allCantosFlow,
        repository.favoriteCantos,
        repository.historyItems,
        _activeTab,
        _selectedTag,
        _searchQuery,
        searchResponseFlow,
        bundleMetaFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val loading = values[0] as Boolean
        @Suppress("UNCHECKED_CAST")
        val allCantos = values[1] as List<Canto>
        @Suppress("UNCHECKED_CAST")
        val favorites = values[2] as List<Canto>
        @Suppress("UNCHECKED_CAST")
        val history = values[3] as List<HistorialItem>
        val tab = values[4] as MainTab
        val tag = values[5] as String?
        val query = values[6] as String
        val searchResp = values[7] as SearchResponse?
        @Suppress("UNCHECKED_CAST")
        val meta = values[8] as Triple<PortadaInfo?, List<Estribillo>, InformacionInicial?>

        val tags = allCantos
            .flatMap { it.tags }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(12)

        val filtered = if (tag == null) {
            allCantos
        } else {
            allCantos.filter { tag in it.tags }
        }

        HomeUiState(
            isLoading = loading && allCantos.isEmpty(),
            totalCantos = allCantos.size,
            activeTab = tab,
            selectedTag = tag,
            availableTags = tags,
            filteredCantos = filtered,
            favoriteCantos = favorites,
            historyItems = history,
            estribillos = meta.second,
            searchQuery = query,
            searchResponse = searchResp,
            portada = meta.first,
            informacionInicial = meta.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    val lastHighlightTerms: StateFlow<Set<String>> = _lastHighlightTerms.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized(prefsRepo)
            _isLoading.value = false
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun selectTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun selectTag(tag: String?) {
        _selectedTag.value = if (_selectedTag.value == tag) null else tag
    }

    fun applySuggestion(suggestion: String) {
        val numMatch = Regex("^(\\d+(?:\\s*[AB])?)\\s*-").find(suggestion)
        _searchQuery.value = numMatch?.groupValues?.get(1) ?: suggestion
    }

    fun getCantoByIdFlow(cantoId: Int): StateFlow<Canto?> {
        return allCantosFlow
            .map { list -> list.firstOrNull { it.id == cantoId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    fun getEstribilloByNumberFlow(numero: Int): StateFlow<Estribillo?> {
        return repository.estribillos
            .map { list -> list.firstOrNull { it.numero == numero } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    fun onCantoOpened(cantoId: Int, highlightTerms: Set<String> = emptySet()) {
        _lastHighlightTerms.value = highlightTerms
        viewModelScope.launch {
            val canto = repository.getCantoById(cantoId) ?: return@launch
            repository.recordView(canto)
        }
    }

    fun toggleFavorite(canto: Canto) {
        viewModelScope.launch {
            repository.toggleFavorite(canto.id, !canto.favoritos)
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

    fun toggleDarkLightMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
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

    fun importCantosFromUri(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw IllegalStateException("No se pudo leer el archivo")
            }.fold(
                onSuccess = { json -> repository.importCantosFromJson(json) },
                onFailure = { Result.failure(it) }
            )
            _importMessage.value = result.fold(
                onSuccess = { count -> "Se sincronizaron $count cantos correctamente." },
                onFailure = { "Error al importar JSON: ${it.localizedMessage ?: "formato inválido"}" }
            )
        }
    }

    fun clearImportMessage() {
        _importMessage.value = null
    }

    companion object {
        fun formatShareText(canto: Canto): String {
            val cleanTitle = HymnSearchEngine.formatDisplayTitle(canto.titulo)
            val sb = StringBuilder()
            sb.append("*").append(canto.numero).append(" - ").append(cleanTitle).append("*\n\n")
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
            sb.append("*Estribillo ").append(estribillo.numero).append(" - ").append(cleanTitle).append("*\n")
            if (estribillo.subtitulo.isNotBlank()) {
                sb.append("(").append(estribillo.subtitulo).append(")\n")
            }
            sb.append("\n").append(estribillo.letra.trim())
            sb.append("\n\n— Himnario EBP (El Buen Pastor)")
            return sb.toString()
        }
    }
}
