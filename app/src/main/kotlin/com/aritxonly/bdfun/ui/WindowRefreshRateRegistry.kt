package com.aritxonly.bdfun.ui

import android.view.Window
import com.aritxonly.bdfun.core.domain.WindowRefreshRateArbiter
import java.util.WeakHashMap

/** 一个 Activity 窗口对应一个状态机，窗口销毁后可被回收。 */
internal object WindowRefreshRateRegistry {
    private val arbiters = WeakHashMap<Window, WindowRefreshRateArbiter>()

    fun of(window: Window): WindowRefreshRateArbiter = synchronized(arbiters) {
        arbiters.getOrPut(window) { WindowRefreshRateArbiter() }
    }
}
