package com.aritxonly.bdfun

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.ViewGroup
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInput
import kotlin.math.abs

internal fun Instrumentation.verifyLibrarySlide() {
    val result = runCatching {
        val source = startActivitySync(Intent(targetContext, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        val previous = AppGraph.settings.predictiveBackEnabled
        try {
            runOnMainSync { AppGraph.settings.predictiveBackEnabled = true }
            SystemClock.sleep(1500)
            listOf(SettingsActivity::class.java, LibraryActivity::class.java, HistoryActivity::class.java, WatchLaterActivity::class.java, HelpActivity::class.java).joinToString { type ->
                val monitor = addMonitor(type.name, null, false)
                runOnMainSync {
                    source.startActivity(Intent(source, type))
                }
                val target = waitForMonitorWithTimeout(monitor, 5000) as BdFunActivity
                SystemClock.sleep(1600)
                val root = target.findViewById<ViewGroup>(android.R.id.content)
                val page = root.getChildAt(0)
                val origin = source.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
                val input = object : NavigationEventInput() {
                    fun event(x: Float) = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT,
                        touchX = x, touchY = 500f, progress = .98f)
                    fun swipe() {
                        dispatchOnBackStarted(event(5f))
                        dispatchOnBackProgressed(event(5f + root.width * .1f))
                    }
                    fun cancel() = dispatchOnBackCancelled()
                    fun commit() = dispatchOnBackCompleted()
                }
                runOnMainSync { target.navigationEventDispatcher.addInput(input); input.swipe() }
                waitForIdleSync()
                val distance = abs(page.translationX) / root.width
                check(page.clipToOutline && root.getChildAt(0).alpha in 0.44f..0.46f && abs(origin.translationX) > 1f) { "corner/dim ${type.name}" }
                runOnMainSync { input.cancel() }
                SystemClock.sleep(950)
                check(abs(distance - .1f) < .002f && abs(page.translationX) < 1f && origin.translationX == 0f && !target.isFinishing) {
                    "${type.name} distance=$distance cancel=${page.translationX}"
                }
                runOnMainSync { input.swipe(); input.commit(); target.navigationEventDispatcher.removeInput(input) }
                val previousPage = source.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
                val start = SystemClock.uptimeMillis()
                while (!source.hasWindowFocus() && SystemClock.uptimeMillis() - start < 1100) SystemClock.sleep(5)
                val focus = SystemClock.uptimeMillis() - start
                val shift = previousPage.translationX
                check(source.hasWindowFocus() && abs(shift) > .1f) { "no live handoff ${type.name} focus=$focus shift=$shift" }
                SystemClock.sleep(1100)
                check(previousPage.translationX == 0f && previousPage.alpha == 1f)
                check(target.isFinishing && source.hasWindowFocus()) { "commit ${type.name}" }
                "${type.simpleName} distance=$distance focus=$focus shift=$shift cancel+commit OK"
            }
        } finally {
            runOnMainSync { AppGraph.settings.predictiveBackEnabled = previous; source.finish() }
        }
    }
    finish(if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED,
        Bundle().apply { putString("stream", result.fold({ "OK $it" }, { it.stackTraceToString() })) })
}
