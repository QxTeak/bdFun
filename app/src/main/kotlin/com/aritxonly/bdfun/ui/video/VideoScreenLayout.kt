package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Text
import com.aritxonly.bdfun.openInAppWebPage
import com.aritxonly.teakui.modal.AlertDialog
import com.aritxonly.teakui.modal.TextButton
import androidx.compose.foundation.pager.PagerState
import kotlinx.coroutines.CoroutineScope
import com.aritxonly.bdfun.AppAccent

@Composable
internal fun VideoScreenLayout(
    request: VideoScreenRequest, presentation: VideoScreenPresentation,
    events: VideoScreenEvents, pager: PagerState, inlineLayout: VideoInlineLayout,
    holders: VideoScreenStateHolders, content: VideoScreenContent,
    actions: VideoDetailViewActions, scope: CoroutineScope,
) {
    val background = LocalVideoPageState.current.dependencies.background
    val detail = content.read.detail
    if (detail != null && detail.bvid == request.video.bvid && detail.extras.needsMonthlyCharge &&
        detail.ownerMid > 0 && !presentation.pictureInPicture) {
        key(detail.bvid) { MonthlyChargeDialog(detail.ownerMid) }
    }
    PortraitSheetHost(content, presentation) {
        VideoDetailLayout(presentation, inlineLayout, holders.ui, content.read.loading,
            VideoDetailLayoutSlots(
                pager = {
                    key(request.video.bvid, request.video.aid) {
                        VideoScreenPager(request, presentation, pager, inlineLayout, holders.ui,
                            holders.description, content, actions, events.onBrowseRelated)
                    }
                },
                player = { viewport -> VideoDetailPlayerWindow(content, presentation, events, inlineLayout,
                    viewport, holders.ui, actions, holders.metadata, scope, holders.controllers.detail.continuation) },
                loading = { modifier, color -> TeakLoading(modifier = modifier, color = color) },
                togglePlayback = background::togglePlayPause, accentColor = AppAccent, playIcon = TeakIcon.PlayerPlay,
                onBack = { actions.leaveVideo() }, onHome = { actions.openHome() },
            ))
    }
}

@Composable
private fun MonthlyChargeDialog(mid: Long) {
    val context = LocalContext.current
    val visible = rememberSaveable { mutableStateOf(true) }
    val dismiss = { visible.value = false }
    AlertDialog(show = visible.value, onDismissRequest = dismiss,
        miuixTitle = "开通包月充电后可观看完整视频",
        dismissButton = { TextButton(onClick = dismiss, miuixText = "取消") { Text("取消") } },
        confirmButton = {
            TextButton(onClick = {
                dismiss()
                runCatching { openInAppWebPage(context, "https://member.bilibili.com/mall/upower-pay?mid=$mid&oid=$mid") }
                    .onFailure { context.showToast("无法打开浏览器") }
            }, miuixText = "开通", primary = true) { Text("开通") }
        })
}
