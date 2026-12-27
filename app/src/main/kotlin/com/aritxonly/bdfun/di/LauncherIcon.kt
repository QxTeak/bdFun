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

// 桌面入口都是真实 Activity（见 LauncherActivities），不用 activity-alias：
// HyperOS 桌面不会给 alias 应用主题单色图标。原版图标单独覆盖配色。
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
    // 动态配色沿用默认桌面入口；桌面开启主题图标时由系统给单色层着色。
    val selected = if (legacy) launcherColors.lastIndex else style.takeIf { it in 0..3 } ?: 0
    val pm = context.packageManager
    try {
        val changes = launcherColors.mapIndexedNotNull { index, color ->
            // 清单相对类名按 namespace 展开，安装包名可能带 .debug 后缀或由 -Ppkg 改写。
            val component = ComponentName(context, "com.aritxonly.bdfun.Launcher$color")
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
