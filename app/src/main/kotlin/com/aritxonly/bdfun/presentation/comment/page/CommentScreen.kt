package com.aritxonly.bdfun.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import kotlinx.coroutines.launch

@Composable
internal fun CommentScreen(
    request: CommentScreenRequest, onBack: () -> Unit,
    layout: CommentScreenLayout = CommentScreenLayout(), header: CommentScreenHeader? = null,
    showCommentCount: Boolean = true,
) {
    val runtime = rememberCommentPageRuntime(request)
    CommentPageEffects(runtime, layout)
    if (layout.scrollTop) RegisterScrollTop(runtime.listState, "comment")
    if (layout.trackBackProgress) TrackTeakPageScroll(runtime.listState)
    if (!layout.bare) BackHandler(onBack = onBack)
    val fullscreenProgress = if (LocalFullscreenCommentPanel.current) {
        rememberCommentThreadProgress(runtime.ui.replySheetVisible && !layout.playerFullscreen)
    } else null
    Box(Modifier.fillMaxSize()) {
        if (fullscreenProgress == null) {
            CommentPageList(runtime, layout, header, showCommentCount)
        } else if (fullscreenProgress.value < 0.55f) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                val progress = fullscreenProgress.value
                alpha = (1f - progress / 0.52f).coerceIn(0f, 1f)
                translationY = -6.dp.toPx() * progress
            }) { CommentPageList(runtime, layout, header, showCommentCount) }
        }
        CommentMenu(runtime.menu, LocalVideoPageState.current.dependencies.comments.session.value?.mid ?: 0L)
        CommentPageThread(runtime, layout, fullscreenProgress)
    }
}

@Composable
private fun CommentPageList(
    runtime: CommentPageRuntime, layout: CommentScreenLayout, header: CommentScreenHeader?, showCommentCount: Boolean,
) {
    val state by key(runtime.list) { runtime.list.state.collectAsState() }
    val ui = runtime.ui
    // 播放器页面才提供 seek 端口；动态详情等没有播放器时不标时间点。
    val seek = LocalVideoPageState.current.seekAction
    CommentListView(
        state = CommentListViewState(state.items, state.total, state.loading, state.loadingMore, state.end,
            state.error?.messageOr("评论加载失败"), state.query.sortHot, ui.highlightRpid, ui.disliked,
            ui.flashSeq),
        layout = CommentListViewLayout(layout.bare, runtime.request.title, layout.topInset,
            layout.bottomPadding, layout.showLoading, header, layout.flatList, layout.compactHeaderSpacing,
            layout.immersiveStatusBar, showCommentCount = showCommentCount),
        actions = CommentListViewActions(
            onSort = { runtime.scope.launch { runtime.list.reset(state.query.copy(sortHot = !state.query.sortHot)) } },
            onLike = runtime::toggleLike,
            onDislike = { ui.disliked[it.rpid] = ui.disliked[it.rpid] != true },
            onReply = runtime::startReply,
            onMenu = { item, state, point -> runtime.menu.open(item, state, point) },
            onOpenReplies = runtime::openReplySheet,
            onSeek = seek?.let { action -> { seconds: Int -> action(seconds * 1000L) } },
            repliesCollapsed = ui::allRepliesCollapsed,
            onToggleAllReplies = ui::toggleAllReplies,
            isRepliesCollapsed = ui::isRepliesCollapsed,
            onToggleReplies = ui::toggleReplies,
        ),
        listState = runtime.listState,
    )
}
