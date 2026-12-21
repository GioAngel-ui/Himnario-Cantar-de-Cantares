package com.example

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.model.HymnNumberFormatter
import com.example.data.preferences.ThemeMode
import com.example.search.HymnSearchEngine
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.AnnouncementStoriesViewer
import com.example.ui.components.FullAudioPlayerSheet
import com.example.ui.components.GlobalMiniAudioBar
import com.example.ui.components.PersonalizacionSheet
import com.example.ui.components.ShareComposerSheet
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.CatalogSection
import com.example.ui.screens.CoritoReadingScreen
import com.example.ui.screens.EstribilloReadingScreen
import com.example.ui.screens.InformacionInicialScreen
import com.example.ui.screens.MainScreen
import com.example.ui.screens.PlaylistsScreen
import com.example.ui.screens.PortadaScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.screens.SectionCatalogScreen
import com.example.ui.theme.HimnarioTheme
import com.example.ui.viewmodel.HimnarioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: HimnarioViewModel = viewModel()
            // Solo observamos preferencias de tema en la raíz para aislar recomposiciones del NavHost
            val readingPrefs by viewModel.readingPreferences.collectAsStateWithLifecycle()
            val activeRemoteTheme by viewModel.activeRemoteThemeFlow.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.checkForUpdatesOnResume()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (readingPrefs.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val isAudioPlayerExpanded by viewModel.isAudioPlayerExpanded.collectAsStateWithLifecycle()
            val effectiveDarkForBars = darkTheme ||
                isAudioPlayerExpanded ||
                (readingPrefs.useRemoteTheme &&
                    activeRemoteTheme?.surfaceMode.equals("dark", ignoreCase = true))

            // Edge-to-Edge reactivo para Android 15/16 (contraste garantizado en barra de estado y navegación)
            LaunchedEffect(effectiveDarkForBars) {
                val barStyle = if (effectiveDarkForBars) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            var showPersonalizacion by remember { mutableStateOf(false) }
            var showStoriesViewer by remember { mutableStateOf(false) }
            var isReadingFullscreen by remember { mutableStateOf(false) }
            var isReadingControlsVisible by remember { mutableStateOf(false) }

            HimnarioTheme(
                darkTheme = darkTheme,
                palette = readingPrefs.themePalette,
                remoteTheme = activeRemoteTheme,
                useRemoteTheme = readingPrefs.useRemoteTheme
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground
                ) {
                    val navController = rememberNavController()

                    if (showPersonalizacion) {
                        val syncState by viewModel.syncStateFlow.collectAsStateWithLifecycle()
                        PersonalizacionSheet(
                            preferences = readingPrefs,
                            activeRemoteTheme = activeRemoteTheme,
                            syncState = syncState,
                            onSelectThemeMode = viewModel::setThemeMode,
                            onSelectPalette = viewModel::setThemePalette,
                            onToggleUseRemoteTheme = viewModel::setUseRemoteTheme,
                            onToggleKeepScreenOn = viewModel::setKeepScreenOn,
                            onToggleOpenInFullscreen = viewModel::setOpenInFullscreen,
                            onSelectLyricsAlignment = viewModel::setLyricsAlignment,
                            onAdjustFontSize = viewModel::adjustFontSize,
                            onManualSync = { viewModel.triggerManualSync(forceFull = false) },
                            onFullResync = viewModel::resyncFullCatalog,
                            onDismiss = { showPersonalizacion = false }
                        )
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                    enterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(210, easing = FastOutSlowInEasing),
                            initialOffset = { it / 6 }
                        ) + fadeIn(animationSpec = tween(180))
                    },
                    exitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            targetOffset = { it / 7 }
                        ) + fadeOut(animationSpec = tween(150))
                    },
                    popEnterTransition = {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            initialOffset = { it / 7 }
                        ) + fadeIn(animationSpec = tween(170))
                    },
                    popExitTransition = {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            targetOffset = { it / 6 }
                        ) + fadeOut(animationSpec = tween(150))
                    }
                ) {
                    composable(ROUTE_HOME) {
                        val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
                        val liveSearchQuery by viewModel.searchQueryFlow.collectAsStateWithLifecycle()
                        val customPlaylists by viewModel.customPlaylistsFlow.collectAsStateWithLifecycle()
                        MainScreen(
                            uiState = homeState,
                            searchQuery = liveSearchQuery,
                            playlistsCount = customPlaylists.size,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onOpenSection = { section ->
                                navController.navigate("section/${section.routeArg}")
                            },
                            onOpenPlaylists = {
                                navController.navigate(ROUTE_PLAYLISTS)
                            },
                            onOpenCanto = { docId, _ ->
                                viewModel.onCantoOpenedByDocId(docId, emptySet())
                                navController.navigate("reading/${Uri.encode(docId)}")
                            },
                            onOpenEstribillo = { docId ->
                                navController.navigate("estribillo/${Uri.encode(docId)}")
                            },
                            onOpenCorito = { docId ->
                                viewModel.onCoritoOpened(docId)
                                navController.navigate("corito/${Uri.encode(docId)}")
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onApplySuggestion = viewModel::applySuggestion,
                            onRetrySync = { viewModel.triggerManualSync(forceFull = false) },
                            onLoadLocalBackup = viewModel::seedLocalBackup,
                            onOpenPersonalizacion = { showPersonalizacion = true },
                            onOpenInfoInicial = {
                                navController.navigate(ROUTE_INFO_INICIAL)
                            },
                            onOpenPortada = {
                                navController.navigate(ROUTE_PORTADA)
                            },
                            onOpenStories = {
                                if (homeState.activeAnnouncements.isNotEmpty()) {
                                    viewModel.stopAudio()
                                    showStoriesViewer = true
                                }
                            }
                        )
                    }

                    composable(
                        route = "section/{sectionId}",
                        arguments = listOf(
                            navArgument("sectionId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val sectionArg = backStackEntry.arguments?.getString("sectionId")
                        val section = CatalogSection.fromRouteArg(sectionArg)
                        val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
                        val liveSearchQuery by viewModel.searchQueryFlow.collectAsStateWithLifecycle()

                        SectionCatalogScreen(
                            section = section,
                            uiState = homeState,
                            searchQuery = liveSearchQuery,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onSelectTag = viewModel::selectTag,
                            onOpenCanto = { docId, _ ->
                                viewModel.onCantoOpenedByDocId(docId, emptySet())
                                navController.navigate("reading/${Uri.encode(docId)}")
                            },
                            onOpenEstribillo = { docId ->
                                navController.navigate("estribillo/${Uri.encode(docId)}")
                            },
                            onOpenCorito = { docId ->
                                viewModel.onCoritoOpened(docId)
                                navController.navigate("corito/${Uri.encode(docId)}")
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onToggleCoritoFavorite = viewModel::toggleCoritoFavorite,
                            onClearHistory = viewModel::clearHistory,
                            onApplySuggestion = viewModel::applySuggestion,
                            onManualSync = { viewModel.triggerManualSync(forceFull = false) },
                            onOpenPersonalizacion = { showPersonalizacion = true },
                            onBack = {
                                if (section == CatalogSection.HYMNS && liveSearchQuery.isNotEmpty()) {
                                    viewModel.onSearchQueryChange("")
                                }
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(
                        route = "reading/{docId}",
                        arguments = listOf(
                            navArgument("docId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val encodedDocId = backStackEntry.arguments?.getString("docId").orEmpty()
                        val docId = Uri.decode(encodedDocId)
                        val allCantos by viewModel.allCantosFlow.collectAsStateWithLifecycle()
                        val audioCacheMap by viewModel.audioCacheMap.collectAsStateWithLifecycle()
                        val cloudflareAudioBaseUrl by viewModel.cloudflareAudioBaseUrlFlow.collectAsStateWithLifecycle()
                        val customPlaylists by viewModel.customPlaylistsFlow.collectAsStateWithLifecycle()

                        ReadingScreen(
                            cantos = allCantos,
                            initialDocId = docId,
                            preferences = readingPrefs,
                            highlightQuery = "",
                            highlightTerms = emptySet(),
                            audioPlaybackStateFlow = viewModel.audioPlaybackState,
                            audioCacheMap = audioCacheMap,
                            cloudflareAudioBaseUrl = cloudflareAudioBaseUrl,
                            playlists = customPlaylists,
                            onToggleSongInPlaylist = viewModel::toggleSongInPlaylist,
                            onCreatePlaylistWithSong = { name, songDocId, section ->
                                viewModel.createPlaylist(name, songDocId, section)
                            },
                            onCheckAudioAvailable = viewModel::checkAudioUrlAvailable,
                            onOpenAudioPlayer = { c, resolvedAudioUrl ->
                                viewModel.openAudioPlayerForSong(
                                    docId = c.docId,
                                    title = HymnSearchEngine.formatDisplayTitle(c.titulo),
                                    subtitle = "Canto ${c.displayNumber}",
                                    audioUrl = resolvedAudioUrl,
                                    durationSecHint = c.audioDurationSec,
                                    contentVersion = c.version,
                                    section = "hymns"
                                )
                            },
                            onCantoPageChanged = { c ->
                                viewModel.onCantoOpenedByDocId(c.docId, emptySet())
                            },
                            onReadingOverlayStateChanged = { fs, ctrl ->
                                isReadingFullscreen = fs
                                isReadingControlsVisible = ctrl
                            },
                            onBack = { navController.popBackStack() },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onAdjustFontSize = viewModel::adjustFontSize,
                            onSelectLyricsAlignment = viewModel::setLyricsAlignment,
                            onOpenPersonalizacion = { showPersonalizacion = true }
                        )
                    }

                    composable(
                        route = "estribillo/{docId}",
                        arguments = listOf(
                            navArgument("docId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val encodedDocId = backStackEntry.arguments?.getString("docId").orEmpty()
                        val docId = Uri.decode(encodedDocId)
                        val allEstribillos by viewModel.estribillosFlow.collectAsStateWithLifecycle()
                        val audioCacheMap by viewModel.audioCacheMap.collectAsStateWithLifecycle()
                        val cloudflareAudioBaseUrl by viewModel.cloudflareAudioBaseUrlFlow.collectAsStateWithLifecycle()
                        val customPlaylists by viewModel.customPlaylistsFlow.collectAsStateWithLifecycle()

                        EstribilloReadingScreen(
                            estribillos = allEstribillos,
                            initialDocId = docId,
                            preferences = readingPrefs,
                            audioPlaybackStateFlow = viewModel.audioPlaybackState,
                            audioCacheMap = audioCacheMap,
                            cloudflareAudioBaseUrl = cloudflareAudioBaseUrl,
                            playlists = customPlaylists,
                            onToggleSongInPlaylist = viewModel::toggleSongInPlaylist,
                            onCreatePlaylistWithSong = { name, songDocId, section ->
                                viewModel.createPlaylist(name, songDocId, section)
                            },
                            onCheckAudioAvailable = viewModel::checkAudioUrlAvailable,
                            onOpenAudioPlayer = { e, resolvedAudioUrl ->
                                val id = e.docId.ifBlank {
                                    HymnNumberFormatter.buildDocId("refrains", e.numero, e.numberSuffix)
                                }
                                viewModel.openAudioPlayerForSong(
                                    docId = id,
                                    title = HymnSearchEngine.formatDisplayTitle(e.titulo),
                                    subtitle = "Estribillo Oficial ${e.displayNumber}",
                                    audioUrl = resolvedAudioUrl,
                                    durationSecHint = e.audioDurationSec,
                                    contentVersion = e.version,
                                    section = "refrains"
                                )
                            },
                            onReadingOverlayStateChanged = { fs, ctrl ->
                                isReadingFullscreen = fs
                                isReadingControlsVisible = ctrl
                            },
                            onBack = { navController.popBackStack() },
                            onAdjustFontSize = viewModel::adjustFontSize,
                            onSelectLyricsAlignment = viewModel::setLyricsAlignment,
                            onOpenPersonalizacion = { showPersonalizacion = true }
                        )
                    }

                    composable(
                        route = "corito/{docId}",
                        arguments = listOf(
                            navArgument("docId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val encodedDocId = backStackEntry.arguments?.getString("docId").orEmpty()
                        val docId = Uri.decode(encodedDocId)
                        val allCoritos by viewModel.coritosFlow.collectAsStateWithLifecycle()
                        val audioCacheMap by viewModel.audioCacheMap.collectAsStateWithLifecycle()
                        val cloudflareAudioBaseUrl by viewModel.cloudflareAudioBaseUrlFlow.collectAsStateWithLifecycle()
                        val customPlaylists by viewModel.customPlaylistsFlow.collectAsStateWithLifecycle()

                        CoritoReadingScreen(
                            coritos = allCoritos,
                            initialDocId = docId,
                            preferences = readingPrefs,
                            audioPlaybackStateFlow = viewModel.audioPlaybackState,
                            audioCacheMap = audioCacheMap,
                            cloudflareAudioBaseUrl = cloudflareAudioBaseUrl,
                            playlists = customPlaylists,
                            onToggleSongInPlaylist = viewModel::toggleSongInPlaylist,
                            onCreatePlaylistWithSong = { name, songDocId, section ->
                                viewModel.createPlaylist(name, songDocId, section)
                            },
                            onCheckAudioAvailable = viewModel::checkAudioUrlAvailable,
                            onOpenAudioPlayer = { co, resolvedAudioUrl ->
                                viewModel.openAudioPlayerForSong(
                                    docId = co.docId,
                                    title = HymnSearchEngine.formatDisplayTitle(co.titulo),
                                    subtitle = if (co.displayNumber.isNotBlank()) {
                                        "Estribillo ${co.displayNumber}"
                                    } else {
                                        "Estribillo"
                                    },
                                    audioUrl = resolvedAudioUrl,
                                    durationSecHint = co.audioDurationSec,
                                    contentVersion = co.version,
                                    section = "choruses"
                                )
                            },
                            onCoritoPageChanged = { co ->
                                viewModel.onCoritoOpened(co.docId)
                            },
                            onReadingOverlayStateChanged = { fs, ctrl ->
                                isReadingFullscreen = fs
                                isReadingControlsVisible = ctrl
                            },
                            onToggleFavorite = viewModel::toggleCoritoFavorite,
                            onBack = { navController.popBackStack() },
                            onAdjustFontSize = viewModel::adjustFontSize,
                            onSelectLyricsAlignment = viewModel::setLyricsAlignment,
                            onOpenPersonalizacion = { showPersonalizacion = true }
                        )
                    }

                    composable(ROUTE_PLAYLISTS) {
                        val customPlaylists by viewModel.customPlaylistsFlow.collectAsStateWithLifecycle()
                        val allCantos by viewModel.allCantosFlow.collectAsStateWithLifecycle()
                        val allEstribillos by viewModel.estribillosFlow.collectAsStateWithLifecycle()
                        val allCoritos by viewModel.coritosFlow.collectAsStateWithLifecycle()

                        PlaylistsScreen(
                            playlists = customPlaylists,
                            allCantos = allCantos,
                            allEstribillos = allEstribillos,
                            allCoritos = allCoritos,
                            onCreatePlaylist = { name -> viewModel.createPlaylist(name) },
                            onRenamePlaylist = viewModel::renamePlaylist,
                            onDeletePlaylist = viewModel::deletePlaylist,
                            onToggleSongInPlaylist = viewModel::toggleSongInPlaylist,
                            onRemoveSongFromPlaylist = viewModel::removeSongFromPlaylist,
                            onOpenCanto = { docId ->
                                viewModel.onCantoOpenedByDocId(docId, emptySet())
                                navController.navigate("reading/${Uri.encode(docId)}")
                            },
                            onOpenEstribillo = { docId ->
                                navController.navigate("estribillo/${Uri.encode(docId)}")
                            },
                            onOpenCorito = { docId ->
                                viewModel.onCoritoOpened(docId)
                                navController.navigate("corito/${Uri.encode(docId)}")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_INFO_INICIAL) {
                        val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
                        InformacionInicialScreen(
                            info = homeState.informacionInicial,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(ROUTE_PORTADA) {
                        val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
                        val importMessage by viewModel.importMessage.collectAsStateWithLifecycle()
                        PortadaScreen(
                            portada = homeState.portada,
                            totalCantos = homeState.totalCantos,
                            totalEstribillosOficiales = homeState.estribillos.size,
                            importMessage = importMessage,
                            onBack = { navController.popBackStack() },
                            onOpenInfoInicial = {
                                navController.navigate(ROUTE_INFO_INICIAL)
                            },
                            onOpenAdmin = {
                                navController.navigate(ROUTE_ADMIN)
                            },
                            onClearImportMessage = viewModel::clearImportMessage
                        )
                    }

                    composable(ROUTE_ADMIN) {
                        val allCantos by viewModel.allCantosFlow.collectAsStateWithLifecycle()
                        val allEstribillos by viewModel.estribillosFlow.collectAsStateWithLifecycle()
                        val allCoritos by viewModel.coritosFlow.collectAsStateWithLifecycle()
                        val remoteThemes by viewModel.remoteThemesFlow.collectAsStateWithLifecycle()
                        val syncState by viewModel.syncStateFlow.collectAsStateWithLifecycle()
                        val cloudflareWorkerUrl by viewModel.cloudflareUploadWorkerUrlFlow.collectAsStateWithLifecycle()
                        AdminScreen(
                            cantos = allCantos,
                            estribillos = allEstribillos,
                            coritos = allCoritos,
                            remoteThemes = remoteThemes,
                            activeRemoteTheme = activeRemoteTheme,
                            syncState = syncState,
                            onFullResync = viewModel::resyncFullCatalog,
                            onCheckAdmin = viewModel::checkAdminAccess,
                            onSaveSong = viewModel::adminSaveSong,
                            onDeleteCorito = viewModel::adminDeleteCorito,
                            onSetActiveTheme = viewModel::adminSetActiveTheme,
                            cloudflareWorkerUrl = cloudflareWorkerUrl,
                            onSaveCloudflareWorkerUrl = viewModel::saveCloudflareUploadWorkerUrl,
                            onLoadAdminStories = viewModel::adminFetchAnnouncements,
                            onSaveStory = viewModel::adminSaveAnnouncement,
                            onToggleStoryActive = viewModel::adminToggleAnnouncementActive,
                            onDeleteStory = viewModel::adminDeleteAnnouncement,
                            onUploadStoryMedia = viewModel::adminUploadStoryMedia,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }

                    // Capa de reproductor global aislada (mini barra tipo Spotify + reproductor pantalla completa)
                    GlobalAudioOverlayHost(
                        viewModel = viewModel,
                        navController = navController,
                        showStoriesViewer = showStoriesViewer,
                        isReadingFullscreen = isReadingFullscreen,
                        isReadingControlsVisible = isReadingControlsVisible
                    )

                    // Visor de historias aislado en su propio alcance y animado suavemente
                    AnimatedVisibility(
                        visible = showStoriesViewer,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.96f, animationSpec = tween(200)),
                        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.96f, animationSpec = tween(150))
                    ) {
                        val rawAnnouncements by viewModel.activeAnnouncementsFlow.collectAsStateWithLifecycle()
                        val seenIds by viewModel.seenAnnouncementIdsFlow.collectAsStateWithLifecycle()
                        val validAnnouncements = remember(rawAnnouncements) {
                            val now = System.currentTimeMillis()
                            rawAnnouncements.filter { it.isCurrentlyValid(now) }
                        }
                        if (validAnnouncements.isNotEmpty()) {
                            AnnouncementStoriesViewer(
                                stories = validAnnouncements,
                                seenIds = seenIds,
                                onMarkSeen = viewModel::markAnnouncementSeen,
                                onDismiss = { showStoriesViewer = false }
                            )
                        } else {
                            LaunchedEffect(Unit) { showStoriesViewer = false }
                        }
                    }
                    }
                }
            }
        }
    }

    companion object {
        const val ROUTE_HOME = "home"
        const val ROUTE_PORTADA = "portada"
        const val ROUTE_INFO_INICIAL = "info_inicial"
        const val ROUTE_ADMIN = "admin"
        const val ROUTE_PLAYLISTS = "playlists"
    }
}

@Composable
private fun BoxScope.GlobalAudioOverlayHost(
    viewModel: HimnarioViewModel,
    navController: NavHostController,
    showStoriesViewer: Boolean,
    isReadingFullscreen: Boolean,
    isReadingControlsVisible: Boolean
) {
    val audioState by viewModel.audioPlaybackState.collectAsStateWithLifecycle()
    val isExpanded by viewModel.isAudioPlayerExpanded.collectAsStateWithLifecycle()

    val showMiniBar = !showStoriesViewer &&
        !isExpanded &&
        !isReadingFullscreen &&
        audioState.hasActiveSession &&
        audioState.activeDocId != null

    val miniBarBottomLift by animateDpAsState(
        targetValue = if (isReadingControlsVisible) 70.dp else 0.dp,
        label = "global_mini_audio_lift"
    )

    AnimatedVisibility(
        visible = showMiniBar,
        enter = slideInVertically { it } + fadeIn(tween(190)),
        exit = slideOutVertically { it } + fadeOut(tween(150)),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = miniBarBottomLift)
    ) {
        GlobalMiniAudioBar(
            playbackState = audioState,
            positionMsFlow = viewModel.audioPositionMs,
            onTogglePlayPause = viewModel::toggleCurrentAudioPlayPause,
            onStop = viewModel::stopAudio,
            onExpandPlayer = { viewModel.setAudioPlayerExpanded(true) }
        )
    }

    AnimatedVisibility(
        visible = isExpanded && !showStoriesViewer && audioState.activeDocId != null,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = tween(250, easing = FastOutSlowInEasing)
        ) + fadeIn(tween(180)),
        exit = slideOutVertically(
            targetOffsetY = { it },
            animationSpec = tween(210, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(150)),
        modifier = Modifier.fillMaxSize()
    ) {
        val activeDocId = audioState.activeDocId ?: return@AnimatedVisibility
        val activeSection = audioState.activeSection.ifBlank { "hymns" }
        val audioCacheMap by viewModel.audioCacheMap.collectAsStateWithLifecycle()
        val allCantos by viewModel.allCantosFlow.collectAsStateWithLifecycle()
        val allEstribillos by viewModel.estribillosFlow.collectAsStateWithLifecycle()
        val allCoritos by viewModel.coritosFlow.collectAsStateWithLifecycle()
        val customPlaylists by viewModel.customPlaylistsFlow.collectAsStateWithLifecycle()

        var showPlaylistSheet by remember(activeDocId) { mutableStateOf(false) }
        var showShareSheet by remember(activeDocId) { mutableStateOf(false) }

        val activeCanto = remember(activeDocId, activeSection, allCantos) {
            if (activeSection == "hymns") allCantos.firstOrNull { it.docId == activeDocId } else null
        }
        val activeEstribillo = remember(activeDocId, activeSection, allEstribillos) {
            if (activeSection == "refrains") {
                allEstribillos.firstOrNull { est ->
                    est.docId == activeDocId ||
                        HymnNumberFormatter.buildDocId("refrains", est.numero, est.numberSuffix) == activeDocId
                }
            } else null
        }
        val activeCorito = remember(activeDocId, activeSection, allCoritos) {
            if (activeSection == "choruses") allCoritos.firstOrNull { it.docId == activeDocId } else null
        }

        val cachedAudio = audioCacheMap[activeDocId]
        val isOfflineCached = cachedAudio != null &&
            cachedAudio.sizeBytes > 0L &&
            cachedAudio.localFilePath.isNotBlank()

        val canFavorite = activeCanto != null || activeCorito != null
        val isFavorite = activeCanto?.favoritos ?: activeCorito?.favoritos ?: false

        FullAudioPlayerSheet(
            playbackState = audioState,
            positionMsFlow = viewModel.audioPositionMs,
            cachedAudio = cachedAudio,
            isFavorite = isFavorite,
            canFavorite = canFavorite,
            onTogglePlayPause = viewModel::toggleCurrentAudioPlayPause,
            onSeek = viewModel::seekAudio,
            onPrevious = viewModel::skipToPreviousAudio,
            onNext = viewModel::skipToNextAudio,
            onToggleShuffle = viewModel::toggleAudioShuffle,
            onCycleRepeat = viewModel::cycleAudioRepeatMode,
            onToggleFavorite = {
                when {
                    activeCanto != null -> viewModel.toggleFavorite(activeCanto)
                    activeCorito != null -> viewModel.toggleCoritoFavorite(activeCorito)
                }
            },
            onAddToPlaylist = { showPlaylistSheet = true },
            onDownloadOrDeleteOffline = {
                if (isOfflineCached) {
                    viewModel.deleteOfflineAudio(activeDocId)
                } else if (audioState.activeAudioUrl.isNotBlank()) {
                    viewModel.downloadAudioForOffline(
                        docId = activeDocId,
                        audioUrl = audioState.activeAudioUrl,
                        contentVersion = audioState.contentVersion
                    )
                }
            },
            onShare = { showShareSheet = true },
            onOpenLyrics = {
                viewModel.setAudioPlayerExpanded(false)
                val encoded = Uri.encode(activeDocId)
                val route = when (activeSection) {
                    "refrains" -> "estribillo/$encoded"
                    "choruses" -> "corito/$encoded"
                    else -> "reading/$encoded"
                }
                navController.navigate(route) {
                    launchSingleTop = true
                }
            },
            onMinimize = { viewModel.setAudioPlayerExpanded(false) },
            onCloseAndStop = viewModel::stopAudio
        )

        if (showPlaylistSheet) {
            AddToPlaylistSheet(
                songTitle = if (audioState.subtitle.isNotBlank()) {
                    "${audioState.subtitle} · ${audioState.title}"
                } else {
                    audioState.title
                },
                songDocId = activeDocId,
                songSection = activeSection,
                playlists = customPlaylists,
                onToggleSongInPlaylist = { plId, isIn ->
                    viewModel.toggleSongInPlaylist(plId, activeDocId, activeSection, isIn)
                },
                onCreatePlaylistWithSong = { name ->
                    viewModel.createPlaylist(name, activeDocId, activeSection)
                },
                onDismiss = { showPlaylistSheet = false }
            )
        }

        if (showShareSheet) {
            when {
                activeCanto != null -> ShareComposerSheet(
                    canto = activeCanto,
                    preferWhatsApp = false,
                    onDismiss = { showShareSheet = false }
                )
                activeEstribillo != null -> ShareComposerSheet(
                    estribillo = activeEstribillo,
                    preferWhatsApp = false,
                    onDismiss = { showShareSheet = false }
                )
                activeCorito != null -> ShareComposerSheet(
                    corito = activeCorito,
                    preferWhatsApp = false,
                    onDismiss = { showShareSheet = false }
                )
            }
        }
    }
}
