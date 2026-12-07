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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Canto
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

    val cardContent = remember(canto, estribillo, selectedStanzaIndices) {
        when {
            canto != null -> ShareImageRenderer.fromCanto(canto, selectedStanzaIndices.ifEmpty { null })
            estribillo != null -> ShareImageRenderer.fromEstribillo(estribillo)
            else -> null
        }
    }

    val shareText = remember(canto, estribillo) {
        when {
            canto != null -> HimnarioViewModel.formatShareText(canto)
            estribillo != null -> HimnarioViewModel.formatEstribilloShareText(estribillo)
            else -> ""
        }
    }

    LaunchedEffect(cardContent, selectedStyle, formatTab) {
        if (formatTab == ShareFormatTab.IMAGE && cardContent != null) {
            isRendering = true
            val rendered = withContext(Dispatchers.Default) {
                ShareImageRenderer.renderBitmap(context, cardContent, selectedStyle)
            }
            previewBitmap = rendered
            isRendering = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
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
            Text(
                text = "Compartir ${if (canto != null) "Canto ${canto.numero}" else "Estribillo ${estribillo?.numero ?: ""}"}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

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
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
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
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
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

                // Stanza filter for Cantos (optional: full hymn vs specific stanzas)
                if (canto != null && canto.letra_completa.size > 1) {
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
                            label = { Text("Todo el canto") }
                        )
                        canto.letra_completa.forEachIndexed { idx, st ->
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
                                label = { Text(label) }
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
                                val uri = withContext(Dispatchers.IO) {
                                    val bmp = previewBitmap ?: ShareImageRenderer.renderBitmap(
                                        context,
                                        content,
                                        selectedStyle
                                    )
                                    ShareImageRenderer.saveBitmapAndGetUri(context, bmp, content.fileSlug)
                                }
                                launchImageShareIntent(context, uri, content.title, preferWhatsApp = false)
                                onDismiss()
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
                                val uri = withContext(Dispatchers.IO) {
                                    val bmp = previewBitmap ?: ShareImageRenderer.renderBitmap(
                                        context,
                                        content,
                                        selectedStyle
                                    )
                                    ShareImageRenderer.saveBitmapAndGetUri(context, bmp, content.fileSlug)
                                }
                                launchImageShareIntent(context, uri, content.title, preferWhatsApp = true)
                                onDismiss()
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
                                preferWhatsApp = preferWhatsApp || true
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
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setPackage("com.whatsapp")
        }
        if (waIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(waIntent)
            return
        }
    }
    val genericIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_STREAM, imageUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(genericIntent, context.getString(R.string.share_hymn)))
}

private fun launchTextShareIntent(
    context: Context,
    subject: String,
    shareText: String,
    preferWhatsApp: Boolean
) {
    if (preferWhatsApp) {
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            setPackage("com.whatsapp")
        }
        if (waIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(waIntent)
            return
        }
    }
    val genericIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(genericIntent, context.getString(R.string.share_hymn)))
}
