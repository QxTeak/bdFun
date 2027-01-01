package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.IntState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun MusicPageBackground(
    seed: Color, animations: Boolean, listTop: Dp, heroHeight: IntState, offset: State<Float>,
) {
    val distance = with(LocalDensity.current) { AboutFadeDistance.toPx() }
    val visible = offset.value < distance
    if (!visible) return
    // 整屏光斑与关于页共用，只有白色文字下方的衬底跟随歌曲信息滚动。
    SettingsAboutFloatingBackground(Modifier.fillMaxSize(), { 1f - offset.value / distance }, animations, seed)
    val time = rememberAboutAnimationTime(animations)
    Canvas(Modifier.fillMaxSize()) {
        val y = offset.value
        val bottom = heroHeight.intValue + listTop.toPx() - y
        if (bottom <= 0f) return@Canvas
        val progress = y / distance
        val opacity = 1f - progress * progress * (3f - 2f * progress)
        val deep = lerp(Color.Black, seed, .055f)
        val tint = lerp(Color(0xFF45AB7A), seed, .55f)
        val phase = time.floatValue * .32f
        val end = bottom + 76.dp.toPx()
        val field = Size(size.width, end.coerceAtMost(size.height))
        drawRect(Brush.verticalGradient(
            0f to deep, .42f to deep.copy(alpha = .94f), .64f to deep.copy(alpha = .74f),
            .81f to deep.copy(alpha = .24f), 1f to deep.copy(alpha = 0f),
            startY = bottom - 270.dp.toPx(), endY = end,
        ), size = field, alpha = opacity)
        val center = Offset(size.width * (.84f + .15f * sin(phase)), bottom * (.06f + .12f * cos(phase)))
        drawRect(Brush.radialGradient(
            listOf(tint.copy(alpha = .61f), tint.copy(alpha = 0f)),
            center, minOf(size.width * .92f, bottom * .82f),
        ), size = field, alpha = opacity)
    }
}
