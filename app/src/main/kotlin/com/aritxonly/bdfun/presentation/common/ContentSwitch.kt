package com.aritxonly.bdfun.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.Scale203
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 标签和请求立即切换。仅保留上一份列表引用，出场结束即释放，不复制卡片或创建第二个列表。 */
internal class ContentSwitch<T>(key: Any, initial: T) {
    var displayedKey by mutableStateOf(key)
    var previous = initial
    var switching by mutableStateOf(false)
    private var progress by mutableFloatStateOf(1f)
    private var exiting by mutableStateOf(false)
    private var start = FloatArray(Layers)
    private var startTranslation = FloatArray(Layers)
    // 入场位移直接使用一镜到底的弹簧；记录每层当前值，连点折返时不跳变。
    private val entryTranslation = mutableStateListOf<Float>().apply {
        repeat(Layers) { add(0f) }
    }

    fun visibility(index: Int): Float {
        val layer = index.coerceIn(0, Layers - 1)
        val fraction = switchVisibility(progress, layer, exiting)
        val from = start[layer]
        return if (exiting) from * fraction else from + (1f - from) * fraction
    }

    fun translation(index: Int): Float {
        val layer = index.coerceIn(0, Layers - 1)
        return if (exiting) {
            exitTranslation(progress, layer, startTranslation[layer])
        } else {
            entryTranslation[layer]
        }
    }

    suspend fun move(exit: Boolean) {
        // 连点时逐层记录当前的位置和透明度，反向时不跳到上一段的起点。
        val current = FloatArray(Layers) { visibility(it) }
        val currentTranslation = FloatArray(Layers) { translation(it) }
        val visibilityDone = current.all { it == if (exit) 0f else 1f }
        val translationDone = exit || currentTranslation.all { it == 0f }
        if (visibilityDone && translationDone) return
        start = current
        startTranslation = currentTranslation
        exiting = exit
        progress = if (exit) 1f else 0f
        if (exit) {
            animate(progress, 0f, animationSpec = tween(136, easing = LinearEasing)) { value, _ ->
                progress = value
            }
            return
        }
        for (layer in 0 until Layers) entryTranslation[layer] = currentTranslation[layer]
        coroutineScope {
            launch {
                animate(progress, 1f, animationSpec = tween(252, easing = LinearEasing)) { value, _ ->
                    progress = value
                }
            }
            for (layer in 0 until Layers) {
                launch {
                    if (layer > 0) delay(layer * EntryStaggerMs)
                    animate(
                        initialValue = currentTranslation[layer],
                        targetValue = 0f,
                        animationSpec = Scale203.spec(open = true),
                    ) { value, _ -> entryTranslation[layer] = value }
                    entryTranslation[layer] = 0f
                }
            }
        }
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
private const val EntryStaggerMs = 24L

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

/** 退场位移：保留反向连点时从当前位移继续滑下，不额外叠加回弹。 */
internal fun exitTranslation(progress: Float, index: Int, from: Float): Float {
    val t = layerProgress(progress, index, true)
    return from + (1f - from) * t * t
}

internal fun Modifier.contentSwitchItem(motion: ContentSwitch<*>, index: Int): Modifier = graphicsLayer {
    val visible = motion.visibility(index)
    val layer = index.coerceIn(0, Layers - 1)
    alpha = visible * visible
    translationY = motion.translation(index) * (32 + layer * 3).dp.toPx()
}
