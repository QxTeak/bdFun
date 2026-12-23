package com.aritxonly.bdfun.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemMaterialPaletteTest {
    private val systemPrimary = Color(0xFF386A20)
    private val palette = SystemMaterialPalette(systemPrimary)

    @Test fun systemPrimaryIsNormalizedToASeedForBothModes() {
        val seed = Hct.fromInt(palette.seed.toArgb())
        val source = Hct.fromInt(systemPrimary.toArgb())
        assertEquals(50.0, seed.tone, 0.5)
        assertEquals(source.hue, seed.hue, 2.0)

        val light = palette.material(dark = false)
        val dark = palette.material(dark = true)
        assertNotEquals(light.primary, dark.primary)
        assertEquals(light.primary, dark.inversePrimary)
        assertEquals(dark.primary, light.inversePrimary)
        assertEquals(light.primaryFixed, dark.primaryFixed)
    }

    @Test fun changingTheSeedRegeneratesAccentAndNeutralRoles() {
        val other = SystemMaterialPalette(Color(0xFF245A9C))
        for (dark in listOf(false, true)) {
            val colors = palette.material(dark)
            val differentHue = other.material(dark)
            assertNotEquals(colors.primary, differentHue.primary)
            assertNotEquals(colors.secondary, differentHue.secondary)
            assertNotEquals(colors.tertiary, differentHue.tertiary)
            assertNotEquals(colors.surface, differentHue.surface)
            assertNotEquals(colors.surfaceContainer, differentHue.surfaceContainer)
            assertNotEquals(colors.onSurfaceVariant, differentHue.onSurfaceVariant)
            assertNotEquals(colors.outline, differentHue.outline)

            val levels = listOf(
                colors.surfaceContainerLowest, colors.surfaceContainerLow, colors.surfaceContainer,
                colors.surfaceContainerHigh, colors.surfaceContainerHighest,
            )
            assertTrue(levels.zipWithNext().all { (a, b) ->
                if (dark) a.luminance() < b.luminance() else a.luminance() > b.luminance()
            })
        }
    }

    @Test fun generatedForegroundsHaveContrastAndProjectIntoMiuix() {
        for (dark in listOf(false, true)) {
            val colors = palette.material(dark)
            listOf(
                colors.background to colors.onBackground,
                colors.surface to colors.onSurface,
                colors.surfaceVariant to colors.onSurfaceVariant,
                colors.inverseSurface to colors.inverseOnSurface,
                colors.surfaceContainerHighest to colors.onSurface,
                colors.primary to colors.onPrimary,
                colors.primaryContainer to colors.onPrimaryContainer,
                colors.secondary to colors.onSecondary,
                colors.secondaryContainer to colors.onSecondaryContainer,
                colors.tertiary to colors.onTertiary,
                colors.tertiaryContainer to colors.onTertiaryContainer,
                colors.error to colors.onError,
                colors.errorContainer to colors.onErrorContainer,
            ).forEach { (background, foreground) ->
                val a = background.luminance()
                val b = foreground.luminance()
                assertTrue((maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f)
            }

            val miuix = if (dark) hyperDarkColors(BdFunPalette.AcPink, BdFunPalette.AcPinkDeep)
                else hyperLightColors(BdFunPalette.AcPink)
            val themed = miuix.withMaterialPalette(colors)
            assertEquals(colors.primary, themed.primary)
            assertEquals(colors.onPrimary, themed.onPrimary)
            assertEquals(colors.background, themed.background)
            assertEquals(colors.surfaceContainer, themed.surfaceContainer)
            assertEquals(colors.surfaceContainerHigh, themed.surfaceContainerHigh)
            assertEquals(colors.surfaceContainerHighest, themed.surfaceContainerHighest)
            assertEquals(colors.outlineVariant, themed.dividerLine)
            assertEquals(colors.error, themed.error)
        }
    }
}
