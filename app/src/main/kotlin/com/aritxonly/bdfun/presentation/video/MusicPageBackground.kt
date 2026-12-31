package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.aritxonly.bdfun.BdFunTheme
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings

/** 与关于页相同的全屏背景层。仅列表滚动，底色和光斑随首项偏移一起淡出。 */
@Composable
internal fun MusicPageBackground(
    cover: String, settings: SettingsBindings, fade: State<Float>, dark: Boolean,
    content: @Composable () -> Unit,
) {
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val shown by remember(fade) { derivedStateOf { fade.value < 1f } }
    val seed = rememberRoomSeed(cover)
    Box(Modifier.fillMaxSize()) {
        SettingsAboutFloatingBackground(
            modifier = Modifier.matchParentSize().graphicsLayer { alpha = 1f - fade.value },
            alpha = { 1f - fade.value },
            animationsEnabled = shown && lifecycle == Lifecycle.State.RESUMED && settings.animationsEnabled,
            coverTint = seed,
        )
        BdFunTheme(settings, dark, content = content)
    }
}
