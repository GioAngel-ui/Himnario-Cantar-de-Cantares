package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.data.model.RemoteAppTheme
import com.example.data.preferences.AppThemePalette
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private val PergaminoLight = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
).withCompleteSurfaceRoles(isDark = false)

private val PergaminoDark = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
).withCompleteSurfaceRoles(isDark = true)

private val AtardecerTemploLight = lightColorScheme(
    primary = TempleLightPrimary,
    onPrimary = Color.White,
    primaryContainer = TempleLightPrimaryContainer,
    onPrimaryContainer = TempleLightOnPrimaryContainer,
    secondary = TempleLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = TempleLightSecondaryContainer,
    onSecondaryContainer = TempleLightOnSecondaryContainer,
    background = TempleLightBg,
    onBackground = Color(0xFF101926),
    surface = TempleLightSurface,
    onSurface = Color(0xFF101926),
    surfaceVariant = TempleLightSurfaceVar,
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerHigh = TempleLightSurfaceVar,
    outline = Color(0xFFB3C2D6),
    outlineVariant = Color(0xFFD5DFEC)
).withCompleteSurfaceRoles(isDark = false)

private val AtardecerTemploDark = darkColorScheme(
    primary = TempleDarkPrimary,
    onPrimary = TempleDarkOnPrimary,
    primaryContainer = TempleDarkPrimaryContainer,
    onPrimaryContainer = TempleDarkOnPrimaryContainer,
    secondary = TempleDarkSecondary,
    onSecondary = TempleDarkOnSecondary,
    secondaryContainer = TempleDarkSecondaryContainer,
    onSecondaryContainer = TempleDarkOnSecondaryContainer,
    background = TempleDarkBg,
    onBackground = Color(0xFFEDF2F9),
    surface = TempleDarkSurface,
    onSurface = Color(0xFFEDF2F9),
    surfaceVariant = TempleDarkSurfaceVar,
    onSurfaceVariant = Color(0xFFA7B7CE),
    surfaceContainerHigh = TempleDarkSurfaceVar,
    outline = Color(0xFF344662),
    outlineVariant = Color(0xFF233148)
).withCompleteSurfaceRoles(isDark = true)

private val AzulLight = lightColorScheme(
    primary = BlueLightPrimary,
    onPrimary = Color.White,
    primaryContainer = BlueLightPrimaryContainer,
    onPrimaryContainer = BlueLightOnPrimaryContainer,
    secondary = BlueLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = BlueLightSecondaryContainer,
    onSecondaryContainer = Color(0xFF2D2000),
    background = BlueLightBg,
    onBackground = Color(0xFF111B26),
    surface = BlueLightSurface,
    onSurface = Color(0xFF111B26),
    surfaceVariant = BlueLightSurfaceVar,
    onSurfaceVariant = Color(0xFF445364),
    surfaceContainerHigh = BlueLightSurfaceVar,
    outline = BlueLightOutline,
    outlineVariant = BlueLightOutlineVar
).withCompleteSurfaceRoles(isDark = false)

private val AzulDark = darkColorScheme(
    primary = BlueDarkPrimary,
    onPrimary = BlueDarkOnPrimary,
    primaryContainer = BlueDarkPrimaryContainer,
    onPrimaryContainer = BlueDarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = BlueDarkBg,
    onBackground = Color(0xFFEAF0F7),
    surface = BlueDarkSurface,
    onSurface = Color(0xFFEAF0F7),
    surfaceVariant = BlueDarkSurfaceVar,
    onSurfaceVariant = Color(0xFFA9B7C9),
    surfaceContainerHigh = BlueDarkSurfaceVar,
    outline = Color(0xFF33435C),
    outlineVariant = Color(0xFF243044)
).withCompleteSurfaceRoles(isDark = true)

private val OlivoLight = lightColorScheme(
    primary = OliveLightPrimary,
    onPrimary = Color.White,
    primaryContainer = OliveLightPrimaryContainer,
    onPrimaryContainer = OliveLightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    background = OliveLightBg,
    onBackground = Color(0xFF141D15),
    surface = OliveLightSurface,
    onSurface = Color(0xFF141D15),
    surfaceVariant = OliveLightSurfaceVar,
    onSurfaceVariant = Color(0xFF49574A),
    surfaceContainerHigh = OliveLightSurfaceVar,
    outline = OliveLightOutline,
    outlineVariant = OliveLightOutlineVar
).withCompleteSurfaceRoles(isDark = false)

