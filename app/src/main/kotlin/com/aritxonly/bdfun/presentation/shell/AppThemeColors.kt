package com.aritxonly.bdfun

import android.content.res.Resources
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.design.BdFunPalette
import com.aritxonly.bdfun.design.SystemAccentPalette
import com.aritxonly.bdfun.design.appMaterialColors
import com.aritxonly.bdfun.design.hyperDarkColors
import com.aritxonly.bdfun.design.hyperLightColors
import com.aritxonly.bdfun.design.withMaterialAccents
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import top.yukonga.miuix.kmp.theme.Colors

internal data class AppThemeColors(val light: Colors, val dark: Colors, val material: ColorScheme)

@Composable
internal fun rememberAppThemeColors(settings: SettingsBindings, dark: Boolean): AppThemeColors {
    val style = settings.colorStyle
    val systemAccent = if (settings.dynamicColor) rememberSystemAccent() else null
    return remember(style, dark, systemAccent) {
        val brand = BdFunPalette.brand(style)
        val brandDeep = BdFunPalette.brandDeep(style)
        val light = hyperLightColors(brand)
        val night = hyperDarkColors(brand, brandDeep)
        val material = appMaterialColors(dark, brand, brandDeep)
        if (systemAccent == null) {
            AppThemeColors(light, night, material)
        } else {
            val dayMaterial = systemAccent.material(material, dark = false)
            val nightMaterial = systemAccent.material(material, dark = true)
            AppThemeColors(
                light.withMaterialAccents(dayMaterial),
                night.withMaterialAccents(nightMaterial),
                if (dark) nightMaterial else dayMaterial,
            )
        }
    }
}

@Composable
private fun rememberSystemAccent(): SystemAccentPalette? {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    // 固定读取浅色 Primary，深色页面及强制深色浮层也使用同一个种子。
    val primary = remember(context, configuration) {
        try {
            dynamicLightColorScheme(context).primary
        } catch (_: Resources.NotFoundException) {
            null
        }
    }
    return remember(primary) { primary?.let(::SystemAccentPalette) }
}
