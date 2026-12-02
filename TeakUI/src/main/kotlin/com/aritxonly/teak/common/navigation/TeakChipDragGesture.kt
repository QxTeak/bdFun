package com.aritxonly.teak.common.navigation

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import kotlin.math.abs
import kotlin.math.sign

internal fun Modifier.elasticChipDrag(
    motion: TeakElasticChipMotion,
    onCommit: (Any) -> Unit,
): Modifier = pointerInput(motion) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val velocity = VelocityTracker()
        velocity.addPosition(down.uptimeMillis, down.position)
        var captured = false
        try {
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                val delta = change.position - down.position
                if (!change.pressed) {
                    if (captured) {
                        change.consume()
                        velocity.addPosition(change.uptimeMillis, change.position)
                        motion.dragBy(delta.x.pastTouchSlop(slop))
                        motion.finishDrag(velocity.calculateVelocity().x)?.let(onCommit)
                    }
                    break
                }
                if (change.isConsumed) break
                if (!captured) {
                    if (abs(delta.y) > slop && abs(delta.y) > abs(delta.x)) break
                    if (abs(delta.x) <= slop) continue
                    // 未抓住当前或相邻胶囊时，把手势留给横向滚动容器。
                    if (!motion.tryStartDrag(down.position.x, delta.x)) break
                    captured = true
                }
                velocity.addPosition(change.uptimeMillis, change.position)
                motion.dragBy(delta.x.pastTouchSlop(slop))
                change.consume()
            }
        } finally {
            if (captured && motion.dragging) motion.cancelDrag()
        }
    }
}

private fun Float.pastTouchSlop(slop: Float): Float = (abs(this) - slop).coerceAtLeast(0f) * sign
