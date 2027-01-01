package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.aritxonly.teakui.TeakSegmentedBar
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.core.domain.PlaybackSettings
import com.aritxonly.teakui.settings.TeakPreferenceSlider

val LocalSubtitleSettings = staticCompositionLocalOf<PlaybackSettings?> { null }

internal data class SubtitleStyle(
    val size: Float = 1f,
    val opacity: Float = 1f,
    val backgroundOpacity: Float = .45f,
    val atTop: Boolean = false,
)

@Composable
internal fun rememberSubtitleStyle(): SubtitleStyle {
    val settings = LocalSubtitleSettings.current
    return if (settings == null) SubtitleStyle() else SubtitleStyle(
        settings.subtitleFontScale, settings.subtitleOpacity,
        settings.subtitleBackgroundOpacity, settings.subtitleAtTop,
    )
}

@Composable
internal fun SubtitleSettingsPanel(onBack: () -> Unit) {
    val settings = LocalSubtitleSettings.current ?: return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 30.dp, bottom = 18.dp)) {
        PanelHeader("字幕设置", onBack)
        SubtitleStyleSlider("字体大小", settings.subtitleFontScale, .6f..2f) { settings.subtitleFontScale = it }
        SubtitleStyleSlider("文字透明度", settings.subtitleOpacity, 0f..1f, true) { settings.subtitleOpacity = it }
        SubtitleStyleSlider("背景透明度", settings.subtitleBackgroundOpacity, 0f..1f, true) { settings.subtitleBackgroundOpacity = it }
        Text("字幕位置", color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
        TeakSegmentedBar(listOf("上方", "下方"), if (settings.subtitleAtTop) 0 else 1,
            { settings.subtitleAtTop = it == 0 }, modifier = Modifier.fillMaxWidth(), fullWidth = true)
    }
}

@Composable
private fun SubtitleStyleSlider(
    title: String, saved: Float, range: ClosedFloatingPointRange<Float>,
    transparency: Boolean = false, save: (Float) -> Unit,
) {
    var value by remember(saved) { mutableFloatStateOf(subtitleSliderValue(saved, transparency)) }
    TeakPreferenceSlider(value = value, onValueChange = { value = it }, title = title,
        valueText = "${(value * 100).toInt()}%",
        valueRange = range, keyPoints = emptyList(), magnetThreshold = 0f, onValueChangeFinished = { save(subtitleSliderValue(value, transparency)) })
}

internal fun subtitleSliderValue(value: Float, transparency: Boolean): Float =
    if (transparency) 1f - value.coerceIn(0f, 1f) else value
