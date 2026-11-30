package com.aritxonly.bdfun.feature.home.presentation

import androidx.compose.foundation.layout.BoxWithConstraints

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.VideoItem

@Composable
fun HomeScreen(
    state: HomeFeedState,
    onOpenVideo: (VideoItem) -> Unit,
    cardStyle: Int = 0,
    autoPlay: HomeLargeCardAutoPlay = HomeLargeCardAutoPlay(),
    host: HomePresentationHost,
    interactive: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val ui = remember { HomePresentationStateHolder() }
    val pullHaptic = rememberPullRefreshHaptic()
    val pull = PullRefreshSession(
        thresholdPx = with(density) { 88.dp.toPx() },
        maxPullPx = with(density) { 260.dp.toPx() },
        density = density,
        onThreshold = pullHaptic,
        currentOffset = { ui.pullOffset },
        onPull = { px, dp, fraction ->
            ui.pullOffset = px
            state.pullOffsetDp = dp
            state.pullFraction = fraction
        },
        canScrollBackward = { state.gridState.canScrollBackward },
        isRefreshing = { state.refreshing || state.loading },
        onRefresh = {
            state.pullFraction = 1f
            state.refresh()
        },
        onCanceled = { state.pullFraction = 0f },
    )
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val largeCards = cardStyle == 1
    HomeInstanceEffect(host)
    HomeFeedEffects(state, ui, pull)
    HomeExposureEffect(state, interactive && ui.actionVideo == null)
    HomeLargeCardAutoPlayEffect(state, ui, enabled = largeCards && autoPlay.enabled && interactive)
    val refreshConnection = remember(state) { pull.connection() }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (ui.pressPoint != androidx.compose.ui.geometry.Offset.Zero) {
            com.aritxonly.teak.common.navigation.TeakMorphPointAnchor(ui.pointMenuState, ui.pressPoint)
        }
        androidx.compose.runtime.CompositionLocalProvider(
            LocalHomeBlurredBvids provides state.blurredBvids,
            LocalHomeUndoAction provides state::undoDismiss,
            LocalHomeUndoMessages provides state.undoMessages,
        ) {
            HomeVideoGrid(
                state, largeCards, autoPlay,
                maxWidth, maxHeight, statusBarTop,
                ui, refreshConnection, scope, onOpenVideo, host,
            )
            HomeFeedStatus(state, scope, host)
        }
    }
    androidx.compose.runtime.LaunchedEffect(ui.openPointMenu, state.menuVideo) {
        if (ui.openPointMenu) {
            androidx.compose.runtime.withFrameNanos { }
            androidx.compose.runtime.withFrameNanos { }
            ui.pointMenuState.openWithAnchorCopy(false)
            ui.openPointMenu = false
        }
    }
}

@Composable
private fun HomeInstanceEffect(host: HomePresentationHost, interactive: Boolean = true) {
    androidx.compose.runtime.DisposableEffect(Unit) {
        host.onEnter()
        onDispose {
            host.onExit()
        }
    }
}
