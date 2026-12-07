package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Canto
import com.example.data.model.HistorialItem
import com.example.data.preferences.ThemeMode
import com.example.search.HymnSearchEngine
import com.example.search.SearchMatchType
import com.example.search.SearchResult
import com.example.ui.theme.FavoriteStarGold
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SearchHighlightBg
import com.example.ui.theme.SearchHighlightText
import com.example.ui.viewmodel.HomeUiState
import com.example.ui.viewmodel.MainTab
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(
    uiState: HomeUiState,
    themeMode: ThemeMode,
    onSearchQueryChange: (String) -> Unit,
    onSelectTab: (MainTab) -> Unit,
    onSelectTag: (String?) -> Unit,
    onOpenCanto: (cantoId: Int, highlightTerms: Set<String>) -> Unit,
    onOpenEstribillo: (numero: Int) -> Unit,
    onToggleFavorite: (Canto) -> Unit,
    onClearHistory: () -> Unit,
    onApplySuggestion: (String) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onOpenInfoInicial: () -> Unit,
    onOpenPortada: () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(R.string.clear_history_confirm_title)) },
            text = { Text(stringResource(R.string.clear_history_confirm_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearHistoryDialog = false
                    },
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text(
                        stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_ebp),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(44.dp)
                            .padding(end = 10.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (uiState.totalCantos > 0) {
                                "${stringResource(R.string.app_subtitle)} · ${uiState.totalCantos} cantos · ${uiState.estribillos.size} estribillos"
                            } else {
                                stringResource(R.string.app_subtitle)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { onToggleTheme(isDark) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (isDark) {
                                stringResource(R.string.reading_mode_light)
                            } else {
                                stringResource(R.string.reading_mode_dark)
                            },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onOpenInfoInicial,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("info_inicial_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalance,
                            contentDescription = stringResource(R.string.info_inicial_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    IconButton(
                        onClick = onOpenPortada,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("portada_info_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MenuBook,
                            contentDescription = stringResource(R.string.info_portada),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Always-visible large Search Bar
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("search_bar_input"),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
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
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("clear_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = stringResource(R.string.clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() })
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Quick-access buttons below search bar: Favoritos, Historial, Todos, Estribillos + Principios EBP
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickNavPill(
                        label = stringResource(R.string.tab_all_hymns),
                        count = uiState.totalCantos,
                        selected = uiState.searchQuery.isBlank() && uiState.activeTab == MainTab.ALL_HYMNS,
                        icon = Icons.Outlined.LibraryMusic,
                        onClick = {
                            if (uiState.searchQuery.isNotBlank()) onSearchQueryChange("")
                            onSelectTab(MainTab.ALL_HYMNS)
                        },
                        modifier = Modifier.testTag("tab_all_hymns")
                    )

                    QuickNavPill(
                        label = stringResource(R.string.tab_estribillos),
                        count = uiState.estribillos.size,
                        selected = uiState.searchQuery.isBlank() && uiState.activeTab == MainTab.ESTRIBILLOS,
                        icon = Icons.Outlined.QueueMusic,
                        onClick = {
                            if (uiState.searchQuery.isNotBlank()) onSearchQueryChange("")
                            onSelectTab(MainTab.ESTRIBILLOS)
                        },
                        modifier = Modifier.testTag("tab_estribillos")
                    )

                    QuickNavPill(
                        label = stringResource(R.string.tab_favorites),
                        count = uiState.favoriteCantos.size,
                        selected = uiState.searchQuery.isBlank() && uiState.activeTab == MainTab.FAVORITES,
                        icon = if (uiState.activeTab == MainTab.FAVORITES && uiState.searchQuery.isBlank()) {
                            Icons.Filled.Star
                        } else {
                            Icons.Outlined.StarBorder
                        },
                        onClick = {
                            if (uiState.searchQuery.isNotBlank()) onSearchQueryChange("")
                            onSelectTab(MainTab.FAVORITES)
                        },
                        modifier = Modifier.testTag("tab_favorites")
                    )

                    QuickNavPill(
                        label = stringResource(R.string.tab_history),
                        count = uiState.historyItems.size,
                        selected = uiState.searchQuery.isBlank() && uiState.activeTab == MainTab.HISTORY,
                        icon = Icons.Outlined.History,
                        onClick = {
                            if (uiState.searchQuery.isNotBlank()) onSearchQueryChange("")
                            onSelectTab(MainTab.HISTORY)
                        },
                        modifier = Modifier.testTag("tab_history")
                    )

                    QuickNavPill(
                        label = stringResource(R.string.info_inicial_short),
                        count = 0,
                        selected = false,
                        icon = Icons.Outlined.AccountBalance,
                        onClick = onOpenInfoInicial,
                        modifier = Modifier.testTag("tab_info_inicial")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Body
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Cargando himnario offline…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (uiState.searchQuery.isNotBlank()) {
                    SearchResultsContent(
                        query = uiState.searchQuery,
                        response = uiState.searchResponse,
                        onOpenCanto = onOpenCanto,
                        onToggleFavorite = onToggleFavorite,
                        onApplySuggestion = onApplySuggestion
                    )
                } else {
                    when (uiState.activeTab) {
                        MainTab.ALL_HYMNS -> AllHymnsContent(
                            cantos = uiState.filteredCantos,
                            availableTags = uiState.availableTags,
                            selectedTag = uiState.selectedTag,
                            onSelectTag = onSelectTag,
                            onOpenCanto = { onOpenCanto(it.id, emptySet()) },
                            onToggleFavorite = onToggleFavorite
                        )

                        MainTab.FAVORITES -> FavoritesContent(
                            favorites = uiState.favoriteCantos,
                            onOpenCanto = { onOpenCanto(it.id, emptySet()) },
                            onToggleFavorite = onToggleFavorite
                        )

                        MainTab.HISTORY -> HistoryContent(
                            history = uiState.historyItems,
                            onOpenCantoId = { cantoId -> onOpenCanto(cantoId, emptySet()) },
                            onRequestClearHistory = { showClearHistoryDialog = true }
                        )

                        MainTab.ESTRIBILLOS -> EstribillosContent(
                            estribillos = uiState.estribillos,
                            colofon = uiState.informacionInicial?.colofon_estribillos.orEmpty(),
                            onOpenEstribillo = onOpenEstribillo
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNavPill(
    label: String,
    count: Int,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) MaterialTheme.colorScheme.primary else contentColor
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (count > 0 && label != "Todos") {
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "($count)",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun SearchResultsContent(
    query: String,
    response: com.example.search.SearchResponse?,
    onOpenCanto: (Int, Set<String>) -> Unit,
    onToggleFavorite: (Canto) -> Unit,
    onApplySuggestion: (String) -> Unit
) {
    val results = response?.results.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (response != null) {
            item(key = "search_header") {
                if (response.isSemanticFallback) {
                    DidYouMeanCard(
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
                        text = "${results.size} ${if (results.size == 1) "resultado" else "resultados"} · ${response.elapsedMs} ms",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }

        items(
            items = results,
            key = { "${it.canto.id}_${it.matchType.name}" }
        ) { result ->
            SearchResultCard(
                result = result,
                query = query,
                onClick = { onOpenCanto(result.canto.id, result.highlightTerms) },
                onToggleFavorite = { onToggleFavorite(result.canto) }
            )
        }
    }
}

@Composable
private fun DidYouMeanCard(
    suggestions: List<String>,
    onApplySuggestion: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("did_you_mean_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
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
                            Text(
                                text = suggestion,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("suggestion_chip_$idx")
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    result: SearchResult,
    query: String,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val canto = result.canto
    val displayTitle = remember(canto.titulo) {
        HymnSearchEngine.formatDisplayTitle(canto.titulo)
    }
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
            .testTag("search_result_card_${canto.numero}"),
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
            // Hymn Number Pill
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
                    text = canto.numero,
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
                    .testTag("favorite_toggle_${canto.numero}")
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
private fun AllHymnsContent(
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
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedTag == null,
                    onClick = { onSelectTag(null) },
                    label = { Text("Todos") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                availableTags.forEach { tag ->
                    FilterChip(
                        selected = selectedTag == tag,
                        onClick = { onSelectTag(tag) },
                        label = {
                            Text(tag.replaceFirstChar { it.uppercaseChar() })
                        },
                        colors = FilterChipDefaults.filterChipColors(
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
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = cantos,
                key = { it.id }
            ) { canto ->
                CantoListCard(
                    canto = canto,
                    onClick = { onOpenCanto(canto) },
                    onToggleFavorite = { onToggleFavorite(canto) }
                )
            }
        }
    }
}

@Composable
private fun FavoritesContent(
    favorites: List<Canto>,
    onOpenCanto: (Canto) -> Unit,
    onToggleFavorite: (Canto) -> Unit
) {
    if (favorites.isEmpty()) {
        EmptyStateBox(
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(
            items = favorites,
            key = { it.id }
        ) { canto ->
            CantoListCard(
                canto = canto,
                onClick = { onOpenCanto(canto) },
                onToggleFavorite = { onToggleFavorite(canto) }
            )
        }
    }
}

@Composable
private fun HistoryContent(
    history: List<HistorialItem>,
    onOpenCantoId: (Int) -> Unit,
    onRequestClearHistory: () -> Unit
) {
    if (history.isEmpty()) {
        EmptyStateBox(
            icon = Icons.Outlined.History,
            title = stringResource(R.string.empty_history_title),
            subtitle = stringResource(R.string.empty_history_desc)
        )
        return
    }

    val dateFormatter = remember {
        SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("es", "MX"))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = history,
                key = { it.id }
            ) { item ->
                val formattedDate = remember(item.timestampMillis) {
                    dateFormatter.format(Date(item.timestampMillis))
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenCantoId(item.cantoId) }
                        .testTag("history_item_${item.cantoId}"),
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
private fun CantoListCard(
    canto: Canto,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val displayTitle = remember(canto.titulo) {
        HymnSearchEngine.formatDisplayTitle(canto.titulo)
    }
    val previewLine = remember(canto.letra_completa) {
        canto.letra_completa.firstOrNull()?.texto?.lineSequence()?.firstOrNull()?.trim().orEmpty()
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("hymn_card_${canto.numero}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = canto.numero,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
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

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("list_favorite_${canto.numero}")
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
private fun EmptyStateBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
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
