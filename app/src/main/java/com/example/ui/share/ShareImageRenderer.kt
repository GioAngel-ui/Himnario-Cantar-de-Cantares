package com.example.ui.share

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.DrawableRes
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.Canto
import com.example.data.model.Estribillo
import com.example.data.model.Estrofa
import com.example.search.HymnSearchEngine
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class ShareBackgroundStyle(
    val id: String,
    val label: String,
    @DrawableRes val imageResId: Int?,
    val gradientTopColor: Int,
    val gradientBottomColor: Int,
    val isDark: Boolean,
    val overlayColor: Int,
    val accentColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int,
    val coroCardColor: Int
) {
    IMG_CIELO(
        id = "img_cielo",
        label = "Cielo",
        imageResId = R.drawable.img_share_bg_cielo,
        gradientTopColor = Color.parseColor("#FAF4E6"),
        gradientBottomColor = Color.parseColor("#F1DFC2"),
        isDark = false,
        overlayColor = Color.argb(145, 252, 248, 240),
        accentColor = Color.parseColor("#7B2828"),
        primaryTextColor = Color.parseColor("#231814"),
        secondaryTextColor = Color.parseColor("#5C483D"),
        coroCardColor = Color.argb(150, 243, 228, 190)
    ),
    IMG_OLIVO(
        id = "img_olivo",
        label = "Olivo",
        imageResId = R.drawable.img_share_bg_olivo,
        gradientTopColor = Color.parseColor("#F6F3E8"),
        gradientBottomColor = Color.parseColor("#E8E2CF"),
        isDark = false,
        overlayColor = Color.argb(115, 250, 246, 237),
        accentColor = Color.parseColor("#2E5A36"),
        primaryTextColor = Color.parseColor("#1B241C"),
        secondaryTextColor = Color.parseColor("#4B5A4C"),
        coroCardColor = Color.argb(155, 225, 236, 219)
    ),
    IMG_SANTUARIO(
        id = "img_santuario",
        label = "Santuario",
        imageResId = R.drawable.img_share_bg_santuario,
        gradientTopColor = Color.parseColor("#2D1418"),
        gradientBottomColor = Color.parseColor("#111018"),
        isDark = true,
        overlayColor = Color.argb(128, 18, 12, 16),
        accentColor = Color.parseColor("#E6C36E"),
        primaryTextColor = Color.parseColor("#FAF5EA"),
        secondaryTextColor = Color.parseColor("#D8CBB8"),
        coroCardColor = Color.argb(115, 87, 34, 27)
    ),
    IMG_CAMPO(
        id = "img_campo",
        label = "Campo",
        imageResId = R.drawable.img_share_bg_campo,
        gradientTopColor = Color.parseColor("#FAF5E4"),
        gradientBottomColor = Color.parseColor("#E7D6AC"),
        isDark = false,
        overlayColor = Color.argb(140, 252, 249, 241),
        accentColor = Color.parseColor("#7D5A12"),
        primaryTextColor = Color.parseColor("#211A10"),
        secondaryTextColor = Color.parseColor("#5C4D36"),
        coroCardColor = Color.argb(155, 245, 234, 200)
    ),
    COLOR_VINO(
        id = "color_vino",
        label = "Vino",
        imageResId = null,
        gradientTopColor = Color.parseColor("#7B2828"),
        gradientBottomColor = Color.parseColor("#3E1010"),
        isDark = true,
        overlayColor = Color.TRANSPARENT,
        accentColor = Color.parseColor("#F3D88C"),
        primaryTextColor = Color.parseColor("#FAF6ED"),
        secondaryTextColor = Color.parseColor("#EADBC8"),
        coroCardColor = Color.argb(64, 255, 255, 255)
    ),
    COLOR_PERGAMINO(
        id = "color_pergamino",
        label = "Pergamino",
        imageResId = null,
        gradientTopColor = Color.parseColor("#FAF6ED"),
        gradientBottomColor = Color.parseColor("#EBDEC5"),
        isDark = false,
        overlayColor = Color.TRANSPARENT,
        accentColor = Color.parseColor("#7B2828"),
        primaryTextColor = Color.parseColor("#1D1915"),
        secondaryTextColor = Color.parseColor("#5D5347"),
        coroCardColor = Color.argb(180, 243, 228, 190)
    ),
    COLOR_AZUL(
        id = "color_azul",
        label = "Azul",
        imageResId = null,
        gradientTopColor = Color.parseColor("#1B436E"),
        gradientBottomColor = Color.parseColor("#0D213A"),
        isDark = true,
        overlayColor = Color.TRANSPARENT,
        accentColor = Color.parseColor("#E8C872"),
        primaryTextColor = Color.parseColor("#F4F8FC"),
        secondaryTextColor = Color.parseColor("#CBD9E8"),
        coroCardColor = Color.argb(60, 255, 255, 255)
    ),
    COLOR_OLIVO(
        id = "color_olivo",
        label = "Verde",
        imageResId = null,
        gradientTopColor = Color.parseColor("#2A4D31"),
        gradientBottomColor = Color.parseColor("#152919"),
        isDark = true,
        overlayColor = Color.TRANSPARENT,
        accentColor = Color.parseColor("#E6C875"),
        primaryTextColor = Color.parseColor("#F5F8F3"),
        secondaryTextColor = Color.parseColor("#CFDDC9"),
        coroCardColor = Color.argb(60, 255, 255, 255)
    )
}

