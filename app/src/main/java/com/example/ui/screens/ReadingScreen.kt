package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.Canto
import com.example.data.model.Estrofa
import com.example.data.preferences.ReadingPreferences
import com.example.data.preferences.ThemeMode
import com.example.search.HymnSearchEngine
import com.example.ui.theme.FavoriteStarGold
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.SearchHighlightBg
import com.example.ui.theme.SearchHighlightText
import com.example.ui.viewmodel.HimnarioViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingScreen(
    canto: Canto?,
    preferences: ReadingPreferences,
    highlightQuery: String,
    highlightTerms: Set<String>,
    onBack: () -> Unit,
    onToggleFavorite: (Canto) -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleTheme: (Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val isDark = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    // Tap reading area to toggle distraction-free immersive controls
    var controlsVisible by remember { mutableStateOf(true) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (canto == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return@BoxWithConstraints
        }

        val displayTitle = remember(canto.titulo) {
            HymnSearchEngine.formatDisplayTitle(canto.titulo)
        }
        val highlightedTitle = remember(displayTitle, highlightQuery, highlightTerms) {
            HymnSearchEngine.highlightText(
                rawText = displayTitle,
                query = highlightQuery,
                highlightTerms = highlightTerms,
                highlightBg = SearchHighlightBg,
                highlightTextColor = SearchHighlightText
            )
        }

        // Main Reading Area (always high contrast, generous spacing, zero distractions)
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    controlsVisible = !controlsVisible
                },
            contentPadding = PaddingValues(
                start = 22.dp,
                end = 22.dp,
                top = 96.dp,
                bottom = 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Canto ${canto.numero}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        if (canto.veces_usado > 0) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Cantado ${canto.veces_usado} ${if (canto.veces_usado == 1) "vez" else "veces"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = highlightedTitle,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = (preferences.fontSizeSp + 6f).coerceAtMost(40f).sp,
                            lineHeight = ((preferences.fontSizeSp + 6f).coerceAtMost(40f) * 1.22f).sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (canto.tags.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            canto.tags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = tag.replaceFirstChar { it.uppercaseChar() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            items(
                items = canto.letra_completa.withIndex().toList(),
                key = { (idx, est) -> "${idx}_${est.numero_estrofa}" }
            ) { (_, estrofa) ->
                StanzaBlock(
                    estrofa = estrofa,
                    fontSizeSp = preferences.fontSizeSp,
                    highlightQuery = highlightQuery,
                    highlightTerms = highlightTerms
                )
            }
        }

        // Top Bar
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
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
                            .testTag("reading_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }

                    Text(
                        text = "#${canto.numero} · $displayTitle",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(
                        onClick = { onToggleTheme(isDark) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reading_theme_button")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (isDark) {
                                stringResource(R.string.reading_mode_light)
                            } else {
                                stringResource(R.string.reading_mode_dark)
                            }
                        )
                    }

                    IconButton(
                        onClick = { onToggleFavorite(canto) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reading_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (canto.favoritos) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (canto.favoritos) {
                                stringResource(R.string.favorite_remove)
                            } else {
                                stringResource(R.string.favorite_add)
                            },
                            tint = if (canto.favoritos) FavoriteStarGold else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { shareCanto(context, canto, preferWhatsApp = false) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reading_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.share_hymn)
                        )
                    }
                }
            }
        }

        // Bottom Controls Bar: - / + Font Size & WhatsApp Share
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 4.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Font size - / + controls
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onAdjustFontSize(-2f) },
                                enabled = preferences.fontSizeSp > 14f,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("font_decrease_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = stringResource(R.string.font_decrease)
                                )
                            }
                            Text(
                                text = "${preferences.fontSizeSp.toInt()} sp",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = { onAdjustFontSize(2f) },
                                enabled = preferences.fontSizeSp < 38f,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("font_increase_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.font_increase)
                                )
                            }
                        }
                    }

                    // Share via WhatsApp button
                    Button(
                        onClick = { shareCanto(context, canto, preferWhatsApp = true) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("share_whatsapp_button"),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "WhatsApp",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StanzaBlock(
    estrofa: Estrofa,
    fontSizeSp: Float,
    highlightQuery: String,
    highlightTerms: Set<String>
) {
    val highlightedBody = remember(estrofa.texto, highlightQuery, highlightTerms) {
        HymnSearchEngine.highlightText(
            rawText = estrofa.texto,
            query = highlightQuery,
            highlightTerms = highlightTerms,
            highlightBg = SearchHighlightBg,
            highlightTextColor = SearchHighlightText
        )
    }

    if (estrofa.es_coro) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                Text(
                    text = stringResource(R.string.coro_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    letterSpacing = 1.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = highlightedBody,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = LoraFontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.48f).sp,
                        fontStyle = FontStyle.Italic
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = "Estrofa ${estrofa.numero_estrofa}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = highlightedBody,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = LoraFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.48f).sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

private fun shareCanto(context: Context, canto: Canto, preferWhatsApp: Boolean) {
    val shareText = HimnarioViewModel.formatShareText(canto)
    if (preferWhatsApp) {
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            setPackage("com.whatsapp")
        }
        val canOpenWa = waIntent.resolveActivity(context.packageManager) != null
        if (canOpenWa) {
            context.startActivity(waIntent)
            return
        }
    }
    val genericIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "${canto.numero} - ${HymnSearchEngine.formatDisplayTitle(canto.titulo)}")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(genericIntent, context.getString(R.string.share_hymn)))
}
