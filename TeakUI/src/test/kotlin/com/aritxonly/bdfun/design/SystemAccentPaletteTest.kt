package com.aritxonly.bdfun.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.hct.Hct
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemAccentPaletteTest {
    private val systemPrimary = Color(0xFF386A20)
    private val palette = SystemAccentPalette(systemPrimary)

    @Test fun systemPrimaryIsNormalizedToASeedForBothModes() {
        val seed = Hct.fromInt(palette.seed.toArgb())
        val source = Hct.fromInt(systemPrimary.toArgb())
        assertEquals(50.0, seed.tone, 0.5)
        assertEquals(source.hue, seed.hue, 2.0)

        val light = palette.material(base(false), dark = false)
        val dark = palette.material(base(true), dark = true)
        assertNotEquals(light.primary, dark.primary)
        assertEquals(light.primary, dark.inversePrimary)
        assertEquals(dark.primary, light.inversePrimary)
        assertEquals(light.primaryFixed, dark.primaryFixed)
        assertNotEquals(light.primary, SystemAccentPalette(Color(0xFF245A9C)).material(base(false), false).primary)
    }

    @Test fun accentRolesPreserveSurfacesAndHaveReadableForegrounds() {
        for (dark in listOf(false, true)) {
            val base = base(dark)
            val colors = palette.material(base, dark)
            assertEquals(base.background, colors.background)
            assertEquals(base.surfaceContainer, colors.surfaceContainer)
            assertEquals(base.onSurface, colors.onSurface)
            assertEquals(base.outline, colors.outline)
            assertEquals(base.error, colors.error)
            assertEquals(colors.primary, colors.surfaceTint)
            listOf(
                colors.primary to colors.onPrimary,
                colors.primaryContainer to colors.onPrimaryContainer,
                colors.secondary to colors.onSecondary,
                colors.secondaryContainer to colors.onSecondaryContainer,
                colors.tertiary to colors.onTertiary,
                colors.tertiaryContainer to colors.onTertiaryContainer,
            ).forEach { (background, foreground) ->
                val a = background.luminance()
                val b = foreground.luminance()
                assertTrue((maxOf(a, b) + .05f) / (minOf(a, b) + .05f) >= 4.5f)
            }

            val miuix = if (dark) hyperDarkColors(BdFunPalette.AcPink, BdFunPalette.AcPinkDeep)
                else hyperLightColors(BdFunPalette.AcPink)
            val themed = miuix.withMaterialAccents(colors)
            assertEquals(colors.primary, themed.primary)
            assertEquals(colors.onPrimary, themed.onPrimary)
            assertEquals(colors.primaryContainer, themed.primaryContainer)
            assertEquals(colors.primary.copy(alpha = .45f), themed.disabledPrimary)
            assertEquals(miuix.surface, themed.surface)
        }
    }

    private fun base(dark: Boolean) = appMaterialColors(dark, BdFunPalette.AcPink, BdFunPalette.AcPinkDeep)
}
