package com.example.ui.components

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.SubcomposeAsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.AnnouncementStory
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun AnnouncementStoriesViewer(
    stories: List<AnnouncementStory>,
    seenIds: Set<String>,
    onMarkSeen: (String) -> Unit,
    onDismiss: () -> Unit
) {
    if (stories.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val initialIndex = remember(stories) {
        val firstUnseen = stories.indexOfFirst { it.id !in seenIds }
        if (firstUnseen >= 0) firstUnseen else 0
    }

    var currentIndex by remember(stories) {
        mutableIntStateOf(initialIndex.coerceIn(0, stories.lastIndex))
    }
    var isHolding by remember { mutableStateOf(false) }
    var isLifecyclePaused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isVideoPlaying by remember { mutableStateOf(false) }
    var isVideoLoading by remember { mutableStateOf(false) }
    var videoError by remember { mutableStateOf<String?>(null) }

    // Progreso desacoplado de la composición: se lee exclusivamente en fase de dibujo (Canvas)
    val slideProgress = remember { Animatable(0f) }
    val videoProgressState = remember { mutableFloatStateOf(0f) }

    val safeIndex = currentIndex.coerceIn(0, stories.lastIndex)
    val story = stories[safeIndex]
    val effectivePaused = isHolding || isLifecyclePaused
    val isVideoStory = story.mediaType.equals("video", ignoreCase = true)
    val useVideoProgress = isVideoStory && isVideoPlaying && videoError == null

    // Pausar automáticamente al enviar la app a segundo plano o bloquear pantalla
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> isLifecyclePaused = true
                Lifecycle.Event.ON_RESUME -> isLifecyclePaused = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun resetProgressImmediate() {
        videoProgressState.floatValue = 0f
        coroutineScope.launch { slideProgress.snapTo(0f) }
    }

    fun goNext() {
        if (safeIndex < stories.lastIndex) {
            currentIndex = safeIndex + 1
            resetProgressImmediate()
        } else {
            onDismiss()
        }
    }

    fun goPrevious() {
        if (safeIndex > 0) {
            currentIndex = safeIndex - 1
            resetProgressImmediate()
        } else {
            resetProgressImmediate()
        }
    }

    BackHandler(onBack = onDismiss)

    // Marcar aviso como visto y precargar la siguiente imagen en caché de Coil para transición instantánea
    LaunchedEffect(story.id, safeIndex, stories.size) {
        onMarkSeen(story.id)
        slideProgress.snapTo(0f)
        videoProgressState.floatValue = 0f
        isVideoPlaying = false
        videoError = null
        isVideoLoading = isVideoStory

        val nextStory = stories.getOrNull(safeIndex + 1)
        if (nextStory != null &&
            nextStory.mediaType.equals("image", ignoreCase = true) &&
            nextStory.mediaUrl.isNotBlank()
        ) {
            val request = ImageRequest.Builder(context)
                .data(nextStory.mediaUrl)
                .build()
            context.imageLoader.enqueue(request)
        }
    }

    // Avance automático fluido a 60/120fps con Animatable (0 recomposiciones por fotograma).
    // Se pausa al mantener presionado, al ir a segundo plano o mientras el video dicta el progreso.
    LaunchedEffect(
        story.id,
        story.slideDurationSec,
        effectivePaused,
        useVideoProgress,
        isVideoLoading,
        videoError
    ) {
        if (useVideoProgress) return@LaunchedEffect
        if (effectivePaused) {
            slideProgress.stop()
            return@LaunchedEffect
        }
        if (isVideoStory && isVideoLoading && videoError == null) {
            slideProgress.stop()
            return@LaunchedEffect
        }
        val durationMs = (story.slideDurationSec.coerceIn(3, 60) * 1000L)
        val remainingFraction = (1f - slideProgress.value).coerceIn(0f, 1f)
        val remainingMs = (durationMs * remainingFraction).roundToInt().coerceAtLeast(16)
        slideProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
        )
        if (slideProgress.value >= 0.999f) {
            goNext()
        }
    }

    val topScrimBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color(0xAA000000),
                Color(0x44000000),
                Color.Transparent
            )
        )
    }
    val bottomScrimBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.Transparent,
                Color(0xBB000000),
                Color(0xE6000000)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D14))
            .testTag("announcement_stories_viewer")
    ) {
        // 1. Capa de contenido con transición suave entre avisos
        AnimatedContent(
            targetState = story,
            transitionSpec = {
                fadeIn(tween(170)) togetherWith fadeOut(tween(140))
            },
            contentKey = { it.id },
            label = "story_slide_content"
        ) { activeStory ->
            when (activeStory.mediaType.lowercase()) {
                "image" -> ImageStoryContent(story = activeStory)
                "video" -> VideoStoryContent(
                    story = activeStory,
                    isPaused = effectivePaused,
                    isMuted = isMuted,
                    isLoading = isVideoLoading,
                    errorMessage = videoError,
                    onLoadingChange = { isVideoLoading = it },
                    onPlayingChange = { isVideoPlaying = it },
                    onProgressUpdate = { fraction ->
                        videoProgressState.floatValue = fraction.coerceIn(0f, 1f)
                    },
                    onCompleted = { goNext() },
                    onError = { msg ->
                        isVideoLoading = false
                        isVideoPlaying = false
                        videoError = msg
                    }
                )
                else -> TextStoryContent(story = activeStory)
            }
        }

        // 2. Capa de gestos unificada (mantener presionado para pausar, tocar izq/der, deslizar horizontal)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(stories.size, safeIndex) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downX = down.position.x
                        val downTime = System.currentTimeMillis()
                        var totalDragX = 0f
                        var isHorizontalSwipe = false
                        var holdActivated = false
                        var lastX = downX

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                break
                            }
                            val dx = change.position.x - lastX
                            lastX = change.position.x
                            totalDragX += dx
                            val elapsed = System.currentTimeMillis() - downTime

                            if (!isHorizontalSwipe && abs(totalDragX) > 42f) {
                                isHorizontalSwipe = true
                                if (holdActivated) {
                                    holdActivated = false
                                    isHolding = false
                                }
                            } else if (!isHorizontalSwipe && !holdActivated && elapsed >= 180L) {
                                holdActivated = true
                                isHolding = true
                            }
                        }

                        if (holdActivated) {
                            isHolding = false
                        } else if (isHorizontalSwipe) {
                            if (totalDragX < -70f) {
                                goNext()
                            } else if (totalDragX > 70f) {
                                goPrevious()
                            }
                        } else {
                            val tapDuration = System.currentTimeMillis() - downTime
                            if (tapDuration < 260L) {
                                if (downX < size.width * 0.32f) {
                                    goPrevious()
                                } else {
                                    goNext()
                                }
                            }
                        }
                    }
                }
        )

        // 3. Degradado superior sutil para legibilidad de barras de progreso y encabezado
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .align(Alignment.TopCenter)
                .background(topScrimBrush)
        )

        // 4. Barras de progreso superiores (dibujo puro en Canvas) + encabezado con cierre y control de volumen
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            StoryProgressBars(
                count = stories.size,
                activeIndex = safeIndex,
                progressProvider = {
                    if (useVideoProgress) videoProgressState.floatValue else slideProgress.value
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.logo_ebp),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = story.title.ifBlank { stringResource(R.string.stories_header_default) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = remember(story.id, story.createdAtMillis, safeIndex, stories.size) {
                        buildStoryMetaLabel(
                            createdAtMillis = story.createdAtMillis,
                            index = safeIndex,
                            total = stories.size
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }

                if (isVideoStory) {
                    IconButton(
                        onClick = { isMuted = !isMuted },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("story_mute_button")
                    ) {
                        Icon(
                            imageVector = if (isMuted) {
                                Icons.AutoMirrored.Filled.VolumeOff
                            } else {
                                Icons.AutoMirrored.Filled.VolumeUp
                            },
                            contentDescription = stringResource(R.string.stories_toggle_mute),
                            tint = Color.White
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("story_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.stories_close),
                        tint = Color.White
                    )
                }
            }
        }

        // 5. Pie de foto/video + tarjeta de archivo descargable (si attachmentUrl no está vacío)
        val hasBottomOverlay = (story.mediaType != "text" && (story.title.isNotBlank() || story.text.isNotBlank())) ||
            story.attachmentUrl.isNotBlank()

        if (hasBottomOverlay) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(bottomScrimBrush)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (story.mediaType != "text" && story.text.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    ) {
                        if (story.title.isNotBlank()) {
                            Text(
                                text = story.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = story.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.94f),
                            lineHeight = 21.sp
                        )
                    }
                }

                if (story.attachmentUrl.isNotBlank()) {
                    AttachmentDownloadCard(
                        attachmentName = story.attachmentName.ifBlank {
                            stringResource(R.string.stories_download_attachment_default)
                        },
                        attachmentSizeLabel = story.attachmentSizeLabel,
                        onClick = {
                            val url = story.attachmentUrl.trim()
                            val validScheme = url.startsWith("https://", ignoreCase = true)
                            val opened = validScheme && runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            }.isSuccess
                            if (!opened) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.stories_attachment_error),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }
            }
        }

        // Indicador sutil cuando el usuario mantiene presionado para pausar
        AnimatedVisibility(
            visible = isHolding,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 66.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0x99000000),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Text(
                    text = stringResource(R.string.stories_paused),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

/**
 * Dibuja todas las barras de progreso en una sola llamada de Canvas, leyendo [progressProvider]
 * únicamente durante la fase de dibujo (0 recomposiciones y 0 pases de layout por fotograma).
 */
@Composable
private fun StoryProgressBars(
    count: Int,
    activeIndex: Int,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val trackColor = remember { Color.White.copy(alpha = 0.32f) }
    Canvas(modifier = modifier) {
        if (count <= 0) return@Canvas
        val gapPx = 4.dp.toPx()
        val totalGaps = gapPx * (count - 1)
        val segWidth = ((size.width - totalGaps) / count).coerceAtLeast(1f)
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        val currentProgress = progressProvider().coerceIn(0f, 1f)

        for (i in 0 until count) {
            val left = i * (segWidth + gapPx)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(segWidth, size.height),
                cornerRadius = radius
            )
            val fillFraction = when {
                i < activeIndex -> 1f
                i == activeIndex -> currentProgress
                else -> 0f
            }
            if (fillFraction > 0f) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(left, 0f),
                    size = Size(segWidth * fillFraction, size.height),
                    cornerRadius = radius
                )
            }
        }
    }
}