private val OlivoDark = darkColorScheme(
    primary = OliveDarkPrimary,
    onPrimary = OliveDarkOnPrimary,
    primaryContainer = OliveDarkPrimaryContainer,
    onPrimaryContainer = OliveDarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = OliveDarkBg,
    onBackground = Color(0xFFEAF2EB),
    surface = OliveDarkSurface,
    onSurface = Color(0xFFEAF2EB),
    surfaceVariant = OliveDarkSurfaceVar,
    onSurfaceVariant = Color(0xFFA7B8A8),
    surfaceContainerHigh = OliveDarkSurfaceVar,
    outline = Color(0xFF344738),
    outlineVariant = Color(0xFF253428)
).withCompleteSurfaceRoles(isDark = true)

private val MarfilLight = lightColorScheme(
    primary = GoldLightPrimary,
    onPrimary = Color.White,
    primaryContainer = GoldLightPrimaryContainer,
    onPrimaryContainer = GoldLightOnPrimaryContainer,
    secondary = GoldLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = GoldLightSecondaryContainer,
    onSecondaryContainer = Color(0xFF3B0E0E),
    background = GoldLightBg,
    onBackground = LightOnBackground,
    surface = GoldLightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = GoldLightSurfaceVar,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerHigh = GoldLightSurfaceVar,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
).withCompleteSurfaceRoles(isDark = false)

private val MarfilDark = darkColorScheme(
    primary = GoldDarkPrimary,
    onPrimary = GoldDarkOnPrimary,
    primaryContainer = GoldDarkPrimaryContainer,
    onPrimaryContainer = GoldDarkOnPrimaryContainer,
    secondary = DarkPrimary,
    onSecondary = DarkOnPrimary,
    secondaryContainer = DarkPrimaryContainer,
    onSecondaryContainer = DarkOnPrimaryContainer,
    background = GoldDarkBg,
    onBackground = DarkOnBackground,
    surface = GoldDarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = GoldDarkSurfaceVar,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerHigh = GoldDarkSurfaceVar,
    outline = Color(0xFF473F2D),
    outlineVariant = Color(0xFF322C1F)
).withCompleteSurfaceRoles(isDark = true)

private val SepiaLight = lightColorScheme(
    primary = SepiaLightPrimary,
    onPrimary = Color.White,
    primaryContainer = SepiaLightPrimaryContainer,
    onPrimaryContainer = SepiaLightOnPrimaryContainer,
    secondary = LightPrimary,
    onSecondary = Color.White,
    secondaryContainer = LightPrimaryContainer,
    onSecondaryContainer = LightOnPrimaryContainer,
    background = SepiaLightBg,
    onBackground = Color(0xFF231910),
    surface = SepiaLightSurface,
    onSurface = Color(0xFF231910),
    surfaceVariant = SepiaLightSurfaceVar,
    onSurfaceVariant = Color(0xFF5D4C3A),
    surfaceContainerHigh = SepiaLightSurfaceVar,
    outline = SepiaLightOutline,
    outlineVariant = SepiaLightOutlineVar
).withCompleteSurfaceRoles(isDark = false)

private val SepiaDark = darkColorScheme(
    primary = SepiaDarkPrimary,
    onPrimary = SepiaDarkOnPrimary,
    primaryContainer = SepiaDarkPrimaryContainer,
    onPrimaryContainer = SepiaDarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = SepiaDarkBg,
    onBackground = Color(0xFFF3EAE0),
    surface = SepiaDarkSurface,
    onSurface = Color(0xFFF3EAE0),
    surfaceVariant = SepiaDarkSurfaceVar,
    onSurfaceVariant = Color(0xFFBBA997),
    surfaceContainerHigh = SepiaDarkSurfaceVar,
    outline = Color(0xFF4A3B2E),
    outlineVariant = Color(0xFF352A20)
).withCompleteSurfaceRoles(isDark = true)

