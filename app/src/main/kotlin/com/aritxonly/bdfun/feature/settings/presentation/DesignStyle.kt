package com.aritxonly.bdfun.feature.settings.presentation

import androidx.compose.runtime.Composable
import com.aritxonly.teak.common.theme.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode

internal val SettingsBindings.designThemeMode: ThemeMode
    @Composable get() = when (designStyle) {
        1 -> ThemeMode.Hyper
        2 -> ThemeMode.Color
        else -> LocalTeakThemeMode.current
    }
