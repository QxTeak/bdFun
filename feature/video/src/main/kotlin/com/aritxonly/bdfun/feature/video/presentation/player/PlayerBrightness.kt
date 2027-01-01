package com.aritxonly.bdfun.ui

import android.app.Activity
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.Settings
import android.view.Window
import android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
import java.util.WeakHashMap

/** Android 传统亮度设置中 0 是关屏，1..255 对应窗口亮度 0..1。 */
internal fun legacyWindowBrightness(raw: Int): Float =
    ((raw - 1f) / 254f).coerceIn(0f, 1f)

fun currentBrightness(activity: Activity?): Float {
    val window = activity?.window ?: return 0.5f
    val explicit = window.attributes.screenBrightness
    if (explicit in 0f..1f) return explicit
    // 只在手势开始时读一次。系统滑块的感知百分比不能直接作为窗口的原始值。
    if (Build.VERSION.SDK_INT >= 37 && Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.CINNAMON_BUN_2) {
        val display = window.decorView.display
        if (display != null) {
            val raw = runCatching {
                activity.getSystemService(DisplayManager::class.java)
                    ?.getBrightness(display.displayId, DisplayManager.BRIGHTNESS_UNIT_RAW)
            }.getOrNull()
            if (raw != null && raw in 0f..1f) return raw
        }
    }
    val level = Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
    return legacyWindowBrightness(level)
}

// 仅主线程访问。第一次实际拖动时保留原值，后续手势不能覆盖这个基准。
private class BrightnessSession(val baseline: Float) {
    var restoring = false
}

private val sessions = WeakHashMap<Window, BrightnessSession>()

fun applyBrightness(activity: Activity?, value: Float, displacement: Float, dragBase: Float) {
    if (activity == null || activity.isDestroyed || activity.isFinishing ||
        !activity.hasWindowFocus() || activity.isInPictureInPictureMode || !value.isFinite()) return
    val window = activity.window
    val params = window.attributes
    if (displacement == 0f && params.screenBrightness < 0f) return
    val next = value.coerceIn(0f, 1f)
    if (params.screenBrightness == next) return
    val session = sessions[window]
    if (session == null || session.restoring) sessions[window] = BrightnessSession(dragBase)
    params.screenBrightness = next
    window.attributes = params
}

fun Window.releaseVideoBrightness() {
    val session = sessions[this] ?: return
    if (session.restoring) return
    session.restoring = true
    // 部分系统会沿用窗口最后一次亮度。先让原亮度随窗口提交一帧，再撤销覆盖。
    // 不写全局设置，不切换自动亮度。重复的退出回调和下一视频的新手势互不干扰。
    val view = decorView
    fun release() {
        if (sessions[this] !== session) return
        sessions.remove(this)
        attributes = attributes.apply { screenBrightness = BRIGHTNESS_OVERRIDE_NONE }
    }
    if (!view.isAttachedToWindow || !view.isShown || attributes.screenBrightness == session.baseline) {
        release()
        return
    }
    attributes = attributes.apply { screenBrightness = session.baseline }
    android.view.Choreographer.getInstance().postFrameCallback {
        android.view.Choreographer.getInstance().postFrameCallback { release() }
    }
}
