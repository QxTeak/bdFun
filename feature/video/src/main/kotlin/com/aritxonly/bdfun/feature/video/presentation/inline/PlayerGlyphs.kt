package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.icons.LucideIcons
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.ScreenMirroring

private val InlineTopGlyphSize = 22.dp

@Composable
internal fun InlineBackGlyph() {
    AppGlyph(MiuixIcons.Regular.ChevronBackward, Color.White, size = InlineTopGlyphSize, contentDescription = "返回")
}

/** 半屏播放器与评论收起态共用首页图标。 */
@Composable
internal fun InlineHomeGlyph(tint: Color = Color.White) {
    AppGlyph(MiuixIcons.Regular.Home, tint, size = InlineTopGlyphSize, contentDescription = "返回首页")
}

/** 相同耳机语义共用同一 Lucide 资源。 */
@Composable
internal fun InlineHeadphoneGlyph() {
    AppGlyph(LucideIcons.Headphones, Color.White, size = InlineTopGlyphSize)
}

/** 半屏投屏保留预设选中的 ScreenMirroring，与全屏 Cast 区分。 */
@Composable
internal fun InlineCastGlyph() {
    AppGlyph(MiuixIcons.Regular.ScreenMirroring, Color.White, size = InlineTopGlyphSize)
}

@Composable
internal fun InlineMoreGlyph(tint: Color = Color.White) {
    AppGlyph(MiuixIcons.Regular.More, tint, size = InlineTopGlyphSize, contentDescription = "更多")
}
