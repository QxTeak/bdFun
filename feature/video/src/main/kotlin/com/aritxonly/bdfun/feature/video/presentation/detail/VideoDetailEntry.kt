package com.aritxonly.bdfun.ui

import androidx.compose.foundation.pager.PagerState
import com.aritxonly.bdfun.feature.video.presentation.observeVideoFeatureState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue

/**
 * 进全屏后延迟多久再升级清晰度。
 *
 * 转屏 + 全屏布局重排大约 300~500ms；留出余量让播放器和弹幕层先稳定下来，
 * 避免「布局重建 + 播放源重建」挤在同一帧里。暂停时不等这个延时。
 */
private const val FullscreenQualityUpgradeDelayMs = 900L

@Composable
fun VideoDetailEntry(
    isLoggedIn: () -> Boolean, request: VideoScreenRequest, presentation: VideoScreenPresentation, events: VideoScreenEvents,
    pager: PagerState, ports: VideoDetailScreenPorts,
) {
    val holders = rememberVideoScreenStateHolders(request, ports.state)
    // 稍后再看入口：按当前 bvid 取本地合集，塞进详情后选集/连播都走合集系统。
    val localCollection = ports.localCollectionFor(request.video.bvid)
    androidx.compose.runtime.LaunchedEffect(request.video.bvid, localCollection.first) {
        holders.controllers.detail.setLocalCollection(localCollection.first, localCollection.second)
    }
    val collected = observeVideoFeatureState(holders.controllers.detail, holders.controllers.selection,
        holders.controllers.interaction, holders.metadata)
    val (detail, selection, interaction, metadata) = collected
    // 只更新当前标识；真正退出时仍由 Activity 清理读取缓存。
    LaunchedEffect(selection.bvid) { ports.publishBvid(selection.bvid) }
    // Tab 在 Activity 覆盖层里，拿不到 read.detail，评论数只能单向发布出去。
    // 换集/PGC 换集/缓存恢复都会替换 detail，这里跟着刷。
    val commentCount = detail.detail?.reply ?: 0L
    LaunchedEffect(commentCount) { events.onCommentCount(commentCount) }
    val playing by holders.ui.playing
    val qualities = detail.playInfo?.qualities.orEmpty()
    val selectedQuality = if (selection.autoQuality) {
        // 自动档只按「这个视频 + 这组清晰度 + 当前是否自动」算一次。
        // 每次重组都按系统瞬时带宽重算，弱网抖动时会把正在看的档位自动改掉
        // （每改一次都要重起播放源），表现就是播着播着突然转回 720P。
        remember(selection.bvid, qualities, selection.autoQuality) {
            ports.automaticQuality.select(qualities)
        }
    } else {
        qualities.firstOrNull { it.id == selection.quality } ?: qualities.firstOrNull()
    }
    // 手动选的清晰度一律照用，半屏也不再偷偷压到 720P。
    // 720P 上限只留给「自动」档：自动档在小窗里没必要拉 4K/HDR，全屏后仍会升级。
    // 全屏延迟 900ms 升级只对自动档生效；暂停时没有声音，可以立即升级。
    // 初值取当前是否全屏：全屏里切下一集/自动连播时已经是全屏，不能再按半屏压一次 720P。
    var enteredFullscreen by remember(selection.bvid) { mutableStateOf(presentation.fullscreen) }
    LaunchedEffect(presentation.fullscreen, selection.bvid, playing, selection.autoQuality) {
        if (!selection.autoQuality || !presentation.fullscreen || enteredFullscreen) return@LaunchedEffect
        if (!playing) {
            // 暂停时没有声音，换源听不出来，可以立刻升级。
            enteredFullscreen = true
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(FullscreenQualityUpgradeDelayMs)
        enteredFullscreen = true
    }
    val quality = com.aritxonly.bdfun.core.domain.resolvePlaybackQuality(
        selection.autoQuality, enteredFullscreen, selectedQuality, qualities,
    )
    // 用当前清晰度的真实宽高比判断竖屏视频；读不到就按原来的 16:9 处理。
    val videoAspectRatio = quality?.let { q ->
        if (q.width > 0 && q.height > 0) q.width.toFloat() / q.height.toFloat() else null
    }
    val inlineLayout = rememberVideoInlineLayout(selection.bvid, playing, pager.currentPage,
        presentation.paneLayout, presentation.immersiveStatusBar, presentation.statusBarTop, ports.collapse,
        videoAspectRatio)
    val scope = rememberCoroutineScope()
    val actions = rememberVideoDetailActions(isLoggedIn, request, holders, scope, events.onBack, ports.actionHost)
    val content = VideoScreenContent(request.video, detail, selection, interaction, metadata, quality, isLoggedIn())
    BindVideoDetailEffects(request, content, holders, actions, pager, ports.load, ports.effects, presentation.autoRotate)
    ports.slots.layout(VideoDetailLayoutContent(request, presentation, events, pager, inlineLayout,
        holders, content, actions, scope))
    ports.slots.sheets(holders.ui, interaction, actions)
}