private val EsmeraldaLight = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightPrimaryContainer,
    onPrimaryContainer = EmeraldLightOnPrimaryContainer,
    secondary = EmeraldLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = EmeraldLightSecondaryContainer,
    onSecondaryContainer = Color(0xFF332300),
    background = EmeraldLightBg,
    onBackground = Color(0xFF0E1D19),
    surface = EmeraldLightSurface,
    onSurface = Color(0xFF0E1D19),
    surfaceVariant = EmeraldLightSurfaceVar,
    onSurfaceVariant = Color(0xFF3F5952),
    surfaceContainerHigh = EmeraldLightSurfaceVar,
    outline = Color(0xFFA7C6BD),
    outlineVariant = Color(0xFFCAE0D9)
).withCompleteSurfaceRoles(isDark = false)

private val EsmeraldaDark = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = EmeraldDarkOnPrimary,
    primaryContainer = EmeraldDarkPrimaryContainer,
    onPrimaryContainer = EmeraldDarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = EmeraldDarkBg,
    onBackground = Color(0xFFE7F3F0),
    surface = EmeraldDarkSurface,
    onSurface = Color(0xFFE7F3F0),
    surfaceVariant = EmeraldDarkSurfaceVar,
    onSurfaceVariant = Color(0xFF9EBAB2),
    surfaceContainerHigh = EmeraldDarkSurfaceVar,
    outline = Color(0xFF2C4A43),
    outlineVariant = Color(0xFF1E3630)
).withCompleteSurfaceRoles(isDark = true)

private val PurpuraLight = lightColorScheme(
    primary = RoyalLightPrimary,
    onPrimary = Color.White,
    primaryContainer = RoyalLightPrimaryContainer,
    onPrimaryContainer = RoyalLightOnPrimaryContainer,
    secondary = RoyalLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = RoyalLightSecondaryContainer,
    onSecondaryContainer = Color(0xFF322200),
    background = RoyalLightBg,
    onBackground = Color(0xFF1D1323),
    surface = RoyalLightSurface,
    onSurface = Color(0xFF1D1323),
    surfaceVariant = RoyalLightSurfaceVar,
    onSurfaceVariant = Color(0xFF564761),
    surfaceContainerHigh = RoyalLightSurfaceVar,
    outline = Color(0xFFC3B1CF),
    outlineVariant = Color(0xFFDDD0E6)
).withCompleteSurfaceRoles(isDark = false)

private val PurpuraDark = darkColorScheme(
    primary = RoyalDarkPrimary,
    onPrimary = RoyalDarkOnPrimary,
    primaryContainer = RoyalDarkPrimaryContainer,
    onPrimaryContainer = RoyalDarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = RoyalDarkBg,
    onBackground = Color(0xFFF3ECF7),
    surface = RoyalDarkSurface,
    onSurface = Color(0xFFF3ECF7),
    surfaceVariant = RoyalDarkSurfaceVar,
    onSurfaceVariant = Color(0xFFBAA9C7),
    surfaceContainerHigh = RoyalDarkSurfaceVar,
    outline = Color(0xFF473756),
    outlineVariant = Color(0xFF32263E)
).withCompleteSurfaceRoles(isDark = true)

private val TerracotaLight = lightColorScheme(
    primary = TerracottaLightPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaLightPrimaryContainer,
    onPrimaryContainer = TerracottaLightOnPrimaryContainer,
    secondary = TerracottaLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = TerracottaLightSecondaryContainer,
    onSecondaryContainer = Color(0xFF112C27),
    background = TerracottaLightBg,
    onBackground = Color(0xFF241612),
    surface = TerracottaLightSurface,
    onSurface = Color(0xFF241612),
    surfaceVariant = TerracottaLightSurfaceVar,
    onSurfaceVariant = Color(0xFF644E46),
    surfaceContainerHigh = TerracottaLightSurfaceVar,
    outline = Color(0xFFD0B6AB),
    outlineVariant = Color(0xFFE5D1C8)
).withCompleteSurfaceRoles(isDark = false)

private val TerracotaDark = darkColorScheme(
    primary = TerracottaDarkPrimary,
    onPrimary = TerracottaDarkOnPrimary,
    primaryContainer = TerracottaDarkPrimaryContainer,
    onPrimaryContainer = TerracottaDarkOnPrimaryContainer,
    secondary = EmeraldDarkPrimary,
    onSecondary = EmeraldDarkOnPrimary,
    secondaryContainer = EmeraldDarkPrimaryContainer,
    onSecondaryContainer = EmeraldDarkOnPrimaryContainer,
    background = TerracottaDarkBg,
    onBackground = Color(0xFFF7ECE8),
    surface = TerracottaDarkSurface,
    onSurface = Color(0xFFF7ECE8),
    surfaceVariant = TerracottaDarkSurfaceVar,
    onSurfaceVariant = Color(0xFFC7ADA4),
    surfaceContainerHigh = TerracottaDarkSurfaceVar,
    outline = Color(0xFF543C35),
    outlineVariant = Color(0xFF3B2924)
).withCompleteSurfaceRoles(isDark = true)

