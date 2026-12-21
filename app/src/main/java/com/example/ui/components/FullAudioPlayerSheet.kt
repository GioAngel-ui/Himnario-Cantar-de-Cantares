package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AudioPlaybackState
import com.example.audio.AudioRepeatMode
import com.example.data.model.AudioCacheItem
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

private val PlayerTopGlow = Color(0xFF2B0A0D)
private val PlayerMidShade = Color(0xFF140709)
private val PlayerObsidian = Color(0xFF080708)
private val PlayerCardTop = Color(0xFF424244)
private val PlayerCardBottom = Color(0xFF141416)
private val PlayerActiveAccent = Color(0xFFE7C77A)

/**
 * Reproductor inmersivo de pantalla completa estilo Spotify con el escudo oficial EBP.
 * Optimizado para rendimiento: el fondo y los controles no se recomponen con los ticks de progreso;
 * solo [AudioPlayerScrubber] observa [positionMsFlow].
 */
@Composable
fun FullAudioPlayerSheet(
    playbackState: AudioPlaybackState,
    positionMsFlow: StateFlow<Int>,
    cachedAudio: AudioCacheItem?,
    isFavorite: Boolean,
    canFavorite: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeek: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownloadOrDeleteOffline: () -> Unit,
    onShare: () -> Unit,
    onOpenLyrics: () -> Unit,
    onMinimize: () -> Unit,
    onCloseAndStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Al presionar "Atrás", minimiza el reproductor manteniendo el audio activo en el mini-reproductor
    BackHandler(onBack = onMinimize)

    val backgroundBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to PlayerTopGlow,
                0.36f to PlayerMidShade,
                0.78f to PlayerObsidian,
                1.0f to Color(0xFF050506)
            )
        )
    }
    val artworkBrush = remember {
        Brush.verticalGradient(
            colors = listOf(PlayerCardTop, Color(0xFF242426), PlayerCardBottom)
        )
    }

    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val draggableState = rememberDraggableState { delta ->
        dragOffsetY = (dragOffsetY + delta).coerceIn(0f, 420f)
    }

    val isDownloading = playbackState.activeDocId != null &&
        playbackState.downloadingDocId == playbackState.activeDocId
    val isOfflineCached = cachedAudio != null &&
        cachedAudio.sizeBytes > 0L &&
        cachedAudio.localFilePath.isNotBlank()

    val headerStatusText = when {
        playbackState.isBuffering -> stringResource(R.string.audio_loading_header)
        playbackState.isPlaying -> stringResource(R.string.audio_playing_header)
        else -> stringResource(R.string.audio_paused_header)
    }

    val channelHandle = stringResource(R.string.audio_channel_handle)
    val subtitleLine = remember(playbackState.subtitle, channelHandle) {
        if (playbackState.subtitle.isNotBlank()) {
            "${playbackState.subtitle} · $channelHandle"
        } else {
            channelHandle
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, dragOffsetY.roundToInt()) }
            .background(backgroundBrush)
            .draggable(
                state = draggableState,
                orientation = Orientation.Vertical,
                onDragStopped = { velocity ->
                    if (dragOffsetY > 150f || velocity > 900f) {
                        dragOffsetY = 0f
                        onMinimize()
                    } else {
                        dragOffsetY = 0f
                    }
                }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("full_audio_player_sheet"),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
        ) {
            val isCompactHeight = maxHeight < 680.dp
            val artworkMaxSize = if (isCompactHeight) 240.dp else 332.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Pastilla de arrastre superior
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f))
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Barra superior: X (cerrar/detener), REPRODUCIENDO / Himnario El Buen Pastor, v (minimizar)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onCloseAndStop,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("full_player_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.audio_close_player),
                            tint = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    ) {
                        Text(
                            text = headerStatusText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 1.8.sp,
                                fontSize = 11.sp
                            ),
                            color = Color.White.copy(alpha = 0.62f),
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.audio_header_brand),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            ),
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("full_player_minimize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.audio_minimize_player),
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 22.dp))

                // Carátula central con el escudo oficial de la iglesia
                Surface(
                    modifier = Modifier
                        .widthIn(max = artworkMaxSize)
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(artworkBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.logo_ebp),
                            contentDescription = stringResource(R.string.audio_header_brand),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(22.dp)
                        )

                        if (isOfflineCached) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.56f),
                                border = BorderStroke(1.dp, PlayerActiveAccent.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = "Guardado sin internet",
                                        tint = PlayerActiveAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 20.dp else 30.dp))

                // Título del canto y subtítulo del canal (alineados a la izquierda como el mockup)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playbackState.title.ifBlank { stringResource(R.string.audio_header_brand) },
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = LoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (isCompactHeight) 21.sp else 24.sp,
                                lineHeight = if (isCompactHeight) 27.sp else 30.sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitleLine,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = Color.White.copy(alpha = 0.62f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Acción rápida de descarga offline junto al título
                    if (isDownloading) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { playbackState.downloadProgress.coerceIn(0.05f, 1f) },
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = PlayerActiveAccent
                            )
                        }
                    } else if (playbackState.activeAudioUrl.isNotBlank() || isOfflineCached) {
                        IconButton(
                            onClick = onDownloadOrDeleteOffline,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("full_player_download_button")
                        ) {
                            Icon(
                                imageVector = if (isOfflineCached) Icons.Filled.CloudDone else Icons.Filled.Download,
                                contentDescription = if (isOfflineCached) {
                                    stringResource(R.string.audio_delete_cache)
                                } else {
                                    stringResource(R.string.audio_download)
                                },
                                tint = if (isOfflineCached) PlayerActiveAccent else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Barra de progreso interactiva (scope aislado para cero recomposiciones externas)
                AudioPlayerScrubber(
                    positionMsFlow = positionMsFlow,
                    durationMs = playbackState.durationMs,
                    onSeek = onSeek
                )

                val errorMsg = playbackState.errorMessage
                if (!errorMsg.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF4A181D),
                        border = BorderStroke(1.dp, Color(0xFFE57373).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFD6D6),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 22.dp))

                // Fila principal de controles: Shuffle · Anterior · Play/Pause (círculo blanco) · Siguiente · Repetir
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shuffle
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = onToggleShuffle,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("full_player_shuffle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shuffle,
                                contentDescription = stringResource(R.string.audio_shuffle),
                                tint = if (playbackState.shuffleEnabled) PlayerActiveAccent else Color.White.copy(alpha = 0.54f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (playbackState.shuffleEnabled) PlayerActiveAccent else Color.Transparent)
                        )
                    }

                    // Anterior
                    IconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("full_player_previous_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = stringResource(R.string.audio_previous),
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    // Botón central Play / Pause circular blanco
                    Surface(
                        onClick = onTogglePlayPause,
                        shape = CircleShape,
                        color = Color.White,
                        contentColor = PlayerObsidian,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("full_player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (playbackState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(30.dp),
                                    strokeWidth = 3.dp,
                                    color = PlayerObsidian
                                )
                            } else {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playbackState.isPlaying) {
                                        stringResource(R.string.audio_pause)
                                    } else {
                                        stringResource(R.string.audio_play)
                                    },
                                    tint = PlayerObsidian,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    // Siguiente
                    IconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("full_player_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = stringResource(R.string.audio_next),
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    // Repetir (OFF -> ONE -> ALL)
                    val repeatActive = playbackState.repeatMode != AudioRepeatMode.OFF
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("full_player_repeat_button")
                        ) {
                            Icon(
                                imageVector = if (playbackState.repeatMode == AudioRepeatMode.ONE) {
                                    Icons.Filled.RepeatOne
                                } else {
                                    Icons.Filled.Repeat
                                },
                                contentDescription = stringResource(R.string.audio_repeat),
                                tint = if (repeatActive) PlayerActiveAccent else Color.White.copy(alpha = 0.54f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(if (repeatActive) PlayerActiveAccent else Color.Transparent)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = true))
                Spacer(modifier = Modifier.height(if (isCompactHeight) 16.dp else 28.dp))

                // Fila inferior de utilidades (4 íconos limpios igual que el mockup)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onAddToPlaylist,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("full_player_playlist_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                            contentDescription = stringResource(R.string.playlist_add_to),
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(25.dp)
                        )
                    }

                    IconButton(
                        onClick = if (canFavorite) onToggleFavorite else onDownloadOrDeleteOffline,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("full_player_bookmark_button")
                    ) {
                        if (canFavorite) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isFavorite) {
                                    stringResource(R.string.favorite_remove)
                                } else {
                                    stringResource(R.string.favorite_add)
                                },
                                tint = if (isFavorite) PlayerActiveAccent else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isOfflineCached) Icons.Filled.CloudDone else Icons.Filled.Download,
                                contentDescription = stringResource(R.string.audio_download),
                                tint = if (isOfflineCached) PlayerActiveAccent else Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onShare,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("full_player_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.share_hymn),
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(23.dp)
                        )
                    }

                    IconButton(
                        onClick = onOpenLyrics,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("full_player_lyrics_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.QueueMusic,
                            contentDescription = stringResource(R.string.audio_view_lyrics),
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(25.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioPlayerScrubber(
    positionMsFlow: StateFlow<Int>,
    durationMs: Int,
    onSeek: (Int) -> Unit
) {
    val livePositionMs by positionMsFlow.collectAsStateWithLifecycle()
    var isDragging by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1)
    val displayPosMs = if (isDragging) dragPositionMs.roundToInt() else livePositionMs.coerceIn(0, safeDuration)
    val sliderValue = if (durationMs > 0) displayPosMs.toFloat().coerceIn(0f, safeDuration.toFloat()) else 0f

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = sliderValue,
            onValueChange = { newVal ->
                isDragging = true
                dragPositionMs = newVal
            },
            onValueChangeFinished = {
                val target = dragPositionMs.roundToInt()
                isDragging = false
                if (durationMs > 0) {
                    onSeek(target)
                }
            },
            enabled = durationMs > 0,
            valueRange = 0f..safeDuration.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
                disabledThumbColor = Color.White.copy(alpha = 0.4f),
                disabledActiveTrackColor = Color.White.copy(alpha = 0.4f),
                disabledInactiveTrackColor = Color.White.copy(alpha = 0.16f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .testTag("full_player_slider")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatAudioMillis(displayPosMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.62f)
            )
            Text(
                text = formatAudioMillis(durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                color = Color.White.copy(alpha = 0.62f)
            )
        }
    }
}
