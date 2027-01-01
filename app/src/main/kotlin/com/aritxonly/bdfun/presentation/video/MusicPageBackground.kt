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
    seed: Color, paper: Color, animations: Boolean, listTop: Dp, heroHeight: IntState, offset: State<Float>,
) {
    val distance = with(LocalDensity.current) { AboutFadeDistance.toPx() }
    val time = rememberAboutAnimationTime(animations && offset.value < distance)
    Canvas(Modifier.fillMaxSize()) {
        val y = offset.value
        val bottom = heroHeight.intValue + listTop.toPx() - y
        if (bottom <= 0f || y >= distance) return@Canvas
        val field = Size(size.width, bottom.coerceAtMost(size.height))
        val progress = y / distance
        val strength = 1f - progress
        val phase = time.floatValue * .32f
        val deep = lerp(Color.Black, seed, .035f)
        val green = lerp(Color(0xFF45AB7A), seed, .55f)
        drawRect(Brush.linearGradient(listOf(deep, lerp(deep, green, .11f), deep),
            Offset.Zero, Offset(size.width, bottom)), size = field)
        fun bloom(x: Float, h: Float, radius: Float, color: Color, alpha: Float) {
            drawRect(Brush.radialGradient(
                0f to color.copy(alpha = alpha), .48f to color.copy(alpha = alpha * .42f),
                1f to color.copy(alpha = 0f), center = Offset(x * size.width, h * bottom),
                radius = size.width * radius,
            ), size = field)
        }
        bloom(.86f + .15f * sin(phase), .06f + .12f * cos(phase), .83f,
            lerp(green, Color.White, .18f), .28f + .35f * strength)
        bloom(.12f + .2f * cos(phase), .63f, .88f, seed, .22f * strength)
        bloom(.76f + .21f * sin(phase * .73f), .93f, .75f, green, .38f * strength)
        // 渐变跟随实际文案高度，长专辑名也落在深色区域。
        drawRect(Brush.verticalGradient(
            0f to paper.copy(alpha = 0f), .42f to paper.copy(alpha = .14f),
            .8f to paper.copy(alpha = .82f), 1f to paper,
            startY = bottom - 104.dp.toPx(), endY = bottom,
        ), size = field)
        // 与顶栏和文字共用滚动进度，端点放缓，中段快速跨过低对比度区间。
        val wash = progress * progress * (3f - 2f * progress)
        drawRect(paper, size = field, alpha = wash)
    }
}
