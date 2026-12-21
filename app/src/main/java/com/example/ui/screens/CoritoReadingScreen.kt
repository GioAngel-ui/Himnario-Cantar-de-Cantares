package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.data.model.AudioCacheItem
import com.example.data.model.Corito
import com.example.data.model.HymnNumberFormatter
import com.example.data.model.HymnPlaylist
import com.example.data.preferences.LyricsTextAlignment
import com.example.data.preferences.ReadingPreferences
import com.example.search.HymnSearchEngine
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.FloatingAudioPlayButton
import com.example.ui.components.ReadingBottomControlsBar
import com.example.ui.components.ReadingDisplayEffects
import com.example.ui.components.ShareComposerSheet
import com.example.ui.components.toComposeTextAlign
import com.example.ui.components.toHorizontalAlignment
import com.example.ui.components.toHorizontalArrangement
import com.example.ui.theme.FavoriteStarGold
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

private val IdleCoritoAudioStateFlow: StateFlow<AudioPlaybackState> = MutableStateFlow(AudioPlaybackState())

@Composable
fun CoritoReadingScreen(
    coritos: List<Corito>,
    initialDocId: String,
    preferences: ReadingPreferences,
    audioPlaybackStateFlow: StateFlow<AudioPlaybackState> = IdleCoritoAudioStateFlow,
    audioCacheMap: Map<String, AudioCacheItem> = emptyMap(),
    cloudflareAudioBaseUrl: String = "",
    playlists: List<HymnPlaylist> = emptyList(),
    onToggleSongInPlaylist: (playlistId: Long, songDocId: String, section: String, isCurrentlyInPlaylist: Boolean) -> Unit = { _, _, _, _ -> },
    onCreatePlaylistWithSong: (name: String, songDocId: String, section: String) -> Unit = { _, _, _ -> },
    onCheckAudioAvailable: suspend (String) -> Boolean = { false },
    onOpenAudioPlayer: (Corito, String) -> Unit = { _, _ -> },
    onCoritoPageChanged: (Corito) -> Unit = {},
    onReadingOverlayStateChanged: (isFullscreen: Boolean, controlsVisible: Boolean) -> Unit = { _, _ -> },
    onToggleFavorite: (Corito) -> Unit = {},
    onBack: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onSelectLyricsAlignment: (LyricsTextAlignment) -> Unit = {},
    onOpenPersonalizacion: () -> Unit
) {
    var isFullscreen by remember(preferences.openInFullscreen) {
        mutableStateOf(preferences.openInFullscreen)
    }
    var controlsVisible by remember(isFullscreen) { mutableStateOf(!isFullscreen) }
    var fullscreenExitButtonVisible by remember { mutableStateOf(true) }
    var shareSheetVisible by remember { mutableStateOf(false) }
    var sharePreferWhatsApp by remember { mutableStateOf(false) }
    var playlistSheetVisible by remember { mutableStateOf(false) }

    ReadingDisplayEffects(
        isFullscreen = isFullscreen,
        keepScreenOn = preferences.keepScreenOn
    )

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
            controlsVisible = true
        } else {
            onBack()
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .displayCutoutPadding()
    ) {
        if (coritos.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@BoxWithConstraints
        }

        val initialIndex = remember(initialDocId, coritos.isNotEmpty()) {
            coritos.indexOfFirst { it.docId == initialDocId }.coerceAtLeast(0)
        }
        val pagerState = rememberPagerState(
            initialPage = initialIndex,
            pageCount = { coritos.size }
        )
        val currentCorito by remember(coritos) {
            derivedStateOf { coritos[pagerState.currentPage.coerceIn(0, coritos.lastIndex)] }
        }
        var lastRecordedDocId by remember(initialDocId) { mutableStateOf(initialDocId) }

        LaunchedEffect(pagerState.settledPage) {
            val settled = coritos.getOrNull(pagerState.settledPage) ?: return@LaunchedEffect
            if (settled.docId != lastRecordedDocId) {
                lastRecordedDocId = settled.docId
                onCoritoPageChanged(settled)
            }
        }

        DisposableEffect(isFullscreen, controlsVisible) {
            onReadingOverlayStateChanged(isFullscreen, controlsVisible)
            onDispose {
                onReadingOverlayStateChanged(false, false)
            }
        }

        val currentCachedAudio = audioCacheMap[currentCorito.docId]
        val currentExplicitAudioUrl = currentCorito.audioUrl.trim()
        val currentAutoR2Url = remember(
            currentCorito.docId,
            currentCorito.numeroBase,
            currentCorito.numberSuffix,
            currentExplicitAudioUrl,
            cloudflareAudioBaseUrl
        ) {
            if (currentExplicitAudioUrl.isBlank()) {
                HymnNumberFormatter.buildAutoR2AudioUrl(
                    section = "choruses",
                    number = currentCorito.numeroBase,
                    numberSuffix = currentCorito.numberSuffix,
                    audioBaseUrl = cloudflareAudioBaseUrl
                )
            } else {
                ""
            }
        }
        var currentAutoAudioAvailable by remember(currentAutoR2Url) { mutableStateOf(false) }
        LaunchedEffect(currentAutoR2Url) {
            if (currentAutoR2Url.isNotBlank()) {
                currentAutoAudioAvailable = onCheckAudioAvailable(currentAutoR2Url)
            }
        }
        val currentEffectiveAudioUrl = when {
            currentExplicitAudioUrl.isNotBlank() -> currentExplicitAudioUrl
            currentCachedAudio != null && currentCachedAudio.audioUrl.isNotBlank() -> currentCachedAudio.audioUrl
            currentAutoAudioAvailable -> currentAutoR2Url
            else -> ""
        }
        val currentHasAudio = currentEffectiveAudioUrl.isNotBlank() || currentCachedAudio != null

        if (shareSheetVisible) {
            ShareComposerSheet(
                corito = currentCorito,
                preferWhatsApp = sharePreferWhatsApp,
                onDismiss = { shareSheetVisible = false }
            )
        }

        val currentDisplayTitle = remember(currentCorito.titulo) {
            HymnSearchEngine.formatDisplayTitle(currentCorito.titulo)
        }

        if (playlistSheetVisible) {
            val label = if (currentCorito.displayNumber.isNotBlank()) {
                "Estribillo ${currentCorito.displayNumber} · $currentDisplayTitle"
            } else {
                currentDisplayTitle
            }
            AddToPlaylistSheet(
                songTitle = label,
                songDocId = currentCorito.docId,
                songSection = "choruses",
                playlists = playlists,
                onToggleSongInPlaylist = { plId, isIn ->
                    onToggleSongInPlaylist(plId, currentCorito.docId, "choruses", isIn)
                },
                onCreatePlaylistWithSong = { name ->
                    onCreatePlaylistWithSong(name, currentCorito.docId, "choruses")
                },
                onDismiss = { playlistSheetVisible = false }
            )
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            key = { page -> coritos[page].docId },
            modifier = Modifier
                .fillMaxSize()
                .testTag("corito_horizontal_pager")
        ) { page ->
            val corito = coritos[page]
            val displayTitle = remember(corito.titulo) {
                HymnSearchEngine.formatDisplayTitle(corito.titulo)
            }
            val plainParagraphs = remember(corito.lyricsPlain) {
                corito.lyricsPlain.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (isFullscreen) {
                                fullscreenExitButtonVisible = !fullscreenExitButtonVisible
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                    contentPadding = PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = if (isFullscreen) 24.dp else statusBarTop + 76.dp,
                        bottom = if (isFullscreen) 28.dp else navBarBottom + 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item(key = "corito_header_${corito.docId}", contentType = "corito_header") {
                        val lyricsAlign = preferences.lyricsAlignment
                        val colAlignment = lyricsAlign.toHorizontalAlignment()
                        val textAlign = lyricsAlign.toComposeTextAlign()
                        val rowArrangement = lyricsAlign.toHorizontalArrangement()

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = colAlignment
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = rowArrangement
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = if (corito.displayNumber.isNotBlank()) "Estribillo ${corito.displayNumber}" else "Estribillo",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    )
                                }
                                if (corito.category.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = corito.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = (preferences.fontSizeSp + 6f).coerceAtMost(40f).sp,
                                    lineHeight = ((preferences.fontSizeSp + 6f).coerceAtMost(40f) * 1.22f).sp
                                ),
                                textAlign = textAlign,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    if (corito.letra_completa.isNotEmpty()) {
                        itemsIndexed(
                            items = corito.letra_completa,
                            key = { idx, est -> "${corito.docId}_${idx}_${est.numero_estrofa}" },
                            contentType = { _, est -> if (est.es_coro) "coro" else "stanza" }
                        ) { _, estrofa ->
                            val colAlignment = preferences.lyricsAlignment.toHorizontalAlignment()
                            val textAlign = preferences.lyricsAlignment.toComposeTextAlign()

                            if (estrofa.es_coro) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 16.dp),
                                        horizontalAlignment = colAlignment
                                    ) {
                                        Text(
                                            text = estrofa.numero_estrofa.ifBlank { stringResource(R.string.coro_label) },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary,
                                            letterSpacing = 1.5.sp,
                                            textAlign = textAlign,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = estrofa.texto,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = LoraFontFamily,
                                                fontSize = preferences.fontSizeSp.sp,
                                                lineHeight = (preferences.fontSizeSp * 1.48f).sp,
                                                fontStyle = FontStyle.Italic
                                            ),
                                            textAlign = textAlign,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = colAlignment
                                ) {
                                    val verseLabel = if (estrofa.numero_estrofa.all { it.isDigit() } && estrofa.numero_estrofa.isNotEmpty()) {
                                        "Estrofa ${estrofa.numero_estrofa}"
                                    } else {
                                        estrofa.numero_estrofa
                                    }
                                    if (verseLabel.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = verseLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = estrofa.texto,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = LoraFontFamily,
                                            fontSize = preferences.fontSizeSp.sp,
                                            lineHeight = (preferences.fontSizeSp * 1.48f).sp
                                        ),
                                        textAlign = textAlign,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = plainParagraphs,
                            key = { idx, _ -> "${corito.docId}_plain_$idx" },
                            contentType = { _, _ -> "corito_plain" }
                        ) { _, block ->
                            Text(
                                text = block,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = LoraFontFamily,
                                    fontSize = preferences.fontSizeSp.sp,
                                    lineHeight = (preferences.fontSizeSp * 1.5f).sp
                                ),
                                textAlign = preferences.lyricsAlignment.toComposeTextAlign(),
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isFullscreen && fullscreenExitButtonVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 14.dp)
        ) {
            Surface(
                onClick = {
                    isFullscreen = false
                    controlsVisible = true
                },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("corito_exit_fullscreen_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FullscreenExit,
                        contentDescription = stringResource(R.string.fullscreen_exit),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Salir",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Top Bar
        AnimatedVisibility(
            visible = !isFullscreen && controlsVisible,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("corito_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = if (currentCorito.displayNumber.isNotBlank()) {
                            "#${currentCorito.displayNumber} · $currentDisplayTitle"
                        } else {
                            currentDisplayTitle
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { playlistSheetVisible = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("corito_playlist_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                            contentDescription = stringResource(R.string.playlist_add_to)
                        )
                    }

                    IconButton(
                        onClick = { onToggleFavorite(currentCorito) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("corito_reading_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (currentCorito.favoritos) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (currentCorito.favoritos) {
                                stringResource(R.string.favorite_remove)
                            } else {
                                stringResource(R.string.favorite_add)
                            },
                            tint = if (currentCorito.favoritos) FavoriteStarGold else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = onOpenPersonalizacion,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("corito_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = stringResource(R.string.personalize_appearance)
                        )
                    }

                    IconButton(
                        onClick = {
                            sharePreferWhatsApp = false
                            shareSheetVisible = true
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("corito_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.share_corito)
                        )
                    }
                }
            }
        }

        // Bottom Controls Bar
        AnimatedVisibility(
            visible = !isFullscreen && controlsVisible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ReadingBottomControlsBar(
                fontSizeSp = preferences.fontSizeSp,
                lyricsAlignment = preferences.lyricsAlignment,
                onAdjustFontSize = onAdjustFontSize,
                onSelectLyricsAlignment = onSelectLyricsAlignment,
                onEnterFullscreen = {
                    isFullscreen = true
                    fullscreenExitButtonVisible = true
                    controlsVisible = false
                },
                onShare = {
                    sharePreferWhatsApp = true
                    shareSheetVisible = true
                },
                alignmentButtonTestTag = "corito_alignment_button",
                fullscreenTestTag = "corito_fullscreen_button",
                shareTestTag = "corito_whatsapp_button"
            )
        }

        val audioState by audioPlaybackStateFlow.collectAsStateWithLifecycle()
        val isThisSongActive = audioState.activeDocId == currentCorito.docId && audioState.hasActiveSession
        val isMiniBarShowingOtherSong = audioState.hasActiveSession &&
            audioState.activeDocId != null &&
            audioState.activeDocId != currentCorito.docId
        val showFloatingAudioFab = !isFullscreen &&
            controlsVisible &&
            currentHasAudio &&
            !isThisSongActive
        val fabBottomPadding by animateDpAsState(
            targetValue = navBarBottom + if (isMiniBarShowingOtherSong) 154.dp else 82.dp,
            label = "corito_audio_fab_bottom"
        )

        AnimatedVisibility(
            visible = showFloatingAudioFab,
            enter = scaleIn(initialScale = 0.85f) + fadeIn(),
            exit = scaleOut(targetScale = 0.85f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = fabBottomPadding)
        ) {
            FloatingAudioPlayButton(
                isThisSongActive = isThisSongActive,
                isPlaying = audioState.isPlaying,
                isBuffering = audioState.isBuffering,
                onClick = { onOpenAudioPlayer(currentCorito, currentEffectiveAudioUrl) }
            )
        }
    }
}
