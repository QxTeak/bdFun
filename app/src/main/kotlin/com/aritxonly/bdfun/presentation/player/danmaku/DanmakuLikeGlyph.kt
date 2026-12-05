package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.icons.AppGlyph

@Composable
internal fun DanmakuLikeGlyph(liked: Boolean, tint: Color, @Suppress("UNUSED_PARAMETER") outlineInset: Dp, size: Dp = 15.dp) {
    AppGlyph(TeakIcon.like(liked), tint, size = size)
}