private val ObsidianaLight = lightColorScheme(
    primary = SlateLightPrimary,
    onPrimary = Color.White,
    primaryContainer = SlateLightPrimaryContainer,
    onPrimaryContainer = SlateLightOnPrimaryContainer,
    secondary = SlateLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = SlateLightSecondaryContainer,
    onSecondaryContainer = Color(0xFF3A1B08),
    background = SlateLightBg,
    onBackground = Color(0xFF14171A),
    surface = SlateLightSurface,
    onSurface = Color(0xFF14171A),
    surfaceVariant = SlateLightSurfaceVar,
    onSurfaceVariant = Color(0xFF525A63),
    surfaceContainerHigh = SlateLightSurfaceVar,
    outline = Color(0xFFBCC3CA),
    outlineVariant = Color(0xFFD6DCE1)
).withCompleteSurfaceRoles(isDark = false)

private val ObsidianaDark = darkColorScheme(
    primary = SlateDarkPrimary,
    onPrimary = SlateDarkOnPrimary,
    primaryContainer = SlateDarkPrimaryContainer,
    onPrimaryContainer = SlateDarkOnPrimaryContainer,
    secondary = SlateDarkSecondary,
    onSecondary = SlateDarkOnSecondary,
    secondaryContainer = SlateDarkSecondaryContainer,
    onSecondaryContainer = SlateDarkOnSecondaryContainer,
    background = SlateDarkBg,
    onBackground = Color(0xFFF0F2F5),
    surface = SlateDarkSurface,
    onSurface = Color(0xFFF0F2F5),
    surfaceVariant = SlateDarkSurfaceVar,
    onSurfaceVariant = Color(0xFFA7B0BA),
    surfaceContainerHigh = SlateDarkSurfaceVar,
    outline = Color(0xFF383F47),
    outlineVariant = Color(0xFF272C33)
).withCompleteSurfaceRoles(isDark = true)

fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val parsed = clean.toLongOrNull(16) ?: return null
    val argb = if (clean.length == 6) (0xFF000000L or parsed) else parsed
    return Color(argb.toInt())
}

private fun blendColors(base: Color, overlay: Color, ratio: Float): Color {
    val inv = 1f - ratio
    return Color(
        red = (base.red * inv + overlay.red * ratio).coerceIn(0f, 1f),
        green = (base.green * inv + overlay.green * ratio).coerceIn(0f, 1f),
        blue = (base.blue * inv + overlay.blue * ratio).coerceIn(0f, 1f),
        alpha = 1f
    )
}

internal fun relativeLuminance(color: Color): Float {
    fun linearize(channel: Float): Float =
        if (channel <= 0.03928f) channel / 12.92f else ((channel + 0.055f) / 1.055f).pow(2.4f)
    return 0.2126f * linearize(color.red) +
        0.7152f * linearize(color.green) +
        0.0722f * linearize(color.blue)
}