@Composable
private fun TextStoryContent(story: AnnouncementStory) {
    val startColor = remember(story.backgroundColor) {
        parseHexColorOrDefault(story.backgroundColor, Color(0xFF1F2A44))
    }
    val endColor = remember(story.backgroundGradientEnd) {
        if (story.backgroundGradientEnd.isBlank()) null
        else parseHexColorOrDefault(story.backgroundGradientEnd, startColor)
    }
    val fgColor = remember(story.textColor) {
        parseHexColorOrDefault(story.textColor, Color.White)
    }

    val (fontFamily, fontWeight) = when (story.fontStyle.lowercase()) {
        "serif" -> LoraFontFamily to FontWeight.Medium
        "bold" -> PlusJakartaFontFamily to FontWeight.ExtraBold
        else -> PlusJakartaFontFamily to FontWeight.Medium
    }

    val bgModifier = if (endColor != null) {
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val angleRad = Math.toRadians(160.0)
                val dx = sin(angleRad).toFloat()
                val dy = -cos(angleRad).toFloat()
                val cx = size.width / 2f
                val cy = size.height / 2f
                val halfDiag = hypot(size.width, size.height) / 2f
                val brush = Brush.linearGradient(
                    colors = listOf(startColor, endColor),
                    start = Offset(cx - dx * halfDiag, cy - dy * halfDiag),
                    end = Offset(cx + dx * halfDiag, cy + dy * halfDiag)
                )
                onDrawBehind {
                    drawRect(brush = brush)
                }
            }
    } else {
        Modifier
            .fillMaxSize()
            .background(startColor)
    }

    Box(modifier = bgModifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 96.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (story.title.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = fgColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, fgColor.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = story.title,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = fontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        color = fgColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            if (story.text.isNotBlank()) {
                val textLen = story.text.length
                val fontSizeSp = when {
                    textLen <= 80 -> 28.sp
                    textLen <= 180 -> 23.sp
                    textLen <= 350 -> 19.sp
                    else -> 17.sp
                }
                val lineHeightSp = (fontSizeSp.value * 1.42f).sp

                Text(
                    text = story.text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = fontFamily,
                        fontWeight = fontWeight,
                        fontSize = fontSizeSp,
                        lineHeight = lineHeightSp
                    ),
                    color = fgColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 540.dp)
                )
            }
        }
    }
}

