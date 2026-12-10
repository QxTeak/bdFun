package com.aritxonly.teak.common.navigation

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween

// 文件管理 ViewPager 的 350 ms 与 DecelerateInterpolator(1.5f)。
const val TeakPageSwitchDurationMs = 350

val TeakPageSwitchEasing: Easing = Easing { fraction ->
    val remaining = 1f - fraction
    1f - remaining * remaining * remaining
}

fun TeakPageSwitchSpec(): AnimationSpec<Float> = PageSwitchSpec

/**
 * 共享同一个 spec 实例：pager 在滚动时每帧都会重组，
 * 每次 `tween()` 新对象会让 `PagerDefaults.flingBehavior` 的 remember 失效。
 */
private val PageSwitchSpec: AnimationSpec<Float> =
    tween(durationMillis = TeakPageSwitchDurationMs, easing = TeakPageSwitchEasing)
