package com.example

import com.example.data.model.RemoteAppTheme
import com.example.data.preferences.AppThemePalette
import com.example.ui.theme.colorSchemeForPalette
import com.example.ui.theme.colorSchemeFromRemoteTheme
import com.example.ui.theme.contrastRatio
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {

    @Test
    fun allLocalPalettes_meetWcagContrastInLightAndDarkMode() {
        for (palette in AppThemePalette.entries) {
            for (dark in listOf(false, true)) {
                val scheme = colorSchemeForPalette(palette, darkTheme = dark)
                val tag = "${palette.name} (dark=$dark)"

                assertTrue(
                    "$tag onBackground/background ratio=${contrastRatio(scheme.onBackground, scheme.background)}",
                    contrastRatio(scheme.onBackground, scheme.background) >= 4.5f
                )
                assertTrue(
                    "$tag onSurface/surface ratio=${contrastRatio(scheme.onSurface, scheme.surface)}",
                    contrastRatio(scheme.onSurface, scheme.surface) >= 4.5f
                )
                assertTrue(
                    "$tag onSurfaceVariant/surface ratio=${contrastRatio(scheme.onSurfaceVariant, scheme.surface)}",
                    contrastRatio(scheme.onSurfaceVariant, scheme.surface) >= 4.5f
                )
                assertTrue(
                    "$tag onPrimary/primary ratio=${contrastRatio(scheme.onPrimary, scheme.primary)}",
                    contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5f
                )
                assertTrue(
                    "$tag onPrimaryContainer/primaryContainer ratio=${contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer)}",
                    contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f
                )
                assertTrue(
                    "$tag primary/surface ratio=${contrastRatio(scheme.primary, scheme.surface)}",
                    contrastRatio(scheme.primary, scheme.surface) >= 4.2f
                )
                assertTrue(
                    "$tag inverseOnSurface/inverseSurface ratio=${contrastRatio(scheme.inverseOnSurface, scheme.inverseSurface)}",
                    contrastRatio(scheme.inverseOnSurface, scheme.inverseSurface) >= 4.5f
                )
            }
        }
    }

    @Test
    fun remoteThemes_withExtremeColors_maintainWcagContrast() {
        val extremeThemes = listOf(
            RemoteAppTheme(id = "bright", name = "Bright", primaryColor = "#FFF59D", accentColor = "#FFFFFF", surfaceMode = "light"),
            RemoteAppTheme(id = "deep", name = "Deep", primaryColor = "#0A122A", accentColor = "#111111", surfaceMode = "dark"),
            RemoteAppTheme(id = "warm", name = "Warm", primaryColor = "#7B2828", accentColor = "#D49A1A", surfaceMode = "warm"),
            RemoteAppTheme(id = "neon", name = "Neon", primaryColor = "#00E676", accentColor = "#FF4081", surfaceMode = "light")
        )

        for (theme in extremeThemes) {
            for (dark in listOf(false, true)) {
                val scheme = colorSchemeFromRemoteTheme(theme, darkTheme = dark)
                val tag = "Remote(${theme.id}, dark=$dark)"

                assertTrue(
                    "$tag onBackground/background ratio=${contrastRatio(scheme.onBackground, scheme.background)}",
                    contrastRatio(scheme.onBackground, scheme.background) >= 4.5f
                )
                assertTrue(
                    "$tag onSurface/surface ratio=${contrastRatio(scheme.onSurface, scheme.surface)}",
                    contrastRatio(scheme.onSurface, scheme.surface) >= 4.5f
                )
                assertTrue(
                    "$tag onPrimary/primary ratio=${contrastRatio(scheme.onPrimary, scheme.primary)}",
                    contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5f
                )
                assertTrue(
                    "$tag onPrimaryContainer/primaryContainer ratio=${contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer)}",
                    contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer) >= 4.5f
                )
                assertTrue(
                    "$tag primary/surface ratio=${contrastRatio(scheme.primary, scheme.surface)}",
                    contrastRatio(scheme.primary, scheme.surface) >= 4.5f
                )
            }
        }
    }
}
