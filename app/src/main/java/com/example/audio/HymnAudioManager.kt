package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.data.local.AudioCacheEntity
import com.example.data.repository.HimnarioRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class AudioRepeatMode {
    OFF,
    ONE,
    ALL
}

@Immutable
data class AudioPlaybackState(
    val activeDocId: String? = null,
    val activeSection: String = "",
    val activeAudioUrl: String = "",
    val durationSecHint: Int = 0,
    val contentVersion: Long = 1L,
    val title: String = "",
    val subtitle: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val hasActiveSession: Boolean = false,
    val durationMs: Int = 0,
    val isOfflineSource: Boolean = false,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val errorMessage: String? = null,
    val downloadingDocId: String? = null,
    val downloadProgress: Float = 0f
)

class HymnAudioManager(
    private val context: Context,
    private val repository: HimnarioRepository,
    private val scope: CoroutineScope
) {
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    // Comparte dispatcher y connectionPool con okHttp para minimizar hilos y memoria RAM
    private val probeOkHttp = okHttp.newBuilder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val audioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    @Volatile
    private var resumeOnFocusGain = false
    private var focusRequest: AudioFocusRequest? = null

    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        val player = mediaPlayer
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                resumeOnFocusGain = false
                if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
                    runCatching { player.pause() }
                    _state.update { it.copy(isPlaying = false) }
                }
                abandonAudioFocus()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                val wasPlaying = player != null && runCatching { player.isPlaying }.getOrDefault(false)
                resumeOnFocusGain = wasPlaying
                if (wasPlaying) {
                    runCatching { player?.pause() }
                    _state.update { it.copy(isPlaying = false) }
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { player?.setVolume(0.25f, 0.25f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { player?.setVolume(1.0f, 1.0f) }
                if (resumeOnFocusGain && player != null && !runCatching { player.isPlaying }.getOrDefault(false)) {
                    resumeOnFocusGain = false
                    runCatching {
                        player.start()
                        _state.update { it.copy(isPlaying = true) }
                        startProgressPolling()
                    }
                }
            }
        }
    }

    private val audioAvailabilityCache = ConcurrentHashMap<String, Boolean>()

    private val audioDir: File
        get() = File(context.filesDir, "audios").apply { if (!exists()) mkdirs() }

    private var mediaPlayer: MediaPlayer? = null
    private var playbackJob: Job? = null
    private var progressJob: Job? = null
    private var downloadJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    /**
     * Flujo aislado exclusivamente para la posición en milisegundos.
     * Al separarlo de AudioPlaybackState, los ticks del reproductor solo recomponen
     * la barra de progreso y los contadores de tiempo, manteniendo el resto de la app a 0 recomposiciones.
     */
    private val _positionMs = MutableStateFlow(0)
    val positionMs: StateFlow<Int> = _positionMs.asStateFlow()

    /** Callback opcional cuando un canto termina con repeatMode == ALL. */
    var onAutoAdvanceRequested: (() -> Unit)? = null

    private fun requestAudioFocus(): Boolean {
        val am = audioManager ?: return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(audioAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener(audioFocusListener)
                .build()
                .also { focusRequest = it }
            am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                audioFocusListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            focusRequest?.let { runCatching { am.abandonAudioFocusRequest(it) } }
        } else {
            @Suppress("DEPRECATION")
            runCatching { am.abandonAudioFocus(audioFocusListener) }
        }
    }

    /**
     * Comprueba silenciosamente si un audio automático en Cloudflare R2 existe (HTTP 2xx)
     * o todavía no ha sido subido (HTTP 404). Nunca muestra errores al usuario.
     */
    suspend fun checkAudioExists(url: String): Boolean {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) return false
        audioAvailabilityCache[cleanUrl]?.let { return it }
        if (!repository.isNetworkAvailable()) return false

        return withContext(Dispatchers.IO) {
            runCatching {
                val headReq = Request.Builder()
                    .url(cleanUrl)
                    .head()
                    .build()
                probeOkHttp.newCall(headReq).execute().use { response ->
                    when {
                        response.isSuccessful -> {
                            audioAvailabilityCache[cleanUrl] = true
                            true
                        }
                        response.code == 404 || response.code == 403 -> {
                            audioAvailabilityCache[cleanUrl] = false
                            false
                        }
                        response.code == 405 -> {
                            val rangeReq = Request.Builder()
                                .url(cleanUrl)
                                .header("Range", "bytes=0-0")
                                .get()
                                .build()
                            probeOkHttp.newCall(rangeReq).execute().use { rangeRes ->
                                val exists = rangeRes.isSuccessful
                                if (exists || rangeRes.code == 404 || rangeRes.code == 403) {
                                    audioAvailabilityCache[cleanUrl] = exists
                                }
                                exists
                            }
                        }
                        else -> false
                    }
                }
            }.getOrDefault(false)
        }
    }

    fun clearAvailabilityCache() {
        audioAvailabilityCache.clear()
    }

    fun playOrEnsureActive(
        docId: String,
        title: String,
        subtitle: String,
        audioUrl: String,
        durationSecHint: Int = 0,
        contentVersion: Long = 1L,
        section: String = "hymns"
    ) {
        val current = _state.value
        val player = mediaPlayer
        if (current.activeDocId == docId && current.hasActiveSession && player != null && current.errorMessage == null) {
            if (!current.isPlaying && !current.isBuffering) {
                runCatching {
                    requestAudioFocus()
                    player.setVolume(1.0f, 1.0f)
                    player.start()
                    _state.update { it.copy(isPlaying = true) }
                    startProgressPolling()
                }.onFailure {
                    startNewPlayback(docId, title, subtitle, audioUrl, durationSecHint, contentVersion, section)
                }
            }
            return
        }
        startNewPlayback(docId, title, subtitle, audioUrl, durationSecHint, contentVersion, section)
    }

    fun toggleCurrentPlayPause() {
        val current = _state.value
        val docId = current.activeDocId ?: return
        val player = mediaPlayer

        if (player != null && !current.isBuffering && current.errorMessage == null) {
            runCatching {
                if (player.isPlaying) {
                    resumeOnFocusGain = false
                    player.pause()
                    abandonAudioFocus()
                    _state.update { it.copy(isPlaying = false) }
                } else {
                    val dur = current.durationMs
                    if (dur > 0 && _positionMs.value >= dur - 250) {
                        player.seekTo(0)
                        _positionMs.value = 0
                    }
                    requestAudioFocus()
                    player.setVolume(1.0f, 1.0f)
                    player.start()
                    _state.update { it.copy(isPlaying = true) }
                    startProgressPolling()
                }
            }.onFailure { err ->
                Log.w("HymnAudio", "Error toggling active playback", err)
                startNewPlayback(
                    docId = docId,
                    title = current.title,
                    subtitle = current.subtitle,
                    audioUrl = current.activeAudioUrl,
                    durationSecHint = current.durationSecHint,
                    contentVersion = current.contentVersion,
                    section = current.activeSection.ifBlank { "hymns" }
                )
            }
            return
        }

        if (!current.isBuffering) {
            startNewPlayback(
                docId = docId,
                title = current.title,
                subtitle = current.subtitle,
                audioUrl = current.activeAudioUrl,
                durationSecHint = current.durationSecHint,
                contentVersion = current.contentVersion,
                section = current.activeSection.ifBlank { "hymns" }
            )
        }
    }

    fun cycleRepeatMode() {
        _state.update { current ->
            val next = when (current.repeatMode) {
                AudioRepeatMode.OFF -> AudioRepeatMode.ONE
                AudioRepeatMode.ONE -> AudioRepeatMode.ALL
                AudioRepeatMode.ALL -> AudioRepeatMode.OFF
            }
            current.copy(repeatMode = next)
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    private fun startNewPlayback(
        docId: String,
        title: String,
        subtitle: String,
        audioUrl: String,
        durationSecHint: Int,
        contentVersion: Long,
        section: String
    ) {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            stopPlaybackInternal(clearActiveTrack = false)
            val cleanAudioUrl = audioUrl.trim()
            val cached = repository.getAudioCacheEntry(docId)
            val localFile = cached?.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }

            if (localFile == null && !cleanAudioUrl.startsWith("https://", ignoreCase = true)) {
                _state.update {
                    it.copy(
                        activeDocId = docId,
                        activeSection = section,
                        activeAudioUrl = cleanAudioUrl,
                        durationSecHint = durationSecHint,
                        contentVersion = contentVersion,
                        title = title,
                        subtitle = subtitle,
                        isBuffering = false,
                        isPlaying = false,
                        hasActiveSession = true,
                        errorMessage = "Este canto todavía no tiene un audio disponible."
                    )
                }
                return@launch
            }

            if (localFile == null && !repository.isNetworkAvailable()) {
                _state.update {
                    it.copy(
                        activeDocId = docId,
                        activeSection = section,
                        activeAudioUrl = cleanAudioUrl,
                        durationSecHint = durationSecHint,
                        contentVersion = contentVersion,
                        title = title,
                        subtitle = subtitle,
                        isBuffering = false,
                        isPlaying = false,
                        hasActiveSession = true,
                        errorMessage = "Sin conexión. Descarga este audio cuando tengas internet para escucharlo offline."
                    )
                }
                return@launch
            }

            _positionMs.value = 0
            _state.update {
                it.copy(
                    activeDocId = docId,
                    activeSection = section,
                    activeAudioUrl = cleanAudioUrl,
                    durationSecHint = durationSecHint,
                    contentVersion = contentVersion,
                    title = title,
                    subtitle = subtitle,
                    isBuffering = true,
                    isPlaying = false,
                    hasActiveSession = true,
                    durationMs = (durationSecHint * 1000).coerceAtLeast(0),
                    isOfflineSource = localFile != null,
                    errorMessage = null
                )
            }

            var createdPlayer: MediaPlayer? = null
            try {
                val mp = MediaPlayer()
                createdPlayer = mp
                mediaPlayer = mp
                mp.setAudioAttributes(audioAttributes)
                if (localFile != null) {
                    mp.setDataSource(localFile.absolutePath)
                } else {
                    mp.setDataSource(cleanAudioUrl)
                }
                mp.setOnPreparedListener { prepared ->
                    // Protege contra condiciones de carrera si el usuario cambió de canto mientras cargaba
                    if (mediaPlayer !== prepared) {
                        runCatching { prepared.release() }
                        return@setOnPreparedListener
                    }
                    requestAudioFocus()
                    prepared.setVolume(1.0f, 1.0f)
                    prepared.start()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = true,
                            hasActiveSession = true,
                            durationMs = prepared.duration.coerceAtLeast(durationSecHint * 1000),
                            errorMessage = null
                        )
                    }
                    startProgressPolling()
                }
                mp.setOnCompletionListener { completedPlayer ->
                    if (mediaPlayer !== completedPlayer) return@setOnCompletionListener
                    val mode = _state.value.repeatMode
                    when (mode) {
                        AudioRepeatMode.ONE -> {
                            runCatching {
                                completedPlayer.seekTo(0)
                                completedPlayer.start()
                                _positionMs.value = 0
                                _state.update { it.copy(isPlaying = true) }
                                startProgressPolling()
                            }
                        }
                        AudioRepeatMode.ALL -> {
                            _positionMs.value = _state.value.durationMs
                            _state.update { it.copy(isPlaying = false) }
                            onAutoAdvanceRequested?.invoke()
                        }
                        AudioRepeatMode.OFF -> {
                            abandonAudioFocus()
                            _positionMs.value = _state.value.durationMs
                            _state.update { it.copy(isPlaying = false) }
                        }
                    }
                }
                mp.setOnErrorListener { erroredPlayer, what, extra ->
                    Log.w("HymnAudio", "MediaPlayer error what=$what extra=$extra")
                    if (mediaPlayer === erroredPlayer) {
                        mediaPlayer = null
                    }
                    runCatching {
                        erroredPlayer.reset()
                        erroredPlayer.release()
                    }
                    abandonAudioFocus()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "No se pudo reproducir el audio. Verifica la conexión o el enlace."
                        )
                    }
                    true
                }
                mp.prepareAsync()
            } catch (e: CancellationException) {
                createdPlayer?.let { p ->
                    if (mediaPlayer === p) mediaPlayer = null
                    runCatching { p.release() }
                }
                throw e
            } catch (e: Exception) {
                Log.w("HymnAudio", "Failed preparing audio", e)
                createdPlayer?.let { p ->
                    if (mediaPlayer === p) mediaPlayer = null
                    runCatching { p.release() }
                }
                abandonAudioFocus()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Error al cargar el audio: ${e.localizedMessage ?: "archivo no disponible"}"
                    )
                }
            }
        }
    }

    fun seekTo(positionMs: Int) {
        val player = mediaPlayer ?: return
        val clamped = positionMs.coerceAtLeast(0)
        runCatching {
            player.seekTo(clamped)
            _positionMs.value = clamped
        }
    }

    fun downloadForOffline(
        docId: String,
        audioUrl: String,
        contentVersion: Long
    ) {
        val cleanAudioUrl = audioUrl.trim()
        if (!cleanAudioUrl.startsWith("https://", ignoreCase = true)) {
            _state.update {
                it.copy(
                    activeDocId = it.activeDocId ?: docId,
                    errorMessage = "No hay enlace HTTPS de audio configurado."
                )
            }
            return
        }
        if (!repository.isNetworkAvailable()) {
            _state.update {
                it.copy(
                    activeDocId = it.activeDocId ?: docId,
                    errorMessage = "Conéctate a internet para descargar este audio."
                )
            }
            return
        }
        if (_state.value.downloadingDocId == docId) return

        downloadJob?.cancel()
        downloadJob = scope.launch {
            val existing = repository.getAudioCacheEntry(docId)
            if (existing != null &&
                existing.audioUrl == cleanAudioUrl &&
                existing.contentVersion >= contentVersion &&
                File(existing.localFilePath).let { it.exists() && it.length() > 0L }
            ) {
                return@launch
            }

            _state.update {
                it.copy(
                    downloadingDocId = docId,
                    downloadProgress = 0.05f,
                    errorMessage = null
                )
            }

            val safeName = docId.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val tempFile = File(audioDir, "$safeName.tmp")
            val finalFile = File(audioDir, "$safeName.audio")

            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder().url(cleanAudioUrl).build()
                    okHttp.newCall(req).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Servidor respondió HTTP ${response.code}")
                        }
                        val body = response.body ?: throw IllegalStateException("Respuesta de audio vacía")
                        val totalBytes = body.contentLength()
                        var copied = 0L

                        body.byteStream().use { input ->
                            tempFile.outputStream().use { output ->
                                val buffer = ByteArray(16 * 1024)
                                var read = input.read(buffer)
                                var lastEmitMs = 0L
                                var lastEmitPct = 0f
                                while (read != -1) {
                                    if (!isActive) throw CancellationException("Descarga cancelada")
                                    output.write(buffer, 0, read)
                                    copied += read
                                    if (totalBytes > 0L) {
                                        val pct = (copied.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.99f)
                                        val now = System.currentTimeMillis()
                                        if (now - lastEmitMs >= 150L || pct - lastEmitPct >= 0.04f) {
                                            lastEmitMs = now
                                            lastEmitPct = pct
                                            _state.update { it.copy(downloadProgress = pct) }
                                        }
                                    }
                                    read = input.read(buffer)
                                }
                                output.flush()
                            }
                        }

                        if (copied <= 0L) {
                            throw IllegalStateException("El archivo descargado está vacío")
                        }
                        if (finalFile.exists()) finalFile.delete()
                        if (!tempFile.renameTo(finalFile)) {
                            tempFile.copyTo(finalFile, overwrite = true)
                            tempFile.delete()
                        }

                        repository.saveAudioCacheEntry(
                            AudioCacheEntity(
                                docId = docId,
                                audioUrl = cleanAudioUrl,
                                localFilePath = finalFile.absolutePath,
                                sizeBytes = finalFile.length(),
                                contentVersion = contentVersion,
                                downloadedAtMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }.also { res ->
                    if (res.isFailure && tempFile.exists()) {
                        runCatching { tempFile.delete() }
                    }
                }
            }

            result.onSuccess {
                _state.update {
                    it.copy(
                        downloadingDocId = null,
                        downloadProgress = 1f,
                        isOfflineSource = if (it.activeDocId == docId) true else it.isOfflineSource,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                if (tempFile.exists()) runCatching { tempFile.delete() }
                if (err is CancellationException) {
                    _state.update { it.copy(downloadingDocId = null, downloadProgress = 0f) }
                    throw err
                }
                Log.w("HymnAudio", "Audio download failed", err)
                _state.update {
                    it.copy(
                        downloadingDocId = null,
                        downloadProgress = 0f,
                        errorMessage = "No se pudo descargar el audio: ${err.localizedMessage ?: "error de red"}"
                    )
                }
            }
        }
    }

    fun deleteOfflineAudio(docId: String) {
        scope.launch {
            if (_state.value.activeDocId == docId && _state.value.isOfflineSource) {
                stopPlaybackInternal(clearActiveTrack = true)
            }
            repository.deleteAudioCacheEntry(docId)
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        stopPlaybackInternal(clearActiveTrack = true)
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { player.currentPosition }.getOrDefault(0)
                    val dur = runCatching { player.duration }.getOrDefault(_state.value.durationMs)
                    if (_positionMs.value != pos) {
                        _positionMs.value = pos
                    }
                    if (dur > _state.value.durationMs) {
                        _state.update { it.copy(durationMs = dur) }
                    }
                } else {
                    break
                }
                delay(450L)
            }
        }
    }

    private fun stopPlaybackInternal(clearActiveTrack: Boolean = false) {
        progressJob?.cancel()
        progressJob = null
        resumeOnFocusGain = false
        abandonAudioFocus()
        val oldPlayer = mediaPlayer
        mediaPlayer = null
        _positionMs.value = 0
        _state.update {
            if (clearActiveTrack) {
                it.copy(
                    activeDocId = null,
                    activeSection = "",
                    activeAudioUrl = "",
                    durationSecHint = 0,
                    contentVersion = 1L,
                    title = "",
                    subtitle = "",
                    isPlaying = false,
                    isBuffering = false,
                    hasActiveSession = false,
                    durationMs = 0,
                    errorMessage = null
                )
            } else {
                it.copy(
                    isPlaying = false,
                    isBuffering = false
                )
            }
        }
        if (oldPlayer != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    if (oldPlayer.isPlaying) oldPlayer.stop()
                    oldPlayer.reset()
                    oldPlayer.release()
                }
            }
        }
    }

    fun release() {
        playbackJob?.cancel()
        downloadJob?.cancel()
        stopPlaybackInternal(clearActiveTrack = true)
        runCatching { okHttp.connectionPool.evictAll() }
    }
}
