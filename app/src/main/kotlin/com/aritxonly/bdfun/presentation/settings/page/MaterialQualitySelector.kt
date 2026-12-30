package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.settings.Setting
import com.aritxonly.bdfun.core.model.settings.SettingValue
import com.aritxonly.bdfun.feature.settings.application.indexedOptionIndex
import com.aritxonly.teakui.TeakSegmentedBar
import com.aritxonly.teakui.settings.TeakSettingsDropdownRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 保留云控过滤后的选项与已有选择，避免将未开放选项显示成已选中。 */
@Composable
internal fun MaterialQualitySelector(
    entry: Setting,
    original: Setting,
    value: SettingValue,
    onSelect: (SettingValue) -> Unit,
) {
    val selected = indexedOptionIndex(entry, value, fallback = -1)
    val description = when ((value as? SettingValue.Number)?.value) {
        0 -> "关闭玻璃材质，优先保持流畅"
        2 -> "保留完整玻璃效果"
        else -> "平衡玻璃效果与性能"
    }
    if (selected < 0 || entry.options.size < 2) {
        val closed = original.options.firstOrNull { it.value == value }?.title
        TeakSettingsDropdownRow(entry.title, description, entry.options.map { it.title }, selected,
            onSelected = { onSelect(entry.options[it].value) }, closedValue = closed)
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
        Text(entry.title, fontSize = 16.sp,
            color = MiuixTheme.colorScheme.onBackground)
        TeakSegmentedBar(entry.options.map { it.title }, selected,
            { onSelect(entry.options[it].value) }, Modifier.fillMaxWidth().padding(top = 10.dp),
            fullWidth = true)
        Text(description, modifier = Modifier.padding(top = 8.dp),
            fontSize = MiuixTheme.textStyles.body2.fontSize,
            color = MiuixTheme.colorScheme.onBackgroundVariant)
    }
}
