package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.LyricsTextAlignment

fun LyricsTextAlignment.toComposeTextAlign(): TextAlign = when (this) {
    LyricsTextAlignment.START -> TextAlign.Start
    LyricsTextAlignment.CENTER -> TextAlign.Center
    LyricsTextAlignment.END -> TextAlign.End
}

fun LyricsTextAlignment.toHorizontalAlignment(): Alignment.Horizontal = when (this) {
    LyricsTextAlignment.START -> Alignment.Start
    LyricsTextAlignment.CENTER -> Alignment.CenterHorizontally
    LyricsTextAlignment.END -> Alignment.End
}

fun LyricsTextAlignment.toHorizontalArrangement(): Arrangement.Horizontal = when (this) {
    LyricsTextAlignment.START -> Arrangement.Start
    LyricsTextAlignment.CENTER -> Arrangement.Center
    LyricsTextAlignment.END -> Arrangement.End
}

fun LyricsTextAlignment.alignmentIcon(): ImageVector = when (this) {
    LyricsTextAlignment.START -> Icons.AutoMirrored.Filled.FormatAlignLeft
    LyricsTextAlignment.CENTER -> Icons.Filled.FormatAlignCenter
    LyricsTextAlignment.END -> Icons.AutoMirrored.Filled.FormatAlignRight
}

@Composable
fun LyricsTextAlignment.contentDescriptionRes(): String = when (this) {
    LyricsTextAlignment.START -> stringResource(R.string.align_left)
    LyricsTextAlignment.CENTER -> stringResource(R.string.align_center)
    LyricsTextAlignment.END -> stringResource(R.string.align_right)
}

/**
 * Barra inferior unificada para pantallas de lectura (Himnos, Estribillos Oficiales y Estribillos).
 * Incluye control de tamaño de letra, selector desplegable de alineación (Izquierda / Centrado / Derecha),
 * modo pantalla completa y botón de compartir con objetivos táctiles ≥ 48 dp.
 */
@Composable
fun ReadingBottomControlsBar(
    fontSizeSp: Float,
    lyricsAlignment: LyricsTextAlignment,
    onAdjustFontSize: (Float) -> Unit,
    onSelectLyricsAlignment: (LyricsTextAlignment) -> Unit,
    onEnterFullscreen: () -> Unit,
    onShare: () -> Unit,
    fontDecreaseTestTag: String? = null,
    fontIncreaseTestTag: String? = null,
    alignmentButtonTestTag: String = "reading_alignment_button",
    fullscreenTestTag: String = "reading_fullscreen_button",
    shareTestTag: String = "share_whatsapp_button",
    modifier: Modifier = Modifier
) {
    var alignmentPickerExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Panel flotante limpio con las 3 opciones de alineación explícitas
        AnimatedVisibility(
            visible = alignmentPickerExpanded,
            enter = fadeIn() + expandVertically(expandFrom = Alignment.Bottom),
            exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Bottom)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp,
                tonalElevation = 4.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .widthIn(max = 360.dp)
                    .testTag("alignment_picker_popover")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LyricsTextAlignment.entries.forEach { option ->
                        val selected = option == lyricsAlignment
                        Surface(
                            onClick = {
                                onSelectLyricsAlignment(option)
                                alignmentPickerExpanded = false
                            },
                            shape = RoundedCornerShape(13.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("reading_align_${option.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = option.alignmentIcon(),
                                    contentDescription = option.contentDescriptionRes(),
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            tonalElevation = 4.dp,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                )
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tamaño de letra (- | 20 | +)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onAdjustFontSize(-2f) },
                                enabled = fontSizeSp > 14f,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .then(if (fontDecreaseTestTag != null) Modifier.testTag(fontDecreaseTestTag) else Modifier)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = stringResource(R.string.font_decrease),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = "${fontSizeSp.toInt()}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            IconButton(
                                onClick = { onAdjustFontSize(2f) },
                                enabled = fontSizeSp < 38f,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .then(if (fontIncreaseTestTag != null) Modifier.testTag(fontIncreaseTestTag) else Modifier)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.font_increase),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Botón de alineación (muestra el icono activo y abre selector de 3 opciones)
                        Surface(
                            onClick = { alignmentPickerExpanded = !alignmentPickerExpanded },
                            shape = RoundedCornerShape(14.dp),
                            color = if (alignmentPickerExpanded) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (alignmentPickerExpanded) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            border = BorderStroke(
                                width = if (alignmentPickerExpanded) 1.5.dp else 1.dp,
                                color = if (alignmentPickerExpanded) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(alignmentButtonTestTag)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = lyricsAlignment.alignmentIcon(),
                                    contentDescription = stringResource(R.string.align_options_toggle),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Botón de pantalla completa
                        Surface(
                            onClick = {
                                alignmentPickerExpanded = false
                                onEnterFullscreen()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(fullscreenTestTag)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fullscreen,
                                    contentDescription = stringResource(R.string.fullscreen_enter),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Botón de compartir
                        Button(
                            onClick = {
                                alignmentPickerExpanded = false
                                onShare()
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(shareTestTag),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Compartir",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
