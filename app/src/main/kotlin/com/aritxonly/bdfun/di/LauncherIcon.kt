package com.aritxonly.bdfun.di

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.aritxonly.bdfun.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch

// 与清单中的默认值一致。系统动态配色交由桌面渲染 monochrome。
private val launcherColors = listOf("Pink", "Blue", "Orange", "Green", "Legacy")

// 部分桌面会移除以旧别名启动的任务。整个应用不可见后才切换，避免打断前台设置页。
internal fun CoroutineScope.observeLauncherIcon(context: Context, settings: SettingsStore) = launch(Dispatchers.Main.immediate) {
    val lifecycle = ProcessLifecycleOwner.get().lifecycle
    val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_STOP) {
            val appearance = settings.repository.appearance
            val style = appearance.colorStyle
            val legacy = appearance.legacyLauncherIcon
            launch(Dispatchers.IO) { syncLauncherIcon(context, style, legacy) }
        }
    }
    lifecycle.addObserver(observer)
    try {
        awaitCancellation()
    } finally {
        lifecycle.removeObserver(observer)
    }
}

private fun syncLauncherIcon(context: Context, style: Int, legacy: Boolean) {
    val selected = if (legacy) launcherColors.lastIndex else style.takeIf { it in 0..3 } ?: 0
    val pm = context.packageManager
    try {
        val changes = launcherColors.mapIndexedNotNull { index, color ->
            val component = ComponentName(context, "${context.packageName}.Launcher$color")
            val desired = when {
                selected == 0 || (index != 0 && index != selected) -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                index == selected -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            if (pm.getComponentEnabledSetting(component) == desired) null
            else PackageManager.ComponentEnabledSetting(component, desired, PackageManager.DONT_KILL_APP)
        }
        if (changes.isNotEmpty()) pm.setComponentEnabledSettings(changes)
    } catch (error: SecurityException) {
        Log.w("LauncherIcon", "系统拒绝切换桌面图标", error)
    } catch (error: IllegalArgumentException) {
        Log.w("LauncherIcon", "无法切换桌面入口", error)
    }
}
