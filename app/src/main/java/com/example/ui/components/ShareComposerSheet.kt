package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Canto
import com.example.data.model.Corito
import com.example.data.model.Estribillo
import com.example.ui.share.ShareBackgroundStyle
import com.example.ui.share.ShareImageRenderer
import com.example.ui.viewmodel.HimnarioViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ShareFormatTab {
    IMAGE,
    TEXT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareComposerSheet(
    canto: Canto? = null,
    estribillo: Estribillo? = null,
    corito: Corito? = null,
    preferWhatsApp: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var formatTab by remember { mutableStateOf(ShareFormatTab.IMAGE) }
    var selectedStyle by remember { mutableStateOf(ShareBackgroundStyle.IMG_CIELO) }
    var selectedStanzaIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRendering by remember { mutableStateOf(false) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadStatusMessage by remember { mutableStateOf<String?>(null) }
    var downloadIsError by remember { mutableStateOf(false) }

    val cardContent = remember(canto, estribillo, corito, selectedStanzaIndices) {
        when {
            canto != null -> ShareImageRenderer.fromCanto(canto, selectedStanzaIndices.ifEmpty { null })
            estribillo != null -> ShareImageRenderer.fromEstribillo(estribillo)
            corito != null -> ShareImageRenderer.fromCorito(corito, selectedStanzaIndices.ifEmpty { null })
            else -> null
        }
    }

    val shareText = remember(canto, estribillo, corito) {
        when {
            canto != null -> HimnarioViewModel.formatShareText(canto)
            estribillo != null -> HimnarioViewModel.formatEstribilloShareText(estribillo)
            corito != null -> HimnarioViewModel.formatCoritoShareText(corito)
            else -> ""
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            previewBitmap = null
        }
    }

    LaunchedEffect(cardContent, selectedStyle, formatTab) {
        downloadStatusMessage = null
        downloadIsError = false
        if (formatTab == ShareFormatTab.IMAGE && cardContent != null) {
            isRendering = true
            val rendered = withContext(Dispatchers.Default) {
                runCatching {
                    ShareImageRenderer.renderBitmap(context, cardContent, selectedStyle)
                }.getOrNull()
            }
            previewBitmap = rendered
            isRendering = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val headerSubject = when {
                canto != null -> "Canto ${canto.displayNumber}"
                estribillo != null -> "Estribillo Oficial ${estribillo.displayNumber}"
                corito != null -> if (corito.displayNumber.isNotBlank()) "Estribillo ${corito.displayNumber}" else "Estribillo"
                else -> "Canto"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("share_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "Compartir $headerSubject",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            // Format Switch: Imagen vs Texto
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = formatTab == ShareFormatTab.IMAGE,
                    onClick = { formatTab = ShareFormatTab.IMAGE },
                    label = { Text("Como imagen") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_tab_image"),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                FilterChip(
                    selected = formatTab == ShareFormatTab.TEXT,
                    onClick = { formatTab = ShareFormatTab.TEXT },
                    label = { Text("Como texto") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_tab_text"),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }

            if (formatTab == ShareFormatTab.IMAGE) {
                // Background picker: Images + Colors
                Text(
                    text = "Elige un fondo (imagen o color):",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ShareBackgroundStyle.entries.forEach { style ->
                        val isSelected = style == selectedStyle
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedStyle = style }
                                .padding(4.dp)
                                .testTag("share_bg_${style.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (style.imageResId != null) {
                                    Image(
                                        painter = painterResource(id = style.imageResId),
                                        contentDescription = style.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize()
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color(style.gradientTopColor),
                                                        Color(style.gradientBottomColor)
                                                    )
                                                )
                                            )
                                    )
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(
                                                MaterialTheme.colorScheme.primary,
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                // Stanza filter for Cantos & Coritos (optional: full song vs specific stanzas)
                val stanzaList = canto?.letra_completa ?: corito?.letra_completa.orEmpty()
                if (stanzaList.size > 1) {
                    Text(
                        text = "Estrofas a incluir:",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedStanzaIndices.isEmpty(),
                            onClick = { selectedStanzaIndices = emptySet() },
                            label = { Text("Todo el canto") },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                        stanzaList.forEachIndexed { idx, st ->
                            val label = if (st.es_coro) "Coro" else "Est. ${st.numero_estrofa}"
                            val chosen = idx in selectedStanzaIndices
                            FilterChip(
                                selected = chosen,
                                onClick = {
                                    selectedStanzaIndices = if (chosen) {
                                        selectedStanzaIndices - idx
                                    } else {
                                        selectedStanzaIndices + idx
                                    }
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    labelColor = MaterialTheme.colorScheme.onSurface,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }

                // Live Preview
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 330.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null && !isRendering) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Vista previa de imagen para compartir",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 310.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            CircularProgressIndicator(
                                modifier = Modifier.size(32.dp),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Share Image Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val content = cardContent ?: return@OutlinedButton
                            scope.launch {
                                val uriResult = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val bmp = previewBitmap ?: ShareImageRenderer.renderBitmap(
                                            context,
                                            content,
                                            selectedStyle
                                        )
                                        ShareImageRenderer.saveBitmapAndGetUri(context, bmp, content.fileSlug)
                                    }
                                }
                                uriResult.onSuccess { uri ->
                                    launchImageShareIntent(context, uri, content.title, preferWhatsApp = false)
                                    onDismiss()
                                }.onFailure {
                                    downloadIsError = true
                                    downloadStatusMessage = "No se pudo preparar la imagen para compartir."
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("share_image_generic_button"),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Otras apps", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = {
                            val content = cardContent ?: return@Button
                            scope.launch {
                                val uriResult = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val bmp = previewBitmap ?: ShareImageRenderer.renderBitmap(
                                            context,
                                            content,
                                            selectedStyle
                                        )
                                        ShareImageRenderer.saveBitmapAndGetUri(context, bmp, content.fileSlug)
                                    }
                                }
                                uriResult.onSuccess { uri ->
                                    launchImageShareIntent(context, uri, content.title, preferWhatsApp = true)
                                    onDismiss()
                                }.onFailure {
                                    downloadIsError = true
                                    downloadStatusMessage = "No se pudo preparar la imagen para WhatsApp."
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("share_image_whatsapp_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // Descargar imagen directamente al dispositivo (sin permisos extra)
                FilledTonalButton(
                    onClick = {
                        val content = cardContent ?: return@FilledTonalButton
                        if (isDownloading) return@FilledTonalButton
                        scope.launch {
                            isDownloading = true
                            downloadStatusMessage = null
                            downloadIsError = false
                            val result = withContext(Dispatchers.IO) {
                                val bmp = previewBitmap ?: ShareImageRenderer.renderBitmap(
                                    context,
                                    content,
                                    selectedStyle
                                )
                                ShareImageRenderer.saveBitmapToGallery(context, bmp, content.fileSlug)
                            }
                            isDownloading = false
                            if (result.isSuccess) {
                                downloadIsError = false
                                downloadStatusMessage = "Imagen guardada en tu galería (Imágenes / Himnario EBP)"
                            } else {
                                downloadIsError = true
                                downloadStatusMessage = "No se pudo guardar la imagen. Intenta de nuevo."
                            }
                        }
                    },
                    enabled = !isRendering && !isDownloading && cardContent != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("share_image_download_button"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp)
                ) {
                    if (isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Guardando imagen…", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        Icon(
                            imageVector = if (downloadStatusMessage != null && !downloadIsError) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.Download
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (downloadStatusMessage != null && !downloadIsError) {
                                "Guardada en el dispositivo"
                            } else {
                                "Descargar en el dispositivo"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (downloadStatusMessage != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_image_download_status"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (downloadIsError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (downloadIsError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    ) {
                        Text(
                            text = downloadStatusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (downloadIsError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            } else {
                // Text preview & send
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = shareText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            launchTextShareIntent(
                                context,
                                cardContent?.title ?: context.getString(R.string.app_name),
                                shareText,
                                preferWhatsApp = false
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("share_text_generic_button"),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp)
                    ) {
                        Text("Otras apps")
                    }

                    Button(
                        onClick = {
                            launchTextShareIntent(
                                context,
                                cardContent?.title ?: context.getString(R.string.app_name),
                                shareText,
                                preferWhatsApp = true
                            )
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("share_text_whatsapp_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 10.dp)
                    ) {
                        Text("WhatsApp")
                    }
                }
            }
        }
    }
}

private fun launchImageShareIntent(
    context: Context,
    imageUri: Uri,
    title: String,
    preferWhatsApp: Boolean
) {
    if (preferWhatsApp) {
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, imageUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                setPackage(pkg)
            }
            if (waIntent.resolveActivity(context.packageManager) != null) {
                if (runCatching { context.startActivity(waIntent) }.isSuccess) return
            }
        }
    }
    val genericIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_STREAM, imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        context.startActivity(Intent.createChooser(genericIntent, context.getString(R.string.share_hymn)))
    }
}

private fun launchTextShareIntent(
    context: Context,
    subject: String,
    shareText: String,
    preferWhatsApp: Boolean
) {
    if (preferWhatsApp) {
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
                setPackage(pkg)
            }
            if (waIntent.resolveActivity(context.packageManager) != null) {
                if (runCatching { context.startActivity(waIntent) }.isSuccess) return
            }
        }
    }
    val genericIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    runCatching {
        context.startActivity(Intent.createChooser(genericIntent, context.getString(R.string.share_hymn)))
    }
}
