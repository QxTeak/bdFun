package com.aritxonly.bdfun

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick as semanticsClick
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.systemMaterial
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import com.aritxonly.teakui.material.TeakGlassIconButton
import com.aritxonly.teakui.navigation.TeakFloatingTabBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Search

@Composable
internal fun MainBottomSearchButton(alpha: Float, onClick: () -> Unit) {
    val icon: @Composable () -> Unit = {
        Icon(MiuixIcons.Regular.Search, contentDescription = "搜索", tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(TeakFloatingTabBarDefaults.DetachedIconSize))
    }
    val bounds = Modifier.graphicsLayer { this.alpha = alpha }
    if (LocalTeakThemeMode.current in setOf(ThemeMode.Color, ThemeMode.Origin)) {
        // 点击与滑动由堆叠槽仲裁；保留独立的无障碍动作，材质只观察指针。
        Box(bounds.size(TeakFloatingTabBarDefaults.CurrentHeight).systemMaterial(interactive = true)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                semanticsClick {
                    onClick()
                    true
                }
            },
            contentAlignment = Alignment.Center) { icon() }
    } else {
        TeakGlassIconButton(onClick = onClick, size = TeakFloatingTabBarDefaults.CurrentHeight,
            modifier = bounds, content = icon)
    }
}
