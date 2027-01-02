package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.core.domain.PlaybackSettings
import kotlinx.coroutines.delay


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
internal fun SubtitleSettingsPanel(accentColor: Color) {
    val settings = LocalSubtitleSettings.current ?: return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 30.dp, bottom = 18.dp)) {
        PlayerSettingsGroup("字幕样式", Color.White, Color.White.copy(alpha = .055f)) {
            SubtitleStyleSlider("字体大小", settings.subtitleFontScale, .6f..2f, accentColor) { settings.subtitleFontScale = it }
            SubtitleStyleSlider("文字透明度", settings.subtitleOpacity, 0f..1f, accentColor, true) { settings.subtitleOpacity = it }
            SubtitleStyleSlider("背景透明度", settings.subtitleBackgroundOpacity, 0f..1f, accentColor, true) { settings.subtitleBackgroundOpacity = it }
        }
        Spacer(Modifier.height(8.dp))
        PlayerSettingsGroup("字幕位置", Color.White, Color.White.copy(alpha = .055f)) {
            listOf("上方", "下方").forEachIndexed { index, label ->
                val selected = settings.subtitleAtTop == (index == 0)
                PlayerOptionRow(selected, accentColor, onClick = { settings.subtitleAtTop = index == 0 }) {
                    Text(label, color = if (selected) accentColor else Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun SubtitleStyleSlider(
    title: String, saved: Float, range: ClosedFloatingPointRange<Float>, accentColor: Color,
    transparency: Boolean = false, save: (Float) -> Unit,
) {
    var value by remember { mutableFloatStateOf(subtitleSliderValue(saved, transparency)) }
    var pending by remember { mutableStateOf(false) }
    var lastSaved by remember { mutableFloatStateOf(saved) }
    val currentSave by rememberUpdatedState(save)
    fun flush() {
        if (pending) {
            val next = subtitleSliderValue(value, transparency)
            pending = false
            if (next != lastSaved) {
                lastSaved = next
                currentSave(next)
            }
        }
    }
    LaunchedEffect(saved) {
        if (!pending) {
            lastSaved = saved
            value = subtitleSliderValue(saved, transparency)
        }
    }
    LaunchedEffect(value, pending) {
        if (pending) {
            delay(300)
            flush()
        }
    }
    DisposableEffect(Unit) { onDispose { flush() } }
    PlayerSettingsSliderRow(
        label = title, valueText = "${(value * 100).toInt()}%", value = value, range = range,
        onChangeStart = {}, colors = PlayerSettingsSliderColors(
            Color.White, Color(0xFFB9BDC6), Color.White.copy(alpha = .18f),
            Color.White.copy(alpha = .35f), Color.White, accentColor,
        ),
        onValueChange = { value = it; pending = true },
    )
}

internal fun subtitleSliderValue(value: Float, transparency: Boolean): Float =
    if (transparency) 1f - value.coerceIn(0f, 1f) else value
