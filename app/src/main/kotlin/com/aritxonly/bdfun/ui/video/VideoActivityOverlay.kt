package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable

@Composable
internal fun BoxScope.VideoActivityOverlay(
    layout: VideoActivityLayout, ui: VideoActivityPageStateHolder,
    pager: androidx.compose.foundation.pager.PagerState, scope: kotlinx.coroutines.CoroutineScope,
) {
    androidx.compose.runtime.CompositionLocalProvider(
        com.aritxonly.teak.common.theme.LocalTeakControlEmphasis provides true,
    ) {
    VideoPageOverlay(layout, ui, pager, LocalVideoPageState.current, VideoPageOverlaySlots(
        // Tab 和返回键、弹幕控件用同一份页面底片；不再单独换成「播放器以下」那份，
        // 否则玻璃可能采到一张没有内容的底片，只剩材质底色。
        tabs = { VideoActivityTabs(layout, ui, pager, scope) },
        replyBar = { modifier -> CommentReplyBar(modifier = modifier, expandedVideoStyle = true) },
        thread = { CommentThreadOverlaySlot() },
        inputBar = { onDismiss, modifier -> DanmakuInputBar(onDismiss = onDismiss, modifier = modifier) },
        menu = {
            com.aritxonly.teak.common.navigation.LocalTeakMorphMenu.current?.let {
                com.aritxonly.teak.common.navigation.TeakMorphMenuOverlay(it)
            }
        },
    ))
    }
}
