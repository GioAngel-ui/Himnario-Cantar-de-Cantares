package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.Canto
import com.example.data.model.HymnNumberFormatter
import com.example.data.model.RemoteAppTheme
import com.example.data.model.SyncPhase
import com.example.data.model.SyncUiState
import com.example.search.HymnSearchEngine
import com.example.ui.theme.FavoriteStarGold
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.relativeLuminance
import com.example.ui.viewmodel.HomeUiState
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    uiState: HomeUiState,
    searchQuery: String = uiState.searchQuery,
    playlistsCount: Int = 0,
    onSearchQueryChange: (String) -> Unit,
    onOpenSection: (CatalogSection) -> Unit,
    onOpenPlaylists: () -> Unit = {},
    onOpenCanto: (docId: String, highlightTerms: Set<String>) -> Unit,
    onOpenEstribillo: (docId: String) -> Unit,
    onOpenCorito: (docId: String) -> Unit,
    onToggleFavorite: (Canto) -> Unit,
    onApplySuggestion: (String) -> Unit,
    onRetrySync: () -> Unit,
    onLoadLocalBackup: () -> Unit,
    onOpenPersonalizacion: () -> Unit,
    onOpenInfoInicial: () -> Unit,
    onOpenPortada: () -> Unit,
    onOpenStories: () -> Unit = {}
) {
    val focusManager = LocalFocusManager.current
    val syncState = uiState.syncState
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    var variantPickerCandidates by remember { mutableStateOf<List<Canto>>(emptyList()) }
    val isSearching = searchQuery.isNotBlank()

    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    BackHandler(enabled = isSearching && !drawerState.isOpen) {
        focusManager.clearFocus()
        onSearchQueryChange("")
    }

    fun handleQuickNumericSearch() {
        focusManager.clearFocus()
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

    fun closeDrawerAnd(action: () -> Unit) {
        coroutineScope.launch {
            drawerState.close()
            action()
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

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isSearching,
        drawerContent = {
            HomeNavigationDrawerContent(
                uiState = uiState,
                playlistsCount = playlistsCount,
                onOpenHimnos = { closeDrawerAnd { onOpenSection(CatalogSection.HYMNS) } },
                onOpenEstribillosOficiales = { closeDrawerAnd { onOpenSection(CatalogSection.ESTRIBILLOS) } },
                onOpenEstribillos = { closeDrawerAnd { onOpenSection(CatalogSection.CORITOS) } },
                onOpenPrincipios = { closeDrawerAnd(onOpenInfoInicial) },
                onOpenCreditos = { closeDrawerAnd(onOpenPortada) },
                onOpenFavoritos = { closeDrawerAnd { onOpenSection(CatalogSection.FAVORITES) } },
                onOpenHistorial = { closeDrawerAnd { onOpenSection(CatalogSection.HISTORY) } },
                onOpenPlaylists = { closeDrawerAnd(onOpenPlaylists) },
                onOpenOpciones = { closeDrawerAnd(onOpenPersonalizacion) }
            )
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .displayCutoutPadding()
            ) {
                if (uiState.totalCantos == 0 && syncState.phase == SyncPhase.OFFLINE_INITIAL_REQUIRED) {
                    InitialOfflineRequiredView(
                        onRetrySync = onRetrySync,
                        onLoadLocalBackup = onLoadLocalBackup
                    )
                } else if (uiState.isLoading || (uiState.totalCantos == 0 && syncState.phase == SyncPhase.INITIAL_SYNCING)) {
                    InitialSyncProgressView(syncState = syncState)
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                            .align(Alignment.TopCenter)
                    ) {
                        // 1. Hero banner collapses smoothly while searching WITHOUT unmounting HomeSearchBar
                        AnimatedVisibility(
                            visible = !isSearching,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            HomeHeroBanner(
                                uiState = uiState,
                                onOpenMenu = {
                                    focusManager.clearFocus()
                                    coroutineScope.launch { drawerState.open() }
                                },
                                onOpenStories = onOpenStories
                            )
                        }

                        // Subtle loading bar without technical labels
                        if (!isSearching && (syncState.phase == SyncPhase.CHECKING || syncState.phase == SyncPhase.UPDATING)) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        // 2. Single persistent Search Bar (never unmounted so keyboard & cursor stay steady)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isSearching) Modifier.statusBarsPadding() else Modifier)
                                .padding(
                                    start = if (isSearching) 8.dp else 18.dp,
                                    end = 18.dp,
                                    top = if (isSearching) 10.dp else 4.dp,
                                    bottom = 10.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSearching) {
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onSearchQueryChange("")
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("search_exit_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.back),
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                            HomeSearchBar(
                                query = searchQuery,
                                onQueryChange = onSearchQueryChange,
                                onDone = { handleQuickNumericSearch() },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // 3. Switch ONLY content below the persistent search bar
                        if (isSearching) {
                            Box(modifier = Modifier.weight(1f)) {
                                SearchResultsList(
                                    query = searchQuery,
                                    response = uiState.searchResponse,
                                    matchingEstribillos = uiState.matchingEstribillos,
                                    matchingCoritos = uiState.matchingCoritos,
                                    onOpenCanto = { docId, _ ->
                                        focusManager.clearFocus()
                                        onOpenCanto(docId, emptySet())
                                    },
                                    onOpenEstribillo = { docId ->
                                        focusManager.clearFocus()
                                        onOpenEstribillo(docId)
                                    },
                                    onOpenCorito = { docId ->
                                        focusManager.clearFocus()
                                        onOpenCorito(docId)
                                    },
                                    onToggleFavorite = onToggleFavorite,
                                    onApplySuggestion = onApplySuggestion
                                )
                            }
                        } else {
                            HomeMainCardsContent(
                                uiState = uiState,
                                onOpenSection = onOpenSection,
                                onOpenPersonalizacion = onOpenPersonalizacion,
                                onOpenInfoInicial = onOpenInfoInicial,
                                onOpenPortada = onOpenPortada,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeNavigationDrawerContent(
    uiState: HomeUiState,
    playlistsCount: Int,
    onOpenHimnos: () -> Unit,
    onOpenEstribillosOficiales: () -> Unit,
    onOpenEstribillos: () -> Unit,
    onOpenPrincipios: () -> Unit,
    onOpenCreditos: () -> Unit,
    onOpenFavoritos: () -> Unit,
    onOpenHistorial: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenOpciones: () -> Unit
) {
    ModalDrawerSheet(
        modifier = Modifier
            .widthIn(max = 312.dp)
            .testTag("home_navigation_drawer"),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerContentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp)
        ) {
            // Drawer Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_ebp),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = LoraFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Cantar de Cantares",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 1. Himnos
            DrawerMenuItem(
                label = stringResource(R.string.tab_all_hymns),
                icon = Icons.Outlined.LibraryMusic,
                badge = "${uiState.totalCantos}",
                onClick = onOpenHimnos,
                testTag = "drawer_item_himnos"
            )
            // 2. Estribillos Oficiales
            DrawerMenuItem(
                label = stringResource(R.string.tab_estribillos),
                icon = Icons.AutoMirrored.Outlined.QueueMusic,
                badge = "${uiState.estribillos.size}",
                onClick = onOpenEstribillosOficiales,
                testTag = "drawer_item_estribillos_oficiales"
            )
            // 3. Estribillos
            DrawerMenuItem(
                label = stringResource(R.string.tab_coritos),
                icon = Icons.Outlined.MusicNote,
                badge = "${uiState.coritos.size}",
                onClick = onOpenEstribillos,
                testTag = "drawer_item_estribillos"
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 4. Principios EBP
            DrawerMenuItem(
                label = stringResource(R.string.info_inicial_short),
                icon = Icons.Outlined.AccountBalance,
                onClick = onOpenPrincipios,
                testTag = "drawer_item_principios"
            )
            // 5. Créditos y Reseña
            DrawerMenuItem(
                label = stringResource(R.string.info_portada),
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                onClick = onOpenCreditos,
                testTag = "drawer_item_creditos"
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 6. Favoritos
            DrawerMenuItem(
                label = stringResource(R.string.tab_favorites),
                icon = Icons.Filled.Star,
                iconTint = FavoriteStarGold,
                badge = "${uiState.favoriteCantos.size}",
                onClick = onOpenFavoritos,
                testTag = "drawer_item_favoritos"
            )
            // 7. Historial
            DrawerMenuItem(
                label = stringResource(R.string.tab_history),
                icon = Icons.Outlined.History,
                badge = "${uiState.historyItems.size}",
                onClick = onOpenHistorial,
                testTag = "drawer_item_historial"
            )
            // 8. Listas personalizadas
            DrawerMenuItem(
                label = stringResource(R.string.menu_playlists),
                icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                badge = if (playlistsCount > 0) "$playlistsCount" else null,
                onClick = onOpenPlaylists,
                testTag = "drawer_item_playlists"
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // 9. Opciones (temas, pantalla completa, lectura y actualización)
            DrawerMenuItem(
                label = stringResource(R.string.menu_options),
                icon = Icons.Outlined.Settings,
                onClick = onOpenOpciones,
                testTag = "drawer_item_opciones"
            )
        }
    }
}

@Composable
private fun DrawerMenuItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    badge: String? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        selected = false,
        onClick = onClick,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        },
        badge = if (badge != null) {
            {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            null
        },
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface,
            unselectedIconColor = iconTint,
            unselectedBadgeColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        modifier = Modifier
            .padding(NavigationDrawerItemDefaults.ItemPadding)
            .testTag(testTag)
    )
}

@Composable
private fun HomeHeroBanner(
    uiState: HomeUiState,
    onOpenMenu: () -> Unit,
    onOpenStories: () -> Unit
) {
    val activeTheme = uiState.activeRemoteTheme
    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(262.dp)
            .testTag("home_templo_hero")
    ) {
        val remoteBanner = activeTheme?.bannerImageUrl.orEmpty()
        if (remoteBanner.isNotBlank()) {
            AsyncImage(
                model = remoteBanner,
                contentDescription = "Templo Mayor El Buen Pastor",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.templo_mayor),
                contentDescription = "Templo Mayor El Buen Pastor",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        val heroScrimBrush = remember(bgColor) {
            Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0x880B101A),
                    0.34f to Color(0x280B101A),
                    0.70f to Color(0xAA0B101A),
                    0.94f to bgColor.copy(alpha = 0.94f),
                    1.0f to bgColor
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(heroScrimBrush)
        )

        // Top-left hamburger menu button (3 horizontal lines)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassActionIconButton(
                icon = Icons.Filled.Menu,
                contentDescription = stringResource(R.string.drawer_open_menu),
                onClick = onOpenMenu,
                testTag = "home_drawer_menu_button"
            )
        }

        // Hero Identity Overlay (EBP Shield + Serif Title)
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val hasActiveStories = uiState.activeAnnouncements.isNotEmpty()
            val hasUnseenStories = remember(uiState.activeAnnouncements, uiState.seenAnnouncementIds) {
                uiState.activeAnnouncements.any { it.id !in uiState.seenAnnouncementIds }
            }
            val unseenRingBrush = remember {
                Brush.sweepGradient(
                    listOf(
                        Color(0xFFFFD54F),
                        Color(0xFFFF9800),
                        Color(0xFFE65100),
                        Color(0xFFFFCA28),
                        Color(0xFFFFD54F)
                    )
                )
            }
            val seenRingBrush = remember {
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.45f),
                        Color.White.copy(alpha = 0.30f)
                    )
                )
            }
            val storyRingModifier = if (hasActiveStories) {
                val ringBrush = if (hasUnseenStories) unseenRingBrush else seenRingBrush
                Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .border(width = 3.dp, brush = ringBrush, shape = CircleShape)
                    .clickable(
                        onClickLabel = stringResource(R.string.stories_emblem_open),
                        onClick = onOpenStories
                    )
                    .padding(5.dp)
                    .testTag("home_emblem_stories_button")
            } else {
                Modifier.size(62.dp)
            }

            Box(
                modifier = storyRingModifier,
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    border = if (hasActiveStories) {
                        BorderStroke(1.5.dp, Color(0xCC0B101A))
                    } else {
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    },
                    modifier = Modifier.fillMaxSize()
                ) {
                    val remoteLogo = activeTheme?.logoImageUrl.orEmpty()
                    if (remoteLogo.isNotBlank()) {
                        AsyncImage(
                            model = remoteLogo,
                            contentDescription = if (hasActiveStories) {
                                stringResource(R.string.stories_emblem_open)
                            } else {
                                stringResource(R.string.app_name)
                            },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.logo_ebp),
                            contentDescription = if (hasActiveStories) {
                                stringResource(R.string.stories_emblem_open)
                            } else {
                                stringResource(R.string.app_name)
                            },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CANTAR DE CANTARES",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD8A8)
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Iglesia del Dios Vivo · El Buen Pastor",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeMainCardsContent(
    uiState: HomeUiState,
    onOpenSection: (CatalogSection) -> Unit,
    onOpenPersonalizacion: () -> Unit,
    onOpenInfoInicial: () -> Unit,
    onOpenPortada: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTheme = uiState.activeRemoteTheme

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Seasonal banner if active
        if (activeTheme != null && (activeTheme.announcementText.isNotBlank() || activeTheme.motto.isNotBlank())) {
            RemoteAnnouncementCard(
                theme = activeTheme,
                onClick = onOpenPersonalizacion
            )
        }

        // 1. HIMNOS (only title + count, no extra legends)
        FeaturedHymnsCard(
            totalCantos = uiState.totalCantos,
            onClick = { onOpenSection(CatalogSection.HYMNS) }
        )

        // 2 & 3. ESTRIBILLOS OFICIALES + ESTRIBILLOS (only title + dynamic count)
        val colorScheme = MaterialTheme.colorScheme
        val isDark = relativeLuminance(colorScheme.background) < 0.25f

        val officialCardBrush = remember(colorScheme.surface, colorScheme.surfaceContainerHigh, colorScheme.secondaryContainer, colorScheme.primaryContainer, isDark) {
            if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        lerp(colorScheme.surfaceContainerHigh, colorScheme.secondaryContainer, 0.48f),
                        lerp(colorScheme.surface, colorScheme.secondaryContainer, 0.20f)
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        lerp(colorScheme.surface, colorScheme.secondaryContainer, 0.78f),
                        lerp(colorScheme.surface, colorScheme.primaryContainer, 0.34f)
                    )
                )
            }
        }
        val officialIconBrush = remember(colorScheme.secondary, colorScheme.primary) {
            Brush.linearGradient(
                colors = listOf(
                    colorScheme.secondary,
                    lerp(colorScheme.secondary, colorScheme.primary, 0.38f)
                )
            )
        }

        val coritosCardBrush = remember(colorScheme.surface, colorScheme.surfaceContainerHigh, colorScheme.primaryContainer, colorScheme.tertiaryContainer, isDark) {
            if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        lerp(colorScheme.surfaceContainerHigh, colorScheme.primaryContainer, 0.52f),
                        lerp(colorScheme.surface, colorScheme.tertiaryContainer, 0.24f)
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        lerp(colorScheme.surface, colorScheme.primaryContainer, 0.80f),
                        lerp(colorScheme.surface, colorScheme.tertiaryContainer, 0.42f)
                    )
                )
            }
        }
        val coritosIconBrush = remember(colorScheme.primary, colorScheme.tertiary) {
            Brush.linearGradient(
                colors = listOf(
                    colorScheme.primary,
                    lerp(colorScheme.primary, colorScheme.tertiary, 0.42f)
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TwinSectionCard(
                title = stringResource(R.string.tab_estribillos),
                countLabel = "${uiState.estribillos.size} estribillos oficiales",
                icon = Icons.AutoMirrored.Outlined.QueueMusic,
                containerBrush = officialCardBrush,
                iconBadgeBrush = officialIconBrush,
                iconTint = if (relativeLuminance(colorScheme.secondary) > 0.50f) Color(0xFF1A1410) else Color.White,
                accentColor = colorScheme.secondary,
                onContainerColor = colorScheme.onSurface,
                isDark = isDark,
                alternatePattern = false,
                onClick = { onOpenSection(CatalogSection.ESTRIBILLOS) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("home_card_estribillos")
            )

            TwinSectionCard(
                title = stringResource(R.string.tab_coritos),
                countLabel = "${uiState.coritos.size} ${if (uiState.coritos.size == 1) "estribillo" else "estribillos"}",
                icon = Icons.Outlined.MusicNote,
                containerBrush = coritosCardBrush,
                iconBadgeBrush = coritosIconBrush,
                iconTint = if (relativeLuminance(colorScheme.primary) > 0.50f) Color(0xFF141210) else Color.White,
                accentColor = colorScheme.primary,
                onContainerColor = colorScheme.onSurface,
                isDark = isDark,
                alternatePattern = true,
                onClick = { onOpenSection(CatalogSection.CORITOS) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("home_card_coritos")
            )
        }

        // 4. Institutional row: ONLY Principios EBP and Créditos y Reseña
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickUtilityTile(
                title = stringResource(R.string.info_inicial_short),
                icon = Icons.Outlined.AccountBalance,
                iconTint = MaterialTheme.colorScheme.primary,
                onClick = onOpenInfoInicial,
                modifier = Modifier
                    .weight(1f)
                    .testTag("info_inicial_button")
            )
            QuickUtilityTile(
                title = stringResource(R.string.info_portada),
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                iconTint = MaterialTheme.colorScheme.secondary,
                onClick = onOpenPortada,
                modifier = Modifier
                    .weight(1f)
                    .testTag("portada_info_button")
            )
        }

        // Epigraph footer quote from Portada
        val epigraph = uiState.portada?.epigrafe_cita.orEmpty()
        val ref = uiState.portada?.epigrafe_referencia.orEmpty()
        if (epigraph.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenPortada),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "“$epigraph”",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = LoraFontFamily,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (ref.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ref,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun GlassActionIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0x70101622),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun HomeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.testTag("search_bar_input"),
        placeholder = {
            Text(
                text = "Buscar canto por número, título o letra…",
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
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("clear_search_button")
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
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unfocusedPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
            cursorColor = MaterialTheme.colorScheme.primary,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onDone() })
    )
}

@Composable
private fun FeaturedHymnsCard(
    totalCantos: Int,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isDarkSurface = relativeLuminance(colorScheme.background) < 0.25f

    val startColor = remember(colorScheme.primary, colorScheme.primaryContainer, isDarkSurface) {
        if (isDarkSurface) {
            lerp(colorScheme.primaryContainer, colorScheme.primary, 0.34f)
        } else {
            colorScheme.primary
        }
    }
    val midColor = remember(startColor, colorScheme.secondary, isDarkSurface) {
        if (isDarkSurface) {
            lerp(startColor, colorScheme.secondary, 0.20f)
        } else {
            lerp(startColor, colorScheme.secondary, 0.24f)
        }
    }
    val endColor = remember(startColor, colorScheme.tertiary, colorScheme.surfaceContainerHigh, isDarkSurface) {
        if (isDarkSurface) {
            lerp(colorScheme.surfaceContainerHigh, colorScheme.primary, 0.26f)
        } else {
            lerp(startColor, Color(0xFF0E1420), 0.24f)
        }
    }

    val cardTextColor = if (relativeLuminance(startColor) > 0.48f) Color(0xFF141210) else Color.White
    val glowHighlight = if (isDarkSurface) colorScheme.primary else Color.White
    val cardBorder = BorderStroke(
        width = 1.dp,
        brush = Brush.verticalGradient(
            listOf(
                cardTextColor.copy(alpha = if (isDarkSurface) 0.34f else 0.28f),
                cardTextColor.copy(alpha = 0.08f)
            )
        )
    )

    val featuredBrush = remember(startColor, midColor, endColor) {
        Brush.linearGradient(
            colors = listOf(startColor, midColor, endColor)
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        color = startColor,
        contentColor = cardTextColor,
        border = cardBorder,
        shadowElevation = if (isDarkSurface) 6.dp else 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_card_hymns")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(featuredBrush)
                .drawBehind {
                    // Resplandor radial luminoso superior derecho
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glowHighlight.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.14f),
                            radius = size.maxDimension * 0.65f
                        ),
                        radius = size.maxDimension * 0.65f,
                        center = Offset(size.width * 0.88f, size.height * 0.14f)
                    )
                    // Resplandor cálido secundario inferior izquierdo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                colorScheme.secondary.copy(alpha = 0.20f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.12f, size.height * 1.05f),
                            radius = size.maxDimension * 0.50f
                        ),
                        radius = size.maxDimension * 0.50f,
                        center = Offset(size.width * 0.12f, size.height * 1.05f)
                    )
                    // Arcos melódicos concéntricos elegantes
                    val arcCenter = Offset(size.width * 0.94f, size.height * 0.50f)
                    drawCircle(
                        color = cardTextColor.copy(alpha = 0.09f),
                        radius = size.height * 0.62f,
                        center = arcCenter,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = cardTextColor.copy(alpha = 0.06f),
                        radius = size.height * 0.96f,
                        center = arcCenter,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                .padding(horizontal = 20.dp, vertical = 22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Medallón de cristal con ícono musical elevado
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cardTextColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, cardTextColor.copy(alpha = 0.28f)),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.LibraryMusic,
                                contentDescription = null,
                                tint = cardTextColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.tab_all_hymns),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 27.sp,
                                lineHeight = 32.sp
                            ),
                            color = cardTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(7.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = cardTextColor.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, cardTextColor.copy(alpha = 0.24f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(cardTextColor.copy(alpha = 0.88f), CircleShape)
                                )
                                Text(
                                    text = "$totalCantos himnos",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cardTextColor
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = CircleShape,
                    color = cardTextColor.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, cardTextColor.copy(alpha = 0.30f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Abrir Himnos",
                            tint = cardTextColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TwinSectionCard(
    title: String,
    countLabel: String,
    icon: ImageVector,
    containerBrush: Brush,
    iconBadgeBrush: Brush,
    iconTint: Color,
    accentColor: Color,
    onContainerColor: Color,
    isDark: Boolean,
    alternatePattern: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = onContainerColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    accentColor.copy(alpha = if (isDark) 0.50f else 0.36f),
                    accentColor.copy(alpha = if (isDark) 0.16f else 0.12f)
                )
            )
        ),
        shadowElevation = if (isDark) 4.dp else 5.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(containerBrush)
                .drawBehind {
                    val glowCenter = if (alternatePattern) {
                        Offset(size.width * 0.92f, size.height * 0.86f)
                    } else {
                        Offset(size.width * 0.92f, size.height * 0.14f)
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDark) 0.22f else 0.18f),
                                Color.Transparent
                            ),
                            center = glowCenter,
                            radius = size.maxDimension * 0.72f
                        ),
                        radius = size.maxDimension * 0.72f,
                        center = glowCenter
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = if (isDark) 0.14f else 0.11f),
                        radius = size.minDimension * 0.42f,
                        center = glowCenter,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = if (isDark) 0.08f else 0.07f),
                        radius = size.minDimension * 0.68f,
                        center = glowCenter,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Medallón vibrante con degradado
                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = accentColor,
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(iconBadgeBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.28f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Abrir $title",
                            tint = accentColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = LoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        lineHeight = 22.sp
                    ),
                    color = onContainerColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accentColor.copy(alpha = if (isDark) 0.22f else 0.13f),
                    border = BorderStroke(0.8.dp, accentColor.copy(alpha = if (isDark) 0.36f else 0.24f))
                ) {
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) onContainerColor else accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickUtilityTile(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RemoteAnnouncementCard(
    theme: RemoteAppTheme,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("remote_announcement_banner"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Campaign,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                val heading = theme.occasion.ifBlank { theme.name }
                if (heading.isNotBlank()) {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (theme.motto.isNotBlank()) {
                    Text(
                        text = theme.motto,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = LoraFontFamily,
                            fontStyle = FontStyle.Italic
                        ),
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (theme.announcementText.isNotBlank()) {
                    Text(
                        text = theme.announcementText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun InitialSyncProgressView(syncState: SyncUiState) {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = relativeLuminance(colorScheme.background) < 0.25f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.12f),
                            colorScheme.secondary.copy(alpha = if (isDark) 0.08f else 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.38f),
                        radius = size.minDimension * 0.72f
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.5f, size.height * 0.38f)
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp, vertical = 24.dp)
            .testTag("scripture_loading_view"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 360.dp)
        ) {
            // Emblema institucional elevado en medallón con halo sutil
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(104.dp)
                    .background(
                        color = colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.10f),
                        shape = CircleShape
                    )
                    .border(
                        width = 1.dp,
                        color = colorScheme.primary.copy(alpha = 0.24f),
                        shape = CircleShape
                    )
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.5.dp, colorScheme.secondary.copy(alpha = 0.45f)),
                    modifier = Modifier.size(86.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_ebp),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Ornamento editorial delicado
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(1.dp)
                        .background(colorScheme.secondary.copy(alpha = 0.55f))
                )
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(colorScheme.secondary, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .width(34.dp)
                        .height(1.dp)
                        .background(colorScheme.secondary.copy(alpha = 0.55f))
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Texto de la Escritura (Salmos 100:1) con tipografía editorial Lora
            Text(
                text = "“${stringResource(R.string.loading_scripture_verse)}”",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = LoraFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontSize = 23.sp,
                    lineHeight = 34.sp
                ),
                color = colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.10f),
                border = BorderStroke(0.8.dp, colorScheme.primary.copy(alpha = 0.24f))
            ) {
                Text(
                    text = stringResource(R.string.loading_scripture_ref).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.2.sp,
                    color = colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(34.dp))

            // Indicador minimalista y silencioso sin textos técnicos
            if (syncState.progress > 0f) {
                LinearProgressIndicator(
                    progress = { syncState.progress.coerceIn(0.08f, 1f) },
                    modifier = Modifier
                        .width(168.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = colorScheme.primary,
                    trackColor = colorScheme.primary.copy(alpha = 0.16f)
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(148.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = colorScheme.primary,
                    trackColor = colorScheme.primary.copy(alpha = 0.16f)
                )
            }
        }
    }
}

@Composable
private fun InitialOfflineRequiredView(
    onRetrySync: () -> Unit,
    onLoadLocalBackup: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(28.dp)
            .testTag("initial_offline_required_view"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 380.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    modifier = Modifier.size(34.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.sync_offline_initial_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.sync_offline_initial_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onRetrySync,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("retry_initial_sync_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.sync_retry))
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onLoadLocalBackup,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("load_local_backup_button")
            ) {
                Text(stringResource(R.string.sync_use_local_backup))
            }
        }
    }
}

@Composable
internal fun HymnVariantPickerDialog(
    number: Int,
    variants: List<Canto>,
    onSelect: (Canto) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = {
            Text(
                text = stringResource(R.string.variant_selector_title),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.variant_selector_subtitle, number),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                variants.forEach { variant ->
                    Surface(
                        onClick = { onSelect(variant) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("variant_picker_option_${variant.displayNumber}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = variant.displayNumber,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = HymnSearchEngine.formatDisplayTitle(variant.titulo),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
