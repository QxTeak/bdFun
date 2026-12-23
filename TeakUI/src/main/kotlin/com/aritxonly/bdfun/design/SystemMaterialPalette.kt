package com.aritxonly.bdfun.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.hct.Hct
import com.materialkolor.palettes.TonalPalette
import com.materialkolor.scheme.SchemeTonalSpot
import top.yukonga.miuix.kmp.theme.Colors

class SystemMaterialPalette(systemPrimary: Color) {
    // 从 Primary 的 HCT 中间色阶估算种子，确保明暗主题使用同一来源。
    internal val seed = Color(TonalPalette.fromInt(systemPrimary.toArgb()).tone(50))

    fun material(dark: Boolean): ColorScheme {
        val scheme = SchemeTonalSpot(
            Hct.fromInt(seed.toArgb()), isDark = dark, contrastLevel = 0.0,
            specVersion = ColorSpec.SpecVersion.SPEC_2021,
        )
        return lightColorScheme().copy(
            primary = Color(scheme.primary),
            onPrimary = Color(scheme.onPrimary),
            primaryContainer = Color(scheme.primaryContainer),
            onPrimaryContainer = Color(scheme.onPrimaryContainer),
            inversePrimary = Color(scheme.inversePrimary),
            secondary = Color(scheme.secondary),
            onSecondary = Color(scheme.onSecondary),
            secondaryContainer = Color(scheme.secondaryContainer),
            onSecondaryContainer = Color(scheme.onSecondaryContainer),
            tertiary = Color(scheme.tertiary),
            onTertiary = Color(scheme.onTertiary),
            tertiaryContainer = Color(scheme.tertiaryContainer),
            onTertiaryContainer = Color(scheme.onTertiaryContainer),
            background = Color(scheme.background),
            onBackground = Color(scheme.onBackground),
            surface = Color(scheme.surface),
            onSurface = Color(scheme.onSurface),
            surfaceVariant = Color(scheme.surfaceVariant),
            onSurfaceVariant = Color(scheme.onSurfaceVariant),
            inverseSurface = Color(scheme.inverseSurface),
            inverseOnSurface = Color(scheme.inverseOnSurface),
            outline = Color(scheme.outline),
            outlineVariant = Color(scheme.outlineVariant),
            scrim = Color(scheme.scrim),
            surfaceTint = Color(scheme.surfaceTint),
            error = Color(scheme.error),
            onError = Color(scheme.onError),
            errorContainer = Color(scheme.errorContainer),
            onErrorContainer = Color(scheme.onErrorContainer),
            surfaceDim = Color(scheme.surfaceDim),
            surfaceBright = Color(scheme.surfaceBright),
            surfaceContainerLowest = Color(scheme.surfaceContainerLowest),
            surfaceContainerLow = Color(scheme.surfaceContainerLow),
            surfaceContainer = Color(scheme.surfaceContainer),
            surfaceContainerHigh = Color(scheme.surfaceContainerHigh),
            surfaceContainerHighest = Color(scheme.surfaceContainerHighest),
            primaryFixed = Color(scheme.primaryFixed),
            primaryFixedDim = Color(scheme.primaryFixedDim),
            onPrimaryFixed = Color(scheme.onPrimaryFixed),
            onPrimaryFixedVariant = Color(scheme.onPrimaryFixedVariant),
            secondaryFixed = Color(scheme.secondaryFixed),
            secondaryFixedDim = Color(scheme.secondaryFixedDim),
            onSecondaryFixed = Color(scheme.onSecondaryFixed),
            onSecondaryFixedVariant = Color(scheme.onSecondaryFixedVariant),
            tertiaryFixed = Color(scheme.tertiaryFixed),
            tertiaryFixedDim = Color(scheme.tertiaryFixedDim),
            onTertiaryFixed = Color(scheme.onTertiaryFixed),
            onTertiaryFixedVariant = Color(scheme.onTertiaryFixedVariant),
        )
    }
}

/** 对应 HyperMix 系统色板映射，MIUIX 的 surface 是窗口底色。 */
fun Colors.withMaterialPalette(roles: ColorScheme): Colors = copy(
    primary = roles.primary, onPrimary = roles.onPrimary,
    primaryVariant = roles.inversePrimary, onPrimaryVariant = roles.onPrimaryContainer,
    primaryContainer = roles.primaryContainer, onPrimaryContainer = roles.onPrimaryContainer,
    disabledPrimary = roles.primary.copy(alpha = .45f),
    disabledOnPrimary = roles.onPrimary.copy(alpha = .6f),
    disabledPrimaryButton = roles.primary.copy(alpha = .45f),
    disabledOnPrimaryButton = roles.onPrimary.copy(alpha = .6f),
    disabledPrimarySlider = roles.primary.copy(alpha = .55f),
    background = roles.background, onBackground = roles.onBackground,
    onBackgroundVariant = roles.onSurfaceVariant,
    surface = roles.background, onSurface = roles.onSurface,
    surfaceVariant = roles.surfaceVariant, onSurfaceSecondary = roles.onSurfaceVariant,
    onSurfaceVariantSummary = roles.onSurfaceVariant, onSurfaceVariantActions = roles.onSurfaceVariant,
    disabledOnSurface = roles.onSurface.copy(alpha = .38f),
    surfaceContainer = roles.surfaceContainer, onSurfaceContainer = roles.onSurface,
    onSurfaceContainerVariant = roles.onSurfaceVariant,
    surfaceContainerHigh = roles.surfaceContainerHigh, onSurfaceContainerHigh = roles.onSurface,
    surfaceContainerHighest = roles.surfaceContainerHighest, onSurfaceContainerHighest = roles.onSurface,
    secondary = roles.secondary, onSecondary = roles.onSecondary,
    secondaryVariant = roles.surfaceContainerHighest, onSecondaryVariant = roles.onSurfaceVariant,
    secondaryContainer = roles.secondaryContainer, onSecondaryContainer = roles.onSecondaryContainer,
    secondaryContainerVariant = roles.surfaceContainerHigh, onSecondaryContainerVariant = roles.onSurface,
    disabledSecondary = roles.onSurface.copy(alpha = .12f),
    disabledOnSecondary = roles.onSurface.copy(alpha = .38f),
    disabledSecondaryVariant = roles.onSurface.copy(alpha = .12f),
    disabledOnSecondaryVariant = roles.onSurface.copy(alpha = .38f),
    tertiaryContainer = roles.tertiaryContainer, onTertiaryContainer = roles.onTertiaryContainer,
    tertiaryContainerVariant = roles.surfaceContainerHighest,
    error = roles.error, onError = roles.onError,
    errorContainer = roles.errorContainer, onErrorContainer = roles.onErrorContainer,
    outline = roles.outline, dividerLine = roles.outlineVariant,
    windowDimming = roles.scrim.copy(alpha = windowDimming.alpha),
    sliderBackground = roles.surfaceContainerHighest,
    sliderKeyPoint = roles.primary, sliderKeyPointForeground = roles.onPrimary,
)
