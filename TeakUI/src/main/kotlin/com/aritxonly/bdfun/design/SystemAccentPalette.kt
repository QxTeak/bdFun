package com.aritxonly.bdfun.design

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.palettes.TonalPalette
import top.yukonga.miuix.kmp.theme.Colors

class SystemAccentPalette(systemPrimary: Color) {
    // Primary 只保留了种子色在一个色阶上的信息，用中间色阶估算种子供明暗主题共享。
    internal val seed = Color(TonalPalette.fromInt(systemPrimary.toArgb()).tone(50))
    private val primary = TonalPalette.fromInt(seed.toArgb())
    private val secondary = TonalPalette.fromHueAndChroma(primary.hue, 16.0)
    private val tertiary = TonalPalette.fromHueAndChroma((primary.hue + 60.0) % 360.0, 24.0)

    fun material(base: ColorScheme, dark: Boolean): ColorScheme {
        val accent = if (dark) 80 else 40
        val ink = if (dark) 20 else 100
        val container = if (dark) 30 else 90
        val label = if (dark) 90 else 10
        val primaryAccent = Color(primary.tone(accent))
        return base.copy(
            primary = primaryAccent,
            onPrimary = Color(primary.tone(ink)),
            primaryContainer = Color(primary.tone(container)),
            onPrimaryContainer = Color(primary.tone(label)),
            inversePrimary = Color(primary.tone(if (dark) 40 else 80)),
            surfaceTint = primaryAccent,
            secondary = Color(secondary.tone(accent)),
            onSecondary = Color(secondary.tone(ink)),
            secondaryContainer = Color(secondary.tone(container)),
            onSecondaryContainer = Color(secondary.tone(label)),
            tertiary = Color(tertiary.tone(accent)),
            onTertiary = Color(tertiary.tone(ink)),
            tertiaryContainer = Color(tertiary.tone(container)),
            onTertiaryContainer = Color(tertiary.tone(label)),
            primaryFixed = Color(primary.tone(90)),
            primaryFixedDim = Color(primary.tone(80)),
            onPrimaryFixed = Color(primary.tone(10)),
            onPrimaryFixedVariant = Color(primary.tone(30)),
            secondaryFixed = Color(secondary.tone(90)),
            secondaryFixedDim = Color(secondary.tone(80)),
            onSecondaryFixed = Color(secondary.tone(10)),
            onSecondaryFixedVariant = Color(secondary.tone(30)),
            tertiaryFixed = Color(tertiary.tone(90)),
            tertiaryFixedDim = Color(tertiary.tone(80)),
            onTertiaryFixed = Color(tertiary.tone(10)),
            onTertiaryFixedVariant = Color(tertiary.tone(30)),
        )
    }
}

/** 让两套组件从同一组强调色角色取色，背景和容器仍使用各自的中性色。 */
fun Colors.withMaterialAccents(material: ColorScheme): Colors = copy(
    primary = material.primary,
    onPrimary = material.onPrimary,
    primaryVariant = material.primaryContainer,
    onPrimaryVariant = material.onPrimaryContainer,
    primaryContainer = material.primaryContainer,
    onPrimaryContainer = material.onPrimaryContainer,
    disabledPrimary = material.primary.copy(alpha = .45f),
    disabledOnPrimary = material.onPrimary.copy(alpha = .6f),
    disabledPrimaryButton = material.primary.copy(alpha = .45f),
    disabledOnPrimaryButton = material.onPrimary.copy(alpha = .6f),
    disabledPrimarySlider = material.primary.copy(alpha = .55f),
    secondaryVariant = material.secondary,
    onSecondaryVariant = material.onSecondary,
)
