package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastColorSchemeTest {

    private val allFallbackSchemes: List<Pair<String, ColorScheme>> = listOf(
        "Light Default" to FallbackLightColorScheme,
        "Light Medium" to FallbackLightMediumContrastColorScheme,
        "Light High" to FallbackLightHighContrastColorScheme,
        "Dark Default" to FallbackDarkColorScheme,
        "Dark Medium" to FallbackDarkMediumContrastColorScheme,
        "Dark High" to FallbackDarkHighContrastColorScheme
    )

    @Test
    fun allSixFallbackSchemes_meetTextAndOutlineContrast() {
        for ((name, scheme) in allFallbackSchemes) {
            val isElevated = name.contains("Medium") || name.contains("High")
            val minText = if (isElevated) 4.5 else 4.5
            val minOutline = if (isElevated) 3.0 else 2.2

            val bgRatio = contrastRatio(scheme.onBackground, scheme.background)
            val surfaceRatio = contrastRatio(scheme.onSurface, scheme.surfaceContainerHigh)
            val variantRatio = contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainerHigh)
            val primaryRatio = contrastRatio(scheme.onPrimary, scheme.primary)
            val primaryContainerRatio = contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer)
            val secondaryContainerRatio = contrastRatio(scheme.onSecondaryContainer, scheme.secondaryContainer)
            val outlineRatio = contrastRatio(scheme.outline, scheme.surfaceContainerLow)

            assertTrue("$name onBackground/background ratio=$bgRatio < $minText", bgRatio >= minText)
            assertTrue("$name onSurface/surfaceContainerHigh ratio=$surfaceRatio < $minText", surfaceRatio >= minText)
            assertTrue("$name onSurfaceVariant/surfaceContainerHigh ratio=$variantRatio < $minText", variantRatio >= minText)
            assertTrue("$name onPrimary/primary ratio=$primaryRatio < $minText", primaryRatio >= minText)
            assertTrue("$name onPrimaryContainer/primaryContainer ratio=$primaryContainerRatio < $minText", primaryContainerRatio >= minText)
            assertTrue("$name onSecondaryContainer/secondaryContainer ratio=$secondaryContainerRatio < $minText", secondaryContainerRatio >= minText)
            assertTrue("$name outline/surfaceContainerLow ratio=$outlineRatio < $minOutline", outlineRatio >= minOutline)
        }
    }

    @Test
    fun mediumAndHighContrast_raiseContrastAboveDefault() {
        // Light mode progression
        val lightDefOutline = contrastRatio(FallbackLightColorScheme.outline, FallbackLightColorScheme.surfaceContainerLow)
        val lightMedOutline = contrastRatio(FallbackLightMediumContrastColorScheme.outline, FallbackLightMediumContrastColorScheme.surfaceContainerLow)
        val lightHighOutline = contrastRatio(FallbackLightHighContrastColorScheme.outline, FallbackLightHighContrastColorScheme.surfaceContainerLow)
        assertTrue("Light Medium outline ($lightMedOutline) must exceed Default ($lightDefOutline)", lightMedOutline > lightDefOutline)
        assertTrue("Light High outline ($lightHighOutline) must exceed Medium ($lightMedOutline)", lightHighOutline >= lightMedOutline)

        val lightDefVar = contrastRatio(FallbackLightColorScheme.onSurfaceVariant, FallbackLightColorScheme.surfaceContainerHigh)
        val lightMedVar = contrastRatio(FallbackLightMediumContrastColorScheme.onSurfaceVariant, FallbackLightMediumContrastColorScheme.surfaceContainerHigh)
        val lightHighVar = contrastRatio(FallbackLightHighContrastColorScheme.onSurfaceVariant, FallbackLightHighContrastColorScheme.surfaceContainerHigh)
        assertTrue("Light Medium onSurfaceVariant ($lightMedVar) must exceed Default ($lightDefVar)", lightMedVar > lightDefVar)
        assertTrue("Light High onSurfaceVariant ($lightHighVar) must exceed Medium ($lightMedVar)", lightHighVar > lightMedVar)

        // Dark mode progression
        val darkDefOutline = contrastRatio(FallbackDarkColorScheme.outline, FallbackDarkColorScheme.surfaceContainerLow)
        val darkMedOutline = contrastRatio(FallbackDarkMediumContrastColorScheme.outline, FallbackDarkMediumContrastColorScheme.surfaceContainerLow)
        val darkHighOutline = contrastRatio(FallbackDarkHighContrastColorScheme.outline, FallbackDarkHighContrastColorScheme.surfaceContainerLow)
        assertTrue("Dark Medium outline ($darkMedOutline) must exceed Default ($darkDefOutline)", darkMedOutline > darkDefOutline)
        assertTrue("Dark High outline ($darkHighOutline) must exceed Medium ($darkMedOutline)", darkHighOutline >= darkMedOutline)

        val darkDefVar = contrastRatio(FallbackDarkColorScheme.onSurfaceVariant, FallbackDarkColorScheme.surfaceContainerHigh)
        val darkMedVar = contrastRatio(FallbackDarkMediumContrastColorScheme.onSurfaceVariant, FallbackDarkMediumContrastColorScheme.surfaceContainerHigh)
        val darkHighVar = contrastRatio(FallbackDarkHighContrastColorScheme.onSurfaceVariant, FallbackDarkHighContrastColorScheme.surfaceContainerHigh)
        assertTrue("Dark Medium onSurfaceVariant ($darkMedVar) must exceed Default ($darkDefVar)", darkMedVar > darkDefVar)
        assertTrue("Dark High onSurfaceVariant ($darkHighVar) must exceed Medium ($darkMedVar)", darkHighVar > darkMedVar)
    }

    @Test
    fun resolveFallbackColorScheme_returnsExpectedSchemeForEveryPair() {
        assertTrue(resolveFallbackColorScheme(isDark = false, contrast = ContrastLevel.DEFAULT) === FallbackLightColorScheme)
        assertTrue(resolveFallbackColorScheme(isDark = false, contrast = ContrastLevel.MEDIUM) === FallbackLightMediumContrastColorScheme)
        assertTrue(resolveFallbackColorScheme(isDark = false, contrast = ContrastLevel.HIGH) === FallbackLightHighContrastColorScheme)
        assertTrue(resolveFallbackColorScheme(isDark = true, contrast = ContrastLevel.DEFAULT) === FallbackDarkColorScheme)
        assertTrue(resolveFallbackColorScheme(isDark = true, contrast = ContrastLevel.MEDIUM) === FallbackDarkMediumContrastColorScheme)
        assertTrue(resolveFallbackColorScheme(isDark = true, contrast = ContrastLevel.HIGH) === FallbackDarkHighContrastColorScheme)
    }
}