@Composable
private fun ImageStoryContent(story: AnnouncementStory) {
    val context = LocalContext.current
    val imageRequest = remember(story.mediaUrl) {
        ImageRequest.Builder(context)
            .data(story.mediaUrl)
            .crossfade(160)
            .build()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D14)),
        contentAlignment = Alignment.Center
    ) {
        if (story.mediaUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = story.title.ifBlank { stringResource(R.string.stories_header_default) },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                },
                error = {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.stories_media_error),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun VideoStoryContent(
    story: AnnouncementStory,
    isPaused: Boolean,
    isMuted: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onLoadingChange: (Boolean) -> Unit,
    onPlayingChange: (Boolean) -> Unit,
    onProgressUpdate: (Float) -> Unit,
    onCompleted: () -> Unit,
    onError: (String) -> Unit
) {
    var mediaPlayerRef by remember(story.id) { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember(story.id) { mutableStateOf<VideoView?>(null) }

    // Sincronizar volumen / mute
    LaunchedEffect(mediaPlayerRef, isMuted) {
        runCatching {
            val vol = if (isMuted) 0f else 1f
            mediaPlayerRef?.setVolume(vol, vol)
        }
    }

    // Pausar / reanudar video al mantener presionado o al cambiar ciclo de vida
    LaunchedEffect(videoViewRef, isPaused) {
        val vv = videoViewRef ?: return@LaunchedEffect
        runCatching {
            if (isPaused) {
                if (vv.isPlaying) vv.pause()
            } else {
                if (!vv.isPlaying && errorMessage == null) vv.start()
            }
        }
    }

    // Actualizar progreso de video (solo invalida fase de dibujo en StoryProgressBars)
    LaunchedEffect(story.id, videoViewRef, isPaused, errorMessage) {
        while (errorMessage == null && !isPaused) {
            delay(50L)
            val vv = videoViewRef
            if (vv != null && vv.isPlaying) {
                val dur = vv.duration
                if (dur > 0) {
                    onProgressUpdate(vv.currentPosition.toFloat() / dur.toFloat())
                }
            }
        }
    }

    DisposableEffect(story.id) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            mediaPlayerRef = null
            videoViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val cleanVideoUrl = story.mediaUrl.trim()
        val isHttpsVideo = cleanVideoUrl.startsWith("https://", ignoreCase = true)
        LaunchedEffect(story.id, isHttpsVideo) {
            if (!isHttpsVideo && errorMessage == null) {
                onError("Enlace de video no compatible (se requiere HTTPS).")
            }
        }
        if (isHttpsVideo && errorMessage == null) {
            androidx.compose.runtime.key(story.id) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            videoViewRef = this
                            onLoadingChange(true)
                            setVideoURI(Uri.parse(cleanVideoUrl))
                            setOnPreparedListener { mp ->
                                mediaPlayerRef = mp
                                val vol = if (isMuted) 0f else 1f
                                mp.setVolume(vol, vol)
                                onLoadingChange(false)
                                onPlayingChange(true)
                                if (!isPaused) {
                                    start()
                                }
                            }
                            setOnCompletionListener {
                                onPlayingChange(false)
                                onProgressUpdate(1f)
                                onCompleted()
                            }
                            setOnErrorListener { _, _, _ ->
                                onError("No se pudo reproducir el video.")
                                true
                            }
                        }
                    },
                    update = { view ->
                        videoViewRef = view
                    }
                )
            }
        }

        if (isLoading && errorMessage == null) {
            CircularProgressIndicator(color = Color.White)
        }

        if (errorMessage != null) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AttachmentDownloadCard(
    attachmentName: String,
    attachmentSizeLabel: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f)),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("story_attachment_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AttachFile,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = attachmentName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaText = if (attachmentSizeLabel.isNotBlank()) {
                    "$attachmentSizeLabel · ${stringResource(R.string.stories_open_or_download)}"
                } else {
                    stringResource(R.string.stories_open_or_download)
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = stringResource(R.string.stories_open_or_download),
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private fun parseHexColorOrDefault(raw: String, fallback: Color): Color {
    val clean = raw.trim()
    if (clean.isEmpty()) return fallback
    return runCatching {
        val hex = if (clean.startsWith("#")) clean else "#$clean"
        Color(AndroidColor.parseColor(hex))
    }.getOrElse { fallback }
}

private fun buildStoryMetaLabel(createdAtMillis: Long, index: Int, total: Int): String {
    val counter = "${index + 1}/$total"
    if (createdAtMillis <= 0L) return counter
    val diffMs = (System.currentTimeMillis() - createdAtMillis).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    val rel = when {
        mins < 2L -> "Ahora"
        mins < 60L -> "Hace $mins min"
        hours < 24L -> "Hace $hours h"
        else -> "Hace $days d"
    }
    return "$rel · $counter"
}
