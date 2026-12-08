package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Settings
import com.aritxonly.teak.common.settings.TeakNavigationPreference
import com.aritxonly.teak.common.theme.LocalTeakThemeMode
import com.aritxonly.teakui.TeakForm
import com.aritxonly.teakui.ThemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MineSettingsCard(onSettings: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val haptics = rememberTeakHaptics()
    val row: @Composable ColumnScope.() -> Unit = {
        TeakNavigationPreference(title = "设置", onClick = { haptics.tap(); onSettings() },
            startAction = {
                Icon(MiuixIcons.Regular.Settings, contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainer, modifier = Modifier.size(22.dp))
            })
    }
    if (LocalTeakThemeMode.current == ThemeMode.Color) {
        TeakForm.Card(Modifier.fillMaxWidth(), row)
    } else {
        Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp,
            colors = CardDefaults.defaultColors(color = colors.surfaceContainer, contentColor = colors.onSurfaceContainer),
            content = row)
    }
}