data class ShareableSection(
    val label: String,
    val text: String,
    val isCoro: Boolean
)

data class ShareCardContent(
    val badge: String,
    val title: String,
    val subtitle: String = "",
    val sections: List<ShareableSection>,
    val fileSlug: String
)

object ShareImageRenderer {
    const val FOOTER_LEGEND =
        "Himnario Cantar de Cantares - Iglesia del Dios Vivo Columna y Apoyo de la Verdad El Buen Pastor"

    private const val CANVAS_WIDTH = 1080
    private const val HORIZONTAL_PADDING = 76
    private const val MIN_CANVAS_HEIGHT = 1350
    private const val MAX_CANVAS_HEIGHT = 4096

    fun fromCanto(canto: Canto, selectedIndices: Set<Int>? = null): ShareCardContent {
        val chosen = if (selectedIndices.isNullOrEmpty()) {
            canto.letra_completa
        } else {
            canto.letra_completa.filterIndexed { idx, _ -> idx in selectedIndices }
        }
        val sections = (chosen.ifEmpty { canto.letra_completa }).map { st ->
            val label = when {
                st.es_coro -> st.numero_estrofa.ifBlank { "CORO" }
                st.numero_estrofa.all { it.isDigit() } && st.numero_estrofa.isNotEmpty() -> "Estrofa ${st.numero_estrofa}"
                else -> st.numero_estrofa
            }
            ShareableSection(
                label = label,
                text = st.texto,
                isCoro = st.es_coro
            )
        }
        return ShareCardContent(
            badge = "Canto ${canto.displayNumber}",
            title = canto.titulo,
            sections = sections,
            fileSlug = "canto_${canto.displayNumber.replace(" ", "_")}"
        )
    }

    fun fromEstribillo(estribillo: Estribillo): ShareCardContent {
        val paragraphs = estribillo.letra
            .split("\n\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { ShareableSection(label = "", text = it, isCoro = false) }
        return ShareCardContent(
            badge = "Estribillo Oficial ${estribillo.displayNumber}",
            title = HymnSearchEngine.formatDisplayTitle(estribillo.titulo),
            subtitle = estribillo.subtitulo,
            sections = paragraphs,
            fileSlug = "estribillo_oficial_${estribillo.displayNumber.replace(" ", "_")}"
        )
    }

    fun fromCorito(
        corito: com.example.data.model.Corito,
        selectedIndices: Set<Int>? = null
    ): ShareCardContent {
        val sections = if (corito.letra_completa.isNotEmpty()) {
            val chosen = if (selectedIndices.isNullOrEmpty()) {
                corito.letra_completa
            } else {
                corito.letra_completa.filterIndexed { idx, _ -> idx in selectedIndices }
            }
            (chosen.ifEmpty { corito.letra_completa }).map { st ->
                val label = when {
                    st.es_coro -> st.numero_estrofa.ifBlank { "CORO" }
                    st.numero_estrofa.all { it.isDigit() } && st.numero_estrofa.isNotEmpty() -> "Estrofa ${st.numero_estrofa}"
                    else -> st.numero_estrofa
                }
                ShareableSection(
                    label = label,
                    text = st.texto,
                    isCoro = st.es_coro
                )
            }
        } else {
            corito.lyricsPlain
                .split("\n\n")
                .filter { it.isNotBlank() }
                .map { ShareableSection(label = "", text = it, isCoro = false) }
        }
        val badgeText = if (corito.displayNumber.isNotBlank()) "Estribillo ${corito.displayNumber}" else "Estribillo"
        return ShareCardContent(
            badge = badgeText,
            title = corito.titulo,
            subtitle = corito.category,
            sections = sections,
            fileSlug = "estribillo_${corito.docId.replace(" ", "_")}"
        )
    }

    fun renderBitmap(
        context: Context,
        content: ShareCardContent,
        style: ShareBackgroundStyle
    ): Bitmap {
        val serifTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.lora)
        }.getOrNull() ?: Typeface.SERIF

