package com.aritxonly.teak.common.navigation

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring

fun TeakPageSwitchSpec(): AnimationSpec<Float> = PageSwitchSpec

// 小米时钟 OriginalViewPager 的 SpringScroller 使用阻尼比 0.9、周期 0.35 秒。
// SpringOperator 的张力公式是 (2π / 周期)²；Compose spring 使用相同的单位质量模型。
private val PageSwitchSpec: AnimationSpec<Float> =
    spring(dampingRatio = 0.9f, stiffness = 322.27f)
