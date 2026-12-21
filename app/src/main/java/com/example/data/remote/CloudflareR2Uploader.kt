package com.example.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.max

data class R2UploadResult(
    val url: String,
    val fileName: String,
    val sizeLabel: String,
    val sizeBytes: Long
)

/**
 * Cliente seguro para subir imágenes, videos o archivos adjuntos a Cloudflare R2
 * a través de un Cloudflare Worker protegido con el ID Token de Firebase Auth.
 * No requiere claves privadas de R2 dentro del APK ni permisos de almacenamiento
 * (usa directamente los Uri del Android Photo Picker y Storage Access Framework).
 */
class CloudflareR2Uploader(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun uploadFromUri(
        workerUploadUrl: String,
        uri: Uri,
        mediaType: String, // "image" | "video" | "attachment"
        folder: String = "announcements"
    ): Result<R2UploadResult> = withContext(Dispatchers.IO) {
        try {
            val cleanWorkerUrl = workerUploadUrl.trim()
            require(cleanWorkerUrl.startsWith("https://", ignoreCase = true)) {
                "Configura primero la URL HTTPS de tu Cloudflare Worker en la sección de conexión R2."
            }

            val user = Firebase.auth.currentUser
                ?: throw IllegalStateException("Debes iniciar sesión como administrador para subir archivos.")
            val initialToken = user.getIdToken(false).await()?.token
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("No se pudo obtener el token de sesión de Firebase.")

            val meta = queryUriMetadata(uri)
            val originalMime = context.contentResolver.getType(uri).orEmpty()

            val prepared = if (mediaType == "image" && !originalMime.equals("image/gif", ignoreCase = true)) {
                prepareCompressedImage(uri, meta.fileName, originalMime)
            } else {
                prepareRawFile(uri, meta.fileName, originalMime, maxBytes = MAX_MEDIA_BYTES)
            }

            fun executeRequest(bearerToken: String): Pair<Int, String> {
                val multipartBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("folder", folder)
                    .addFormDataPart("mediaType", mediaType)
                    .addFormDataPart(
                        name = "file",
                        filename = prepared.fileName,
                        body = prepared.bytes.toRequestBody(prepared.mimeType.toMediaType())
                    )
                    .build()

                val request = Request.Builder()
                    .url(cleanWorkerUrl)
                    .header("Authorization", "Bearer $bearerToken")
                    .header("Accept", "application/json")
                    .post(multipartBody)
                    .build()

                return client.newCall(request).execute().use { response ->
                    response.code to response.body?.string().orEmpty()
                }
            }

            var (statusCode, rawBody) = executeRequest(initialToken)
            if (statusCode == 401) {
                val refreshedToken = user.getIdToken(true).await()?.token
                if (!refreshedToken.isNullOrBlank()) {
                    val retried = executeRequest(refreshedToken)
                    statusCode = retried.first
                    rawBody = retried.second
                }
            }

            if (statusCode !in 200..299) {
                val serverMsg = runCatching {
                    JSONObject(rawBody).optString("error").ifBlank { rawBody.take(180) }
                }.getOrDefault(rawBody.take(180))
                throw IllegalStateException(
                    "Error al subir a Cloudflare (HTTP $statusCode): ${serverMsg.ifBlank { "respuesta inválida" }}"
                )
            }

            val json = JSONObject(rawBody)
            val uploadedUrl = json.optString("url")
                .ifBlank { json.optString("publicUrl") }
                .trim()
            if (!uploadedUrl.startsWith("https://", ignoreCase = true)) {
                throw IllegalStateException("El Worker no devolvió una URL pública válida.")
            }

            val returnedName = json.optString("fileName").ifBlank { prepared.fileName }
            val returnedBytes = json.optLong("sizeBytes", prepared.bytes.size.toLong())
                .coerceAtLeast(prepared.bytes.size.toLong())
            val sizeLabel = json.optString("sizeLabel")
                .ifBlank { formatFileSize(returnedBytes) }

            Result.success(
                R2UploadResult(
                    url = uploadedUrl,
                    fileName = returnedName,
                    sizeLabel = sizeLabel,
                    sizeBytes = returnedBytes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun prepareCompressedImage(
        uri: Uri,
        originalName: String,
        originalMime: String
    ): PreparedUpload {
        // En Android 9+ (API 28+), ImageDecoder respeta orientación EXIF y soporta HEIC/WebP/PNG/JPEG.
        val decoded: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val srcW = info.size.width
                    val srcH = info.size.height
                    val longest = max(srcW, srcH)
                    if (longest > MAX_IMAGE_DIMENSION) {
                        val ratio = MAX_IMAGE_DIMENSION.toFloat() / longest.toFloat()
                        val targetW = (srcW * ratio).toInt().coerceAtLeast(1)
                        val targetH = (srcH * ratio).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            }.getOrNull()
        } else {
            null
        } ?: decodeWithBitmapFactory(uri)

        if (decoded == null) {
            // Respaldo: si el formato de imagen no pudo decodificarse a Bitmap, subir archivo original.
            return prepareRawFile(
                uri = uri,
                originalName = originalName,
                originalMime = originalMime.ifBlank { "image/jpeg" },
                maxBytes = MAX_MEDIA_BYTES
            )
        }

        val keepPng = originalMime.equals("image/png", ignoreCase = true) && decoded.hasAlpha()
        val outBytes = try {
            ByteArrayOutputStream().use { baos ->
                if (keepPng) {
                    decoded.compress(Bitmap.CompressFormat.PNG, 100, baos)
                } else {
                    decoded.compress(Bitmap.CompressFormat.JPEG, 84, baos)
                }
                baos.toByteArray()
            }
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }

        val baseName = originalName
            .substringBeforeLast('.')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(64)
            .ifBlank { "aviso_${System.currentTimeMillis()}" }

        return PreparedUpload(
            bytes = outBytes,
            fileName = if (keepPng) "$baseName.png" else "$baseName.jpg",
            mimeType = if (keepPng) "image/png" else "image/jpeg"
        )
    }

    private fun decodeWithBitmapFactory(uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val opened = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                // Nota: decodeStream devuelve null cuando inJustDecodeBounds = true; retornamos true explícitamente.
                BitmapFactory.decodeStream(stream, null, boundsOpts)
                true
            } ?: false
        }.getOrDefault(false)

        if (!opened) return null

        val srcW = boundsOpts.outWidth
        val srcH = boundsOpts.outHeight
        if (srcW <= 0 || srcH <= 0) return null

        val sampleSize = computeInSampleSize(srcW, srcH, MAX_IMAGE_DIMENSION)
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull() ?: return null

        val longest = max(raw.width, raw.height)
        if (longest > MAX_IMAGE_DIMENSION) {
            val ratio = MAX_IMAGE_DIMENSION.toFloat() / longest.toFloat()
            val targetW = (raw.width * ratio).toInt().coerceAtLeast(1)
            val targetH = (raw.height * ratio).toInt().coerceAtLeast(1)
            return try {
                Bitmap.createScaledBitmap(raw, targetW, targetH, true).also {
                    if (it !== raw && !raw.isRecycled) raw.recycle()
                }
            } catch (e: Exception) {
                if (!raw.isRecycled) raw.recycle()
                throw e
            }
        }
        return raw
    }

    private fun prepareRawFile(
        uri: Uri,
        originalName: String,
        originalMime: String,
        maxBytes: Long
    ): PreparedUpload {
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            val baos = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0L
            var read = input.read(buffer)
            while (read != -1) {
                total += read
                if (total > maxBytes) {
                    throw IllegalStateException(
                        "El archivo supera el límite permitido (${formatFileSize(maxBytes)})."
                    )
                }
                baos.write(buffer, 0, read)
                read = input.read(buffer)
            }
            baos.toByteArray()
        } ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")

        if (bytes.isEmpty()) {
            throw IllegalStateException("El archivo seleccionado está vacío.")
        }

        val safeName = originalName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(80)
            .ifBlank { "archivo_${System.currentTimeMillis()}" }

        return PreparedUpload(
            bytes = bytes,
            fileName = safeName,
            mimeType = originalMime.ifBlank { "application/octet-stream" }
        )
    }

    private fun queryUriMetadata(uri: Uri): UriMetadata {
        var displayName = ""
        var size = -1L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx).orEmpty()
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return UriMetadata(
            fileName = displayName.ifBlank { uri.lastPathSegment.orEmpty().substringAfterLast('/') },
            sizeBytes = size
        )
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= maxDim) {
            sample *= 2
            longest /= 2
        }
        return sample
    }

    private data class UriMetadata(val fileName: String, val sizeBytes: Long)
    private data class PreparedUpload(val bytes: ByteArray, val fileName: String, val mimeType: String)

    companion object {
        private const val MAX_IMAGE_DIMENSION = 1600
        private const val MAX_MEDIA_BYTES = 45L * 1024L * 1024L // 45 MB

        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return ""
            return when {
                bytes < 1024L -> "$bytes B"
                bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
                else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            }
        }
    }
}
