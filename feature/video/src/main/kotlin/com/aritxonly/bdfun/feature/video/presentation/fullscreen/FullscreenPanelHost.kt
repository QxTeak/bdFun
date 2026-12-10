package com.aritxonly.bdfun.ui

import com.aritxonly.teakui.teakVideoOverlaySurface
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

@Composable
internal fun FullscreenPanelHost(
    panel: FullscreenPanel,
    info: FullscreenPlayerInfo,
    playback: FullscreenPlaybackState,
    actions: FullscreenActions,
    onClose: () -> Unit,
    reveal: () -> Float,
    accentColor: Color,
    danmakuSettings: @Composable (List<com.aritxonly.bdfun.core.model.video.DanmakuItem>) -> Unit,
    slots: FullscreenChromeSlots,
) {

    // 评论面板自成一套宽度与排版，直接交给它自己的外壳，不挤在标准右栏里。
    if (panel == FullscreenPanel.Comments) {
        FullscreenCommentPanel(
            info = info,
            onClose = onClose,
            reveal = reveal,
            comments = slots.comments,
            composer = slots.commentComposer,
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val panelWidth = (maxWidth.value * 0.41f).dp.coerceAtLeast(360.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(interactionSource = null, indication = null, onClick = onClose),
        )
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(panelWidth)
                .fillMaxHeight()
                .graphicsLayer {
                    val progress = reveal()
                    alpha = progress
                    translationX = (1f - progress) * 30.dp.toPx()
                }
                .teakVideoOverlaySurface(RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp))
                .clickable(interactionSource = null, indication = null) {}
                .padding(start = 32.dp, end = 30.dp, top = 30.dp, bottom = 18.dp),
        ) {
            when (panel) {
                FullscreenPanel.Favorite -> FavoritePanel(info, actions, onClose, accentColor)
                FullscreenPanel.More -> MorePanel(info, playback, actions, onClose, accentColor)
                FullscreenPanel.Danmaku -> DanmakuPanel(info, onClose, danmakuSettings)
                FullscreenPanel.Episodes -> EpisodesPanel(info, actions, onClose, accentColor)
                FullscreenPanel.Speed -> SpeedPanel(playback, actions, onClose, accentColor)
                FullscreenPanel.Quality -> QualityPanel(playback, actions, onClose, accentColor)
                FullscreenPanel.Cache -> CachePanel(playback, actions, onClose, accentColor)
                FullscreenPanel.Subtitles -> SubtitlesPanel(info, actions, onClose, accentColor)
                // 评论面板在上面提前分流，走不到这里。
                FullscreenPanel.Comments -> Unit
                FullscreenPanel.None -> Unit
            }
        }
    }
}
