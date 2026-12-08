package com.aritxonly.teak.common.navigation

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.TeakTab
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.FloatingNavigationBarItem

/** bdFun 的动态角标和可拖动唱片需要 COUI 底栏的原生角标与扩展插槽。 */
@Composable
fun TeakColorDock(
    tabs: List<TeakTab>,
    items: List<TeakFloatingTabItem>,
    selectedKey: String,
    onSelect: (TeakFloatingTabItem) -> Unit,
    selectedColor: Color,
    expansion: (@Composable () -> Unit)? = null,
) {
    val defaults = FloatingNavigationBarDefaults
    val width = defaults.HorizontalPadding * 2 + defaults.ItemMaxWidth * tabs.size +
        defaults.ItemSpacing * (tabs.size - 1) +
        if (expansion == null) 0.dp else defaults.ExpansionSlotSize + defaults.ExpansionSpacing
    FloatingNavigationBar(
        modifier = Modifier.width(width),
        horizontalOutSidePadding = 0.dp,
        defaultWindowInsetsPadding = false,
        expansion = expansion,
    ) {
        tabs.forEachIndexed { index, tab ->
            val item = items[index]
            val badge = when (item.badge) {
                null -> null
                "" -> 0
                "99+" -> 100
                else -> item.badge.toIntOrNull()
            }
            FloatingNavigationBarItem(
                selected = selectedKey == tab.key, onClick = { onSelect(item) },
                icon = tab.icon, label = tab.label, enabled = item.enabled, badge = badge,
                colors = defaults.itemColors(selectedColor = selectedColor),
            )
        }
    }
}
