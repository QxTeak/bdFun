package com.aritxonly.bdfun

import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.compose.ui.graphics.toArgb

/**
 * 需要「非小米退出动画」的 Activity 基类。
 *
 * 视频页、动态详情页的退出流程完全一致：先抓一帧交给源页面，再真正 finish。
 * 抽到这里，避免每个页面各抄一份 finish 守卫（漏一处就会出现有的页面能收、有的不能收）。
 * 小米机型或没有起飞点时 [OneTakeExit.begin] 返回 false，保持系统原行为。
 */
abstract class OneTakeExitActivity : BdFunActivity() {

    private var handoffInFlight = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppGraph.ensure(applicationContext)
        syncOneTakeWindowBackground()
    }

    override fun onResume() {
        super.onResume()
        syncOneTakeWindowBackground()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncOneTakeWindowBackground()
    }

    internal fun usesDarkPageTheme(): Boolean = when (AppGraph.settings.darkMode) {
        1 -> false
        2 -> true
        else -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    }

    internal fun oneTakeWindowBackgroundColor(): Int = appPageBackground(usesDarkPageTheme()).toArgb()

    internal fun syncOneTakeWindowBackground() {
        // 厂商合成器可能在 Compose 页面之外露出窗口底色。
        val color = oneTakeWindowBackgroundColor()
        if ((window.decorView.background as? ColorDrawable)?.color != color) {
            window.setBackgroundDrawable(ColorDrawable(color))
        }
    }

    override fun finish() {
        if (isFinishing) {
            finishNow()
            return
        }
        if (handoffInFlight) return
        syncOneTakeWindowBackground()
        OplusOneTake.prepareFinish(this)
        handoffInFlight = true
        val started = OneTakeExit.begin(this) {
            handoffInFlight = false
            finishNow()
        }
        if (!started) {
            handoffInFlight = false
            finishNow()
        }
    }

    override fun onDestroy() {
        OplusOneTake.targetDestroyed(this)
        super.onDestroy()
    }

    internal fun finishWithoutOneTake() { finishNow() }

    private fun finishNow() {
        super.finish()
    }
}