        val sansTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.SANS_SERIF

        val totalChars = content.sections.sumOf { it.text.length }
        val sectionCount = content.sections.size
        val bodyTextSize = when {
            totalChars > 1400 || sectionCount >= 7 -> 30f
            totalChars > 950 || sectionCount >= 5 -> 33f
            totalChars > 550 || sectionCount >= 3 -> 36f
            else -> 40f
        }
        val titleTextSize = if (content.title.length > 36) 44f else 50f

        val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textSize = 26f
            color = if (style.isDark) Color.parseColor("#1D1610") else Color.WHITE
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
            textSize = titleTextSize
            color = style.primaryTextColor
        }

        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sansTypeface, Typeface.ITALIC)
            textSize = 26f
            color = style.secondaryTextColor
        }

        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textSize = 22f
            letterSpacing = 0.08f
            color = style.accentColor
        }

        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = serifTypeface
            textSize = bodyTextSize
            color = style.primaryTextColor
        }

        val coroBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(serifTypeface, Typeface.ITALIC)
            textSize = bodyTextSize
            color = style.primaryTextColor
        }

        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = sansTypeface
            textSize = 21f
            color = style.secondaryTextColor
        }

        val logoWidth = 112
        val logoHeight = 165
        val titleAvailableWidth = CANVAS_WIDTH - (HORIZONTAL_PADDING * 2) - logoWidth - 36
        val contentWidth = CANVAS_WIDTH - (HORIZONTAL_PADDING * 2)

        val titleLayout = buildStaticLayout(content.title, titlePaint, titleAvailableWidth)
        val subtitleLayout = if (content.subtitle.isNotBlank()) {
            buildStaticLayout(content.subtitle, subtitlePaint, titleAvailableWidth)
        } else {
            null
        }
        val footerLayout = buildStaticLayout(
            FOOTER_LEGEND,
            footerPaint,
            contentWidth,
            Layout.Alignment.ALIGN_CENTER
        )

        val badgeTextWidth = badgePaint.measureText(content.badge)
        val badgeHeight = 52
        val headerTextHeight = badgeHeight + 18 + titleLayout.height +
            (subtitleLayout?.let { it.height + 10 } ?: 0)
        val headerBlockHeight = max(headerTextHeight, logoHeight)

        val measuredSections = content.sections.map { sec ->
            val innerPadX = if (sec.isCoro) 28 else 0
            val textW = contentWidth - (innerPadX * 2)
            val paint = if (sec.isCoro) coroBodyPaint else bodyPaint
            val bodyLayout = buildStaticLayout(sec.text, paint, textW)
            val labelHeight = if (sec.label.isNotBlank()) 34 else 0
            val padY = if (sec.isCoro) 22 else 0
            Triple(sec, bodyLayout, labelHeight + bodyLayout.height + padY * 2)
        }

        val sectionGap = 30
        val allSectionsHeight = measuredSections.sumOf { it.third } +
            max(0, measuredSections.size - 1) * sectionGap

        val topMargin = 72
        val dividerGapTop = 34
        val dividerGapBottom = 38
        val footerTopGap = 48
        val bottomMargin = 56
        val footerBlockHeight = footerTopGap + 24 + footerLayout.height + bottomMargin

        val computedHeight = topMargin + headerBlockHeight + dividerGapTop + 3 + dividerGapBottom +
            allSectionsHeight + footerBlockHeight
        val canvasHeight = computedHeight.coerceIn(MIN_CANVAS_HEIGHT, MAX_CANVAS_HEIGHT)

        val bitmap = Bitmap.createBitmap(CANVAS_WIDTH, canvasHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background image or gradient
        drawBackground(context, canvas, canvasHeight, style)

        // 2. Subtle inner border frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = style.accentColor
            alpha = if (style.isDark) 105 else 85
        }
        canvas.drawRoundRect(
            RectF(28f, 28f, (CANVAS_WIDTH - 28).toFloat(), (canvasHeight - 28).toFloat()),
            28f,
            28f,
            framePaint
        )

        // 3. Corner logo (top-right)
        drawCornerLogo(context, canvas, style, logoWidth, logoHeight, topMargin)

        // 4. Header: badge + title
        val leftX = HORIZONTAL_PADDING.toFloat()
        var cursorY = topMargin.toFloat()

        val badgePaintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
        }
        val badgeRect = RectF(
            leftX,
            cursorY,
            leftX + badgeTextWidth + 44f,
            cursorY + badgeHeight
        )
        canvas.drawRoundRect(badgeRect, 14f, 14f, badgePaintBg)
        val badgeTextY = cursorY + (badgeHeight / 2f) - ((badgePaint.descent() + badgePaint.ascent()) / 2f)
        canvas.drawText(content.badge, leftX + 22f, badgeTextY, badgePaint)
        cursorY += badgeHeight + 18f

        canvas.save()
        canvas.translate(leftX, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height

        if (subtitleLayout != null) {
            cursorY += 10f
            canvas.save()
            canvas.translate(leftX, cursorY)
            subtitleLayout.draw(canvas)
            canvas.restore()
        }

        // 5. Divider below header
        var bodyY = (topMargin + headerBlockHeight + dividerGapTop).toFloat()
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            alpha = 140
            strokeWidth = 3f
        }
        canvas.drawLine(leftX, bodyY, (CANVAS_WIDTH - HORIZONTAL_PADDING).toFloat(), bodyY, dividerPaint)
        bodyY += dividerGapBottom

        // Center body vertically if shorter than minimum canvas height
        val availableBodySpace = (canvasHeight - footerBlockHeight) - bodyY
        if (availableBodySpace > allSectionsHeight + 24f) {
            bodyY += (availableBodySpace - allSectionsHeight) / 2.2f
        }

        // 6. Lyrics sections
        measuredSections.forEach { (sec, layout, blockHeight) ->
            if (sec.isCoro) {
                val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = style.coroCardColor
                }
                val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2f
                    color = style.accentColor
                    alpha = 110
                }
                val cardRect = RectF(
                    leftX,
                    bodyY,
                    (CANVAS_WIDTH - HORIZONTAL_PADDING).toFloat(),
                    bodyY + blockHeight
                )
                canvas.drawRoundRect(cardRect, 20f, 20f, cardBg)
                canvas.drawRoundRect(cardRect, 20f, 20f, cardBorder)
            }

            val innerX = leftX + if (sec.isCoro) 28f else 0f
            var innerY = bodyY + if (sec.isCoro) 22f else 0f
            if (sec.label.isNotBlank()) {
                canvas.drawText(sec.label, innerX, innerY + 22f, labelPaint)
                innerY += 34f
            }

            canvas.save()
            canvas.translate(innerX, innerY)
            layout.draw(canvas)
            canvas.restore()

            bodyY += blockHeight + sectionGap
        }

        // 7. Bottom legend requested by user
        val footerDividerY = (canvasHeight - bottomMargin - footerLayout.height - 24).toFloat()
        val softDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = style.accentColor
            alpha = 90
            strokeWidth = 2f
        }
        canvas.drawLine(
            leftX + 80f,
            footerDividerY,
            (CANVAS_WIDTH - HORIZONTAL_PADDING - 80).toFloat(),
            footerDividerY,
            softDividerPaint
        )

        canvas.save()
        canvas.translate(leftX, footerDividerY + 18f)
        footerLayout.draw(canvas)
        canvas.restore()

        return bitmap
    }

    fun saveBitmapAndGetUri(context: Context, bitmap: Bitmap, fileSlug: String): Uri {
        val dir = File(context.cacheDir, "shared_hymns").apply { mkdirs() }
        dir.listFiles()?.forEach { old ->
            if (old.isFile) old.delete()
        }
        val outFile = File(dir, "himnario_ebp_${fileSlug}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
    }

    /**
     * Guarda la imagen generada directamente en el dispositivo sin solicitar permisos de almacenamiento
     * (cumpliendo las políticas de Google Play):
     * - Android 10+ (API 29+): MediaStore en Pictures/Himnario EBP.
     * - Android 7-9 (API 24-28): directorio externo privado Pictures/Himnario EBP + MediaScanner.
     */
    fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        fileSlug: String
    ): Result<Uri> = runCatching {
        val safeSlug = fileSlug
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .ifBlank { "canto" }
        val fileName = "Himnario_EBP_${safeSlug}_${System.currentTimeMillis()}.png"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/Himnario EBP"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("No se pudo crear el archivo en la galería")
            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                        throw IllegalStateException("No se pudo guardar la imagen PNG")
                    }
                } ?: throw IllegalStateException("No se pudo abrir el flujo de salida")

                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
                uri
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        } else {
            val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                ?: context.filesDir
            val albumDir = File(baseDir, "Himnario EBP").apply { mkdirs() }
            val outFile = File(albumDir, fileName)
            FileOutputStream(outFile).use { stream ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) {
                    throw IllegalStateException("No se pudo guardar la imagen PNG")
                }
            }
            runCatching {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf("image/png"),
                    null
                )
            }
            Uri.fromFile(outFile)
        }
    }

    private fun drawBackground(
        context: Context,
        canvas: Canvas,
        canvasHeight: Int,
        style: ShareBackgroundStyle
    ) {
        val bgResId = style.imageResId
        if (bgResId != null) {
            val rawBg = runCatching {
                BitmapFactory.decodeResource(context.resources, bgResId)
            }.getOrNull()
            if (rawBg != null) {
                try {
                    val scale = max(
                        CANVAS_WIDTH.toFloat() / rawBg.width.toFloat(),
                        canvasHeight.toFloat() / rawBg.height.toFloat()
                    )
                    val scaledW = (rawBg.width * scale).roundToInt()
                    val scaledH = (rawBg.height * scale).roundToInt()
                    val left = (CANVAS_WIDTH - scaledW) / 2
                    val top = (canvasHeight - scaledH) / 2
                    val dstRect = Rect(left, top, left + scaledW, top + scaledH)
                    canvas.drawBitmap(rawBg, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))

                    if (style.overlayColor != Color.TRANSPARENT) {
                        canvas.drawRect(
                            0f,
                            0f,
                            CANVAS_WIDTH.toFloat(),
                            canvasHeight.toFloat(),
                            Paint().apply { color = style.overlayColor }
                        )
                    }
                    return
                } finally {
                    if (!rawBg.isRecycled) rawBg.recycle()
                }
            }
        }

        val gradientPaint = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                canvasHeight.toFloat(),
                style.gradientTopColor,
                style.gradientBottomColor,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CANVAS_WIDTH.toFloat(), canvasHeight.toFloat(), gradientPaint)
    }

    private fun drawCornerLogo(
        context: Context,
        canvas: Canvas,
        style: ShareBackgroundStyle,
        logoWidth: Int,
        logoHeight: Int,
        topMargin: Int
    ) {
        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.logo_ebp)
        }.getOrNull() ?: return

        try {
            val logoLeft = CANVAS_WIDTH - HORIZONTAL_PADDING - logoWidth
            val logoTop = topMargin

            if (style.isDark) {
                val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(232, 250, 246, 237)
                }
                val pad = 12f
                canvas.drawRoundRect(
                    RectF(
                        logoLeft - pad,
                        logoTop - pad,
                        (logoLeft + logoWidth) + pad,
                        (logoTop + logoHeight) + pad
                    ),
                    20f,
                    20f,
                    haloPaint
                )
            }

            val dstRect = Rect(logoLeft, logoTop, logoLeft + logoWidth, logoTop + logoHeight)
            canvas.drawBitmap(logoBitmap, null, dstRect, Paint(Paint.FILTER_BITMAP_FLAG))
        } finally {
            if (!logoBitmap.isRecycled) logoBitmap.recycle()
        }
    }

    private fun buildStaticLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): StaticLayout {
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(alignment)
            .setLineSpacing(6f, 1.15f)
            .setIncludePad(false)
            .build()
    }
}
