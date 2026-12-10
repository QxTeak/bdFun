package com.aritxonly.bdfun

import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.TeakBareTheme
import com.aritxonly.teakui.*

/** 仅测试包使用的状态对照。游客可以检查危险按钮配色，点击不会执行账号操作。 */
internal fun showOriginControls(activity: SettingsActivity) {
    activity.setContent {
        CompositionLocalProvider(LocalTeakThemeMode provides ThemeMode.Origin) {
            TeakBareTheme(AppGraph.settings) { _, _ ->
                TeakListPage("组件预览") {
                    section("开关") {
                        Toggle("开启", true, {})
                        Toggle("关闭", false, {})
                    }
                    item {
                        Column(Modifier.fillMaxWidth().padding(top = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TeakButton(PresetButton("删除", PresetButtonRole.ERROR) {}, Modifier.fillMaxWidth())
                            TeakButton(PresetButton("取消", PresetButtonRole.NORMAL) {}, Modifier.fillMaxWidth())
                            TeakButton("继续", {}, Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}
