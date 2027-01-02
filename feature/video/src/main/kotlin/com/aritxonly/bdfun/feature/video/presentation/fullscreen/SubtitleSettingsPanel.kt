package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import com.aritxonly.teakui.TeakSlider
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
internal fun SubtitleSettingsPanel(accentColor: Color, onBack: () -> Unit) {
    val settings = LocalSubtitleSettings.current ?: return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 30.dp, bottom = 18.dp)) {
        PanelHeader("字幕设置", onBack)
        SubtitleStyleSlider("字体大小", settings.subtitleFontScale, .6f..2f) { settings.subtitleFontScale = it }
        SubtitleStyleSlider("文字透明度", settings.subtitleOpacity, 0f..1f, true) { settings.subtitleOpacity = it }
        SubtitleStyleSlider("背景透明度", settings.subtitleBackgroundOpacity, 0f..1f, true) { settings.subtitleBackgroundOpacity = it }
        Text("字幕位置", color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
        listOf("上方", "下方").forEachIndexed { index, label ->
            val selected = settings.subtitleAtTop == (index == 0)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(if (selected) accentColor.copy(alpha = .18f) else Color.Transparent)
                .clickable { settings.subtitleAtTop = index == 0 }
                .padding(horizontal = 12.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = if (selected) accentColor else Color.White, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                if (selected) CheckGlyph(accentColor)
            }
        }
    }
}

@Composable
private fun SubtitleStyleSlider(
    title: String, saved: Float, range: ClosedFloatingPointRange<Float>,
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
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color.White, fontSize = 14.sp)
            Spacer(Modifier.weight(1f))
            Text("${(value * 100).toInt()}%", color = Color.White.copy(alpha = .6f), fontSize = 13.sp)
        }
        TeakSlider(value = (value - range.start) / (range.endInclusive - range.start),
            onValueChange = { value = range.start + it * (range.endInclusive - range.start); pending = true })
    }
}

internal fun subtitleSliderValue(value: Float, transparency: Boolean): Float =
    if (transparency) 1f - value.coerceIn(0f, 1f) else value
