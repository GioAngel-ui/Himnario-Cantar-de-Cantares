package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.data.preferences.AppThemePalette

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
)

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
)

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
)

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
)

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
)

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
)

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
)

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
)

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
)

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
)

fun colorSchemeForPalette(palette: AppThemePalette, darkTheme: Boolean): ColorScheme {
    return when (palette) {
        AppThemePalette.PERGAMINO -> if (darkTheme) PergaminoDark else PergaminoLight
        AppThemePalette.AZUL_NOCHE -> if (darkTheme) AzulDark else AzulLight
        AppThemePalette.OLIVO_PAZ -> if (darkTheme) OlivoDark else OlivoLight
        AppThemePalette.MARFIL_DORADO -> if (darkTheme) MarfilDark else MarfilLight
        AppThemePalette.SEPIA_ANTIGUO -> if (darkTheme) SepiaDark else SepiaLight
    }
}

@Composable
fun HimnarioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.PERGAMINO,
    content: @Composable () -> Unit
) {
    val colorScheme = colorSchemeForPalette(palette, darkTheme)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
