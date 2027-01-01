package com.aritxonly.bdfun.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

// 跟随列表首项绘制。平台底色从文字区下方开始透出，避免详情和评论切换整页主题。
internal fun Modifier.musicGlow(seed: Color, paper: Color) = drawWithCache {
    val dark = lerp(Color.Black, seed, .19f)
    val mid = lerp(Color.Black, seed, .42f)
    val depth = Brush.linearGradient(
        listOf(dark, mid, dark), Offset.Zero, Offset(size.width * .93f, size.height * .77f),
    )
    val glow = Brush.radialGradient(
        listOf(seed.copy(alpha = .38f), seed.copy(alpha = 0f)),
        Offset(size.width * .91f, -size.height * .03f), size.width * .88f,
    )
    val mist = Brush.radialGradient(
        listOf(seed.copy(alpha = .32f), seed.copy(alpha = 0f)),
        Offset(size.width * .18f, size.height * .85f), size.width * .8f,
    )
    val fade = Brush.verticalGradient(
        0f to paper.copy(alpha = 0f), .34f to paper.copy(alpha = .13f),
        .67f to paper.copy(alpha = .77f), 1f to paper,
        startY = (size.height - 190.dp.toPx()).coerceAtLeast(0f), endY = size.height,
    )
    onDrawBehind {
        drawRect(depth)
        drawRect(glow)
        drawRect(mist)
        drawRect(fade)
    }
}
