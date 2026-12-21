package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Canto
import com.example.data.model.Corito
import com.example.data.model.Estribillo
import com.example.data.model.HistorialItem
import com.example.data.model.HymnNumberFormatter
import com.example.search.HymnSearchEngine
import com.example.search.SearchMatchType
import com.example.search.SearchResponse
import com.example.search.SearchResult
import com.example.ui.theme.FavoriteStarGold
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SearchHighlightBg
import com.example.ui.theme.SearchHighlightText
import com.example.ui.viewmodel.HomeUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class CatalogSection(val routeArg: String) {
    HYMNS("hymns"),
    ESTRIBILLOS("estribillos"),
    CORITOS("coritos"),
    FAVORITES("favorites"),
    HISTORY("history");

    companion object {
        fun fromRouteArg(arg: String?): CatalogSection =
            entries.firstOrNull { it.routeArg == arg } ?: HYMNS
    }
}

@Composable
fun SectionCatalogScreen(
    section: CatalogSection,
    uiState: HomeUiState,
    searchQuery: String = uiState.searchQuery,
    onSearchQueryChange: (String) -> Unit,
    onSelectTag: (String?) -> Unit,
    onOpenCanto: (docId: String, highlightTerms: Set<String>) -> Unit,
    onOpenEstribillo: (docId: String) -> Unit,
    onOpenCorito: (docId: String) -> Unit,
    onToggleFavorite: (Canto) -> Unit,
    onToggleCoritoFavorite: (Corito) -> Unit,
    onClearHistory: () -> Unit,
    onApplySuggestion: (String) -> Unit,
    onManualSync: () -> Unit,
    onOpenPersonalizacion: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val focusManager = LocalFocusManager.current
    var localFilter by remember(section) { mutableStateOf("") }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var variantPickerCandidates by remember { mutableStateOf<List<Canto>>(emptyList()) }

    fun handleSectionQuickNumericSearch() {
        focusManager.clearFocus()
        if (section != CatalogSection.HYMNS) return
        val parsed = HymnNumberFormatter.parseNumericQuery(searchQuery) ?: return
        val (qNum, qSuffix) = parsed
        val exactMatches = uiState.searchResponse?.results
            .orEmpty()
            .map { it.canto }
            .filter { canto ->
                canto.numeroBase == qNum &&
                    (qSuffix == null || canto.numberSuffix.equals(qSuffix, ignoreCase = true))
            }
            .sortedWith(compareBy<Canto> { it.numeroBase }.thenBy { it.numberSuffix })
        when {
            exactMatches.size > 1 -> variantPickerCandidates = exactMatches
            exactMatches.size == 1 -> onOpenCanto(exactMatches.first().docId, emptySet())
        }
    }

    if (variantPickerCandidates.isNotEmpty()) {
        HymnVariantPickerDialog(
            number = variantPickerCandidates.first().numeroBase,
            variants = variantPickerCandidates,
            onSelect = { chosen ->
                variantPickerCandidates = emptyList()
                onOpenCanto(chosen.docId, emptySet())
            },
            onDismiss = { variantPickerCandidates = emptyList() }
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(stringResource(R.string.clear_history_confirm_title), color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.clear_history_confirm_msg), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistoryDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.primary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val headerTitle = when (section) {
        CatalogSection.HYMNS -> "Himnos"
        CatalogSection.ESTRIBILLOS -> "Estribillos Oficiales"
        CatalogSection.CORITOS -> "Estribillos"
        CatalogSection.FAVORITES -> "Favoritos"
        CatalogSection.HISTORY -> "Cantos Recientes"
    }
    val headerSubtitle = when (section) {
        CatalogSection.HYMNS -> "${uiState.totalCantos} himnos"
        CatalogSection.ESTRIBILLOS -> "${uiState.estribillos.size} estribillos oficiales"
        CatalogSection.CORITOS -> "${uiState.coritos.size} ${if (uiState.coritos.size == 1) "estribillo" else "estribillos"}"
        CatalogSection.FAVORITES -> "${uiState.favoriteCantos.size} favoritos"
        CatalogSection.HISTORY -> "${uiState.historyItems.size} recientes"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (searchQuery.isNotBlank()) onSearchQueryChange("")
                                onBack()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("section_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onOpenPersonalizacion,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("section_theme_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = stringResource(R.string.personalize_appearance),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Contextual Search Bar for Hymns, Estribillos, and Coritos
                    if (section == CatalogSection.HYMNS ||
                        section == CatalogSection.ESTRIBILLOS ||
                        section == CatalogSection.CORITOS
                    ) {
                        val value = if (section == CatalogSection.HYMNS) searchQuery else localFilter
                        val placeholderText = when (section) {
                            CatalogSection.HYMNS -> stringResource(R.string.search_placeholder)
                            CatalogSection.ESTRIBILLOS -> "Buscar estribillo oficial por número o letra…"
                            CatalogSection.CORITOS -> "Buscar estribillo por título o letra…"
                            CatalogSection.FAVORITES, CatalogSection.HISTORY -> ""
                        }
                        OutlinedTextField(
                            value = value,
                            onValueChange = {
                                if (section == CatalogSection.HYMNS) {
                                    onSearchQueryChange(it)
                                } else {
                                    localFilter = it
                                }
                            },
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxWidth()
                                .align(Alignment.CenterHorizontally)
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 10.dp)
                                .testTag("section_search_input"),
                            placeholder = {
                                Text(
                                    text = placeholderText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (value.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            if (section == CatalogSection.HYMNS) {
                                                onSearchQueryChange("")
                                            } else {
                                                localFilter = ""
                                            }
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.clear_search),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                cursorColor = MaterialTheme.colorScheme.primary,
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { handleSectionQuickNumericSearch() })
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .displayCutoutPadding()
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
            ) {
                when (section) {
                    CatalogSection.HYMNS -> {
                        if (searchQuery.isNotBlank()) {
                            SearchResultsList(
                                query = searchQuery,
                                response = uiState.searchResponse,
                                matchingEstribillos = uiState.matchingEstribillos,
                                matchingCoritos = uiState.matchingCoritos,
                                onOpenCanto = onOpenCanto,
                                onOpenEstribillo = onOpenEstribillo,
                                onOpenCorito = onOpenCorito,
                                onToggleFavorite = onToggleFavorite,
                                onApplySuggestion = onApplySuggestion
                            )
                        } else {
                            HymnsCatalogList(
                                cantos = uiState.filteredCantos,
                                availableTags = uiState.availableTags,
                                selectedTag = uiState.selectedTag,
                                onSelectTag = onSelectTag,
                                onOpenCanto = { onOpenCanto(it.docId, emptySet()) },
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    CatalogSection.ESTRIBILLOS -> {
                        val normQ = HymnSearchEngine.normalizeText(localFilter)
                        val parsedNum = HymnNumberFormatter.parseNumericQuery(localFilter)
                        val filtered = remember(uiState.estribillos, normQ, localFilter) {
                            if (normQ.isBlank()) {
                                uiState.estribillos
                            } else {
                                uiState.estribillos.filter { est ->
                                    val matchesNum = parsedNum != null &&
                                        est.numero == parsedNum.first &&
                                        (parsedNum.second == null ||
                                            est.numberSuffix.equals(parsedNum.second, ignoreCase = true))
                                    matchesNum ||
                                        est.displayNumber.contains(localFilter.trim(), ignoreCase = true) ||
                                        HymnSearchEngine.normalizeText(est.titulo).contains(normQ) ||
                                        HymnSearchEngine.normalizeText(est.letra).contains(normQ)
                                }
                            }
                        }
                        EstribillosContent(
                            estribillos = filtered,
                            colofon = uiState.informacionInicial?.colofon_estribillos.orEmpty(),
                            onOpenEstribillo = onOpenEstribillo
                        )
                    }

                    CatalogSection.CORITOS -> {
                        val normQ = HymnSearchEngine.normalizeText(localFilter)
                        val parsedNum = HymnNumberFormatter.parseNumericQuery(localFilter)
                        val filtered = remember(uiState.coritos, normQ, localFilter) {
                            if (normQ.isBlank()) {
                                uiState.coritos
                            } else {
                                uiState.coritos.filter { corito ->
                                    val matchesNum = parsedNum != null &&
                                        corito.numeroBase == parsedNum.first &&
                                        (parsedNum.second == null ||
                                            corito.numberSuffix.equals(parsedNum.second, ignoreCase = true))
                                    matchesNum ||
                                        corito.displayNumber.contains(localFilter.trim(), ignoreCase = true) ||
                                        HymnSearchEngine.normalizeText(corito.titulo).contains(normQ) ||
                                        HymnSearchEngine.normalizeText(corito.lyricsPlain).contains(normQ)
                                }
                            }
                        }
                        CoritosContent(
                            coritos = filtered,
                            onOpenCorito = onOpenCorito,
                            onToggleFavorite = onToggleCoritoFavorite,
                            onManualSync = onManualSync
                        )
                    }

                    CatalogSection.FAVORITES -> {
                        FavoritesCatalogList(
                            favorites = uiState.favoriteCantos,
                            onOpenCanto = { onOpenCanto(it.docId, emptySet()) },
                            onToggleFavorite = onToggleFavorite
                        )
                    }

                    CatalogSection.HISTORY -> {
                        HistoryCatalogList(
                            history = uiState.historyItems,
                            onOpenHistoryItem = { item ->
                                val resolvedDocId = item.docId.ifBlank {
                                    uiState.filteredCantos.firstOrNull { it.id == item.cantoId }?.docId
                                        ?: HymnNumberFormatter.buildDocId(
                                            section = "hymns",
                                            number = HymnNumberFormatter.resolveNumberAndSuffix(item.numero, "", "").first,
                                            numberSuffix = HymnNumberFormatter.resolveNumberAndSuffix(item.numero, "", "").second
                                        )
                                }
                                onOpenCanto(resolvedDocId, emptySet())
                            },
                            onRequestClearHistory = { showClearHistoryDialog = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SearchResultsList(
    query: String,
    response: SearchResponse?,
    matchingEstribillos: List<Estribillo>,
    matchingCoritos: List<Corito>,
    onOpenCanto: (String, Set<String>) -> Unit,
    onOpenEstribillo: (String) -> Unit,
    onOpenCorito: (String) -> Unit,
    onToggleFavorite: (Canto) -> Unit,
    onApplySuggestion: (String) -> Unit
) {
    val results = response?.results.orEmpty()
    val parsedNumeric = remember(query) { HymnNumberFormatter.parseNumericQuery(query) }
    val exactNumberVariants = remember(parsedNumeric, results) {
        if (parsedNumeric != null && parsedNumeric.second == null) {
            results
                .map { it.canto }
                .filter { it.numeroBase == parsedNumeric.first }
                .sortedWith(compareBy<Canto> { it.numeroBase }.thenBy { it.numberSuffix })
        } else {
            emptyList()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (exactNumberVariants.size > 1) {
            item(key = "numeric_variant_selector_${parsedNumeric?.first}") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("numeric_variant_selector_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.variant_selector_subtitle,
                                exactNumberVariants.first().numeroBase
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            exactNumberVariants.forEach { variant ->
                                AssistChip(
                                    onClick = { onOpenCanto(variant.docId, emptySet()) },
                                    label = {
                                        Text(
                                            text = "${variant.displayNumber} · ${HymnSearchEngine.formatDisplayTitle(variant.titulo)}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.testTag("variant_chip_${variant.displayNumber}")
                                )
                            }
                        }
                    }
                }
            }
        }

        if (response != null) {
            item(key = "search_header") {
                if (response.isSemanticFallback) {
                    DidYouMeanBanner(
                        suggestions = response.didYouMeanSuggestions,
                        onApplySuggestion = onApplySuggestion
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.semantic_suggestions),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    Text(
                        text = "${results.size} ${if (results.size == 1) "himno" else "himnos"} · ${response.elapsedMs} ms",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (matchingCoritos.isNotEmpty()) {
            item(key = "search_coritos_label") {
                Text(
                    text = "Estribillos coincidentes (${matchingCoritos.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            items(
                items = matchingCoritos,
                key = { "search_corito_${it.docId}" },
                contentType = { "search_corito" }
            ) { corito ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenCorito(corito.docId) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = if (corito.displayNumber.isNotBlank()) "Est. ${corito.displayNumber}" else "Estribillo",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = HymnSearchEngine.formatDisplayTitle(corito.titulo),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (matchingEstribillos.isNotEmpty()) {
            item(key = "search_estribillos_label") {
                Text(
                    text = "Estribillos Oficiales coincidentes (${matchingEstribillos.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            items(
                items = matchingEstribillos,
                key = { "search_estribillo_${it.docId.ifBlank { it.displayNumber }}" },
                contentType = { "search_estribillo" }
            ) { est ->
                val estKey = est.docId.ifBlank {
                    HymnNumberFormatter.buildDocId("refrains", est.numero, est.numberSuffix)
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenEstribillo(estKey) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Oficial ${est.displayNumber}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = HymnSearchEngine.formatDisplayTitle(est.titulo),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        items(
            items = results,
            key = { "${it.canto.docId.ifBlank { it.canto.id.toString() }}_${it.matchType.name}" },
            contentType = { "search_result" }
        ) { result ->
            SearchResultItemCard(
                result = result,
                query = query,
                onClick = { onOpenCanto(result.canto.docId, result.highlightTerms) },
                onToggleFavorite = { onToggleFavorite(result.canto) }
            )
        }
    }
}

@Composable
private fun DidYouMeanBanner(
    suggestions: List<String>,
    onApplySuggestion: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("did_you_mean_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = stringResource(R.string.did_you_mean),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEachIndexed { idx, suggestion ->
                    AssistChip(
                        onClick = { onApplySuggestion(suggestion) },
                        label = {
                            Text(text = suggestion, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.testTag("suggestion_chip_$idx")
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultItemCard(
    result: SearchResult,
    query: String,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val canto = result.canto
    val displayTitle = remember(canto.titulo) { HymnSearchEngine.formatDisplayTitle(canto.titulo) }
    val highlightedTitle = remember(displayTitle, query, result.highlightTerms) {
        HymnSearchEngine.highlightText(
            rawText = displayTitle,
            query = query,
            highlightTerms = result.highlightTerms,
            highlightBg = SearchHighlightBg,
            highlightTextColor = SearchHighlightText
        )
    }
    val highlightedSnippet = remember(result.matchedSnippet, query, result.highlightTerms) {
        result.matchedSnippet?.let {
            HymnSearchEngine.highlightText(
                rawText = it,
                query = query,
                highlightTerms = result.highlightTerms,
                highlightBg = SearchHighlightBg,
                highlightTextColor = SearchHighlightText
            )
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("search_result_card_${canto.displayNumber}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (result.matchType == SearchMatchType.EXACT_NUMBER) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (result.matchType == SearchMatchType.EXACT_NUMBER) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = canto.displayNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (result.matchType == SearchMatchType.EXACT_NUMBER) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = highlightedTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = buildString {
                                append(result.matchType.label)
                                result.matchedStanzaLabel?.let { append(" · ").append(it) }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (canto.audioUrl.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Outlined.Headphones,
                            contentDescription = "Audio disponible",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (highlightedSnippet != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = highlightedSnippet,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = LoraFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("favorite_toggle_${canto.displayNumber}")
            ) {
                Icon(
                    imageVector = if (canto.favoritos) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (canto.favoritos) {
                        stringResource(R.string.favorite_remove)
                    } else {
                        stringResource(R.string.favorite_add)
                    },
                    tint = if (canto.favoritos) FavoriteStarGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HymnsCatalogList(
    cantos: List<Canto>,
    availableTags: List<String>,
    selectedTag: String?,
    onSelectTag: (String?) -> Unit,
    onOpenCanto: (Canto) -> Unit,
    onToggleFavorite: (Canto) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (availableTags.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTag == null,
                    onClick = { onSelectTag(null) },
                    label = { Text("Todos") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                availableTags.forEach { tag ->
                    FilterChip(
                        selected = selectedTag == tag,
                        onClick = { onSelectTag(tag) },
                        label = { Text(tag) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .testTag("hymns_catalog_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = cantos,
                key = { it.docId.ifBlank { "id_${it.id}" } },
                contentType = { "canto_row" }
            ) { canto ->
                CantoRowCard(
                    canto = canto,
                    onClick = { onOpenCanto(canto) },
                    onToggleFavorite = { onToggleFavorite(canto) }
                )
            }
        }
    }
}

@Composable
private fun FavoritesCatalogList(
    favorites: List<Canto>,
    onOpenCanto: (Canto) -> Unit,
    onToggleFavorite: (Canto) -> Unit
) {
    if (favorites.isEmpty()) {
        CatalogEmptyState(
            icon = Icons.Outlined.StarBorder,
            title = stringResource(R.string.empty_favorites_title),
            subtitle = stringResource(R.string.empty_favorites_desc)
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            items = favorites,
            key = { it.docId.ifBlank { "id_${it.id}" } },
            contentType = { "canto_row" }
        ) { canto ->
            CantoRowCard(
                canto = canto,
                onClick = { onOpenCanto(canto) },
                onToggleFavorite = { onToggleFavorite(canto) }
            )
        }
    }
}

@Composable
private fun HistoryCatalogList(
    history: List<HistorialItem>,
    onOpenHistoryItem: (HistorialItem) -> Unit,
    onRequestClearHistory: () -> Unit
) {
    if (history.isEmpty()) {
        CatalogEmptyState(
            icon = Icons.Outlined.History,
            title = stringResource(R.string.empty_history_title),
            subtitle = stringResource(R.string.empty_history_desc)
        )
        return
    }

    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("es-MX"))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Últimos ${history.size} cantos vistos",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onRequestClearHistory,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("clear_history_button"),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.clear_history),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = history,
                key = { it.id },
                contentType = { "history_row" }
            ) { item ->
                val formattedDate = remember(item.timestampMillis) {
                    dateFormatter.format(Date(item.timestampMillis))
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenHistoryItem(item) }
                        .testTag("history_item_${item.docId.ifBlank { item.cantoId.toString() }}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = item.numero,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = HymnSearchEngine.formatDisplayTitle(item.titulo),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CantoRowCard(
    canto: Canto,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val displayTitle = remember(canto.titulo) { HymnSearchEngine.formatDisplayTitle(canto.titulo) }
    val previewLine = remember(canto.letra_completa) {
        canto.letra_completa.firstOrNull()?.texto?.lineSequence()?.firstOrNull()?.trim().orEmpty()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("hymn_card_${canto.displayNumber}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 11.dp, bottom = 11.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = canto.displayNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (previewLine.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = previewLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (canto.audioUrl.isNotBlank()) {
                Icon(
                    imageVector = Icons.Outlined.Headphones,
                    contentDescription = "Audio disponible",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .size(18.dp)
                )
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("list_favorite_${canto.displayNumber}")
            ) {
                Icon(
                    imageVector = if (canto.favoritos) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (canto.favoritos) {
                        stringResource(R.string.favorite_remove)
                    } else {
                        stringResource(R.string.favorite_add)
                    },
                    tint = if (canto.favoritos) FavoriteStarGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CatalogEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
