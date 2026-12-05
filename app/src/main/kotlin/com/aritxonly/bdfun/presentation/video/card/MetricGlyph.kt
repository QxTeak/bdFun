package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons

@Composable
internal fun MetricGlyph(
    play: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    size: androidx.compose.ui.unit.Dp = 13.dp,
) {
    AppGlyph(if (play) LucideIcons.SquarePlay else LucideIcons.SquareText, color, modifier = modifier, size = size)
}