internal fun contrastRatio(foreground: Color, background: Color): Float {
    val l1 = relativeLuminance(foreground)
    val l2 = relativeLuminance(background)
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

internal fun bestOnColor(
    background: Color,
    darkCandidate: Color = Color(0xFF141210),
    lightCandidate: Color = Color(0xFFFAF8F5)
): Color {
    return if (contrastRatio(darkCandidate, background) >= contrastRatio(lightCandidate, background)) {
        darkCandidate
    } else {
        lightCandidate
    }
}

internal fun ensureReadableAccent(
    accent: Color,
    againstBg: Color,
    isDark: Boolean,
    minRatio: Float = 4.5f
): Color {
    var candidate = accent
    val target = if (isDark) Color(0xFFFAF8F5) else Color(0xFF14110E)
    var step = 0
    while (contrastRatio(candidate, againstBg) < minRatio && step < 12) {
        candidate = blendColors(candidate, target, 0.14f)
        step++
    }
    return candidate
}

private fun ColorScheme.withCompleteSurfaceRoles(isDark: Boolean): ColorScheme {
    val lowest = if (isDark) blendColors(background, Color.Black, 0.28f) else blendColors(background, Color.White, 0.45f)
    val low = blendColors(background, surface, 0.55f)
    val mid = surface
    val high = blendColors(surface, surfaceVariant, 0.55f)
    val highest = surfaceVariant
    val invSurface = if (isDark) Color(0xFFF2EDE6) else Color(0xFF211F1C)
    val invOnSurface = if (isDark) Color(0xFF1C1A17) else Color(0xFFF6F1EA)
    return copy(
        surfaceTint = primary,
        surfaceContainerLowest = lowest,
        surfaceContainerLow = low,
        surfaceContainer = mid,
        surfaceContainerHigh = high,
        surfaceContainerHighest = highest,
        surfaceDim = if (isDark) background else surfaceVariant,
        surfaceBright = if (isDark) highest else lowest,
        inverseSurface = invSurface,
        inverseOnSurface = invOnSurface,
        inversePrimary = if (isDark) {
            blendColors(primary, Color.Black, 0.36f)
        } else {
            blendColors(primary, Color.White, 0.42f)
        },
        error = if (isDark) Color(0xFFFFB4AB) else Color(0xFFBA1A1A),
        onError = if (isDark) Color(0xFF690005) else Color(0xFFFFFFFF),
        errorContainer = if (isDark) Color(0xFF93000A) else Color(0xFFFFDAD6),
        onErrorContainer = if (isDark) Color(0xFFFFDAD6) else Color(0xFF410002)
    )
}

fun colorSchemeFromRemoteTheme(
    remoteTheme: RemoteAppTheme,
    darkTheme: Boolean
): ColorScheme {
    val baseScheme = when {
        darkTheme -> PergaminoDark
        remoteTheme.surfaceMode.equals("warm", ignoreCase = true) -> SepiaLight
        remoteTheme.surfaceMode.equals("dark", ignoreCase = true) -> PergaminoDark
        else -> PergaminoLight
    }
    val effectiveDark = darkTheme || remoteTheme.surfaceMode.equals("dark", ignoreCase = true)
    val rawPrimary = parseHexColorOrNull(remoteTheme.primaryColor) ?: baseScheme.primary
    val rawAccent = parseHexColorOrNull(remoteTheme.accentColor) ?: baseScheme.secondary

    return if (effectiveDark) {
        val darkPrimary = ensureReadableAccent(
            accent = if (relativeLuminance(rawPrimary) < 0.22f) {
                blendColors(rawPrimary, Color.White, 0.40f)
            } else {
                rawPrimary
            },
            againstBg = baseScheme.surface,
            isDark = true
        )
        val darkSecondary = ensureReadableAccent(
            accent = if (relativeLuminance(rawAccent) < 0.22f) {
                blendColors(rawAccent, Color.White, 0.36f)
            } else {
                rawAccent
            },
            againstBg = baseScheme.surface,
            isDark = true
        )
        val pContainer = blendColors(baseScheme.surface, rawPrimary, 0.30f).let { c ->
            if (relativeLuminance(c) > 0.26f) blendColors(c, baseScheme.background, 0.45f) else c
        }
        val sContainer = blendColors(baseScheme.surface, rawAccent, 0.26f).let { c ->
            if (relativeLuminance(c) > 0.26f) blendColors(c, baseScheme.background, 0.45f) else c
        }
        baseScheme.copy(
            primary = darkPrimary,
            onPrimary = bestOnColor(darkPrimary, Color(0xFF1A1410), Color.White),
            primaryContainer = pContainer,
            onPrimaryContainer = bestOnColor(pContainer, Color(0xFF1A1410), Color(0xFFF7F2EC)),
            secondary = darkSecondary,
            onSecondary = bestOnColor(darkSecondary, Color(0xFF1A1410), Color.White),
            secondaryContainer = sContainer,
            onSecondaryContainer = bestOnColor(sContainer, Color(0xFF1A1410), Color(0xFFF7F2EC))
        ).withCompleteSurfaceRoles(isDark = true)
    } else {
        val lightPrimary = ensureReadableAccent(
            accent = rawPrimary,
            againstBg = baseScheme.surface,
            isDark = false
        )
        val lightSecondary = ensureReadableAccent(
            accent = rawAccent,
            againstBg = baseScheme.surface,
            isDark = false
        )
        val pContainer = blendColors(baseScheme.background, lightPrimary, 0.14f)
        val sContainer = blendColors(baseScheme.background, lightSecondary, 0.15f)
        val onPContainer = bestOnColor(
            pContainer,
            darkCandidate = blendColors(lightPrimary, Color(0xFF120D0A), 0.52f),
            lightCandidate = Color.White
        )
        val onSContainer = bestOnColor(
            sContainer,
            darkCandidate = blendColors(lightSecondary, Color(0xFF120D0A), 0.52f),
            lightCandidate = Color.White
        )
        baseScheme.copy(
            primary = lightPrimary,
            onPrimary = bestOnColor(lightPrimary, Color(0xFF1A1410), Color.White),
            primaryContainer = pContainer,
            onPrimaryContainer = onPContainer,
            secondary = lightSecondary,
            onSecondary = bestOnColor(lightSecondary, Color(0xFF1A1410), Color.White),
            secondaryContainer = sContainer,
            onSecondaryContainer = onSContainer
        ).withCompleteSurfaceRoles(isDark = false)
    }
}

fun colorSchemeForPalette(palette: AppThemePalette, darkTheme: Boolean): ColorScheme {
    return when (palette) {
        AppThemePalette.ATARDECER_TEMPLO -> if (darkTheme) AtardecerTemploDark else AtardecerTemploLight
        AppThemePalette.PERGAMINO -> if (darkTheme) PergaminoDark else PergaminoLight
        AppThemePalette.AZUL_NOCHE -> if (darkTheme) AzulDark else AzulLight
        AppThemePalette.OLIVO_PAZ -> if (darkTheme) OlivoDark else OlivoLight
        AppThemePalette.MARFIL_DORADO -> if (darkTheme) MarfilDark else MarfilLight
        AppThemePalette.SEPIA_ANTIGUO -> if (darkTheme) SepiaDark else SepiaLight
        AppThemePalette.ESMERALDA -> if (darkTheme) EsmeraldaDark else EsmeraldaLight
        AppThemePalette.PURPURA_REAL -> if (darkTheme) PurpuraDark else PurpuraLight
        AppThemePalette.TERRACOTA -> if (darkTheme) TerracotaDark else TerracotaLight
        AppThemePalette.OBSIDIANA_COBRE -> if (darkTheme) ObsidianaDark else ObsidianaLight
    }
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = remember { tween<Color>(durationMillis = 220) }
    val primary by animateColorAsState(target.primary, spec, label = "primary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "onPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "secondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "onSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "secondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "onSecondaryContainer")
    val background by animateColorAsState(target.background, spec, label = "background")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "onBackground")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "onSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "surfaceVariant")
    val onSurfaceVariant by animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant")
    val surfaceContainerLowest by animateColorAsState(target.surfaceContainerLowest, spec, label = "surfaceContainerLowest")
    val surfaceContainerLow by animateColorAsState(target.surfaceContainerLow, spec, label = "surfaceContainerLow")
    val surfaceContainer by animateColorAsState(target.surfaceContainer, spec, label = "surfaceContainer")
    val surfaceContainerHigh by animateColorAsState(target.surfaceContainerHigh, spec, label = "surfaceContainerHigh")
    val surfaceContainerHighest by animateColorAsState(target.surfaceContainerHighest, spec, label = "surfaceContainerHighest")
    val outline by animateColorAsState(target.outline, spec, label = "outline")
    val outlineVariant by animateColorAsState(target.outlineVariant, spec, label = "outlineVariant")

    return target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant
    )
}

@Composable
fun HimnarioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.ATARDECER_TEMPLO,
    remoteTheme: RemoteAppTheme? = null,
    useRemoteTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val targetScheme = remember(useRemoteTheme, remoteTheme, palette, darkTheme) {
        if (useRemoteTheme && remoteTheme != null) {
            colorSchemeFromRemoteTheme(remoteTheme, darkTheme)
        } else {
            colorSchemeForPalette(palette, darkTheme)
        }
    }
    val animatedScheme = animateColorScheme(targetScheme)

    MaterialTheme(
        colorScheme = animatedScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalContentColor provides animatedScheme.onBackground,
            content = content
        )
    }
}
