package com.aritxonly.bdfun.ui

import androidx.compose.animation.core.animate
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.Scale203
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.sin

/** 标签和请求立即切换。仅保留上一份列表引用，出场结束即释放，不复制卡片或创建第二个列表。 */
internal class ContentSwitch<T>(key: Any, initial: T) {
    var displayedKey by mutableStateOf(key)
    var previous = initial
    var switching by mutableStateOf(false)
    private var progress by mutableFloatStateOf(1f)
    private var exiting by mutableStateOf(false)
    private var start = FloatArray(Layers)
    private var startTranslation = FloatArray(Layers)

    fun visibility(index: Int): Float {
        val layer = index.coerceIn(0, Layers - 1)
        val fraction = switchVisibility(progress, layer, exiting)
        val from = start[layer]
        return if (exiting) from * fraction else from + (1f - from) * fraction
    }

    fun translation(index: Int): Float {
        val layer = index.coerceIn(0, Layers - 1)
        return switchLayerTranslation(
            layerProgress(progress, layer, exiting),
            exiting,
            startTranslation[layer],
        )
    }

    suspend fun move(exit: Boolean) {
        // 连点时逐层记录当前的位置和透明度，反向时不跳到上一段的起点。
        val current = FloatArray(Layers) { visibility(it) }
        val currentTranslation = FloatArray(Layers) { translation(it) }
        if (current.all { it == if (exit) 0f else 1f }) return
        start = current
        startTranslation = currentTranslation
        exiting = exit
        progress = if (exit) 1f else 0f
        animate(progress, if (exit) 0f else 1f, animationSpec = tween(
            durationMillis = if (exit) 136 else Scale203.WINDOW_OPEN_MS.toInt(), easing = LinearEasing,
        )) { value, _ -> progress = value }
    }
}

internal val LocalContentSwitch = androidx.compose.runtime.staticCompositionLocalOf<ContentSwitch<*>?> { null }

internal class SwitchedContent<T>(val value: T, val motion: ContentSwitch<T>, val outgoing: Boolean) {
    val switching get() = outgoing || motion.switching
}

@Composable
internal fun <T> rememberContentSwitch(
    key: Any, value: T, ready: Boolean = true, beforeEnter: suspend () -> Unit = {},
): SwitchedContent<T> {
    val state = remember { ContentSwitch(key, value) }
    val latestReady by rememberUpdatedState(ready)
    val prepare by rememberUpdatedState(beforeEnter)
    val outgoing = state.displayedKey != key
    if (!outgoing) SideEffect { state.previous = value }
    LaunchedEffect(key) {
        if (state.displayedKey != key) {
            state.switching = true
            state.move(exit = true)
            state.displayedKey = key
        }
        if (state.switching) {
            snapshotFlow { latestReady }.first { it }
            prepare()
            state.move(exit = false)
            state.switching = false
        }
    }
    return SwitchedContent(if (outgoing) state.previous else value, state, outgoing)
}

private const val Layers = 6
private const val LayerDelay = .096f
private const val LayerSpan = .52f
private const val ReboundStart = .45f
private const val ReboundStrength = .07f

private fun layerProgress(progress: Float, index: Int, exiting: Boolean): Float {
    val delay = index.coerceIn(0, Layers - 1) * LayerDelay
    val elapsed = if (exiting) 1f - progress else progress
    return ((elapsed - delay) / LayerSpan).coerceIn(0f, 1f)
}

// 相邻层入场错开约 24ms，末层随第六层一起完成。进度只在绘制阶段读取。
internal fun switchVisibility(progress: Float, index: Int, exiting: Boolean): Float {
    val t = layerProgress(progress, index, exiting)
    return if (exiting) 1f - t * t else 1f - (1f - t) * (1f - t)
}

/**
 * 位移系数：正数向下让位，负数越过落点向上回弹。
 * 采用一镜到底的 360ms 收尾节奏，回弹压到约 1dp 并留出更长的柔和回落。
 */
internal fun switchLayerTranslation(t: Float, exiting: Boolean, from: Float): Float {
    val progress = t.coerceIn(0f, 1f)
    if (exiting) return from + (1f - from) * progress * progress
    if (progress == 0f) return from
    if (progress == 1f) return 0f
    val rise = from * (1f - progress) * (1f - progress)
    val rebound = ((progress - ReboundStart) / (1f - ReboundStart)).coerceIn(0f, 1f)
    val wave = sin(rebound * PI).toFloat()
    return rise - wave * wave * ReboundStrength
}

internal fun switchTranslation(progress: Float, index: Int, exiting: Boolean): Float =
    switchLayerTranslation(
        layerProgress(progress, index, exiting),
        exiting,
        from = if (exiting) 0f else 1f,
    )

internal fun Modifier.contentSwitchItem(motion: ContentSwitch<*>, index: Int): Modifier = graphicsLayer {
    val visible = motion.visibility(index)
    val layer = index.coerceIn(0, Layers - 1)
    alpha = visible * visible
    translationY = motion.translation(index) * (32 + layer * 3).dp.toPx()
}
