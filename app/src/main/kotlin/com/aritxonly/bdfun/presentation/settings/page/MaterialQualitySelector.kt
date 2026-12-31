package com.aritxonly.bdfun.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.R
import com.aritxonly.bdfun.core.model.settings.Setting
import com.aritxonly.bdfun.core.model.settings.SettingValue
import com.aritxonly.bdfun.feature.settings.application.IndexedSettingsStateHolder
import com.aritxonly.teakui.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.chrome.TeakLargeTitle
import com.aritxonly.teakui.chrome.TrackTeakPageScroll
import com.aritxonly.teakui.settings.TeakSettingsActionRow
import com.aritxonly.teakui.settings.TeakSettingsCard
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal const val MaterialQualityKey = "material_quality"

@Composable
internal fun MaterialQualityEntry(original: Setting, value: SettingValue, open: () -> Unit) {
    val current = original.options.firstOrNull { it.value == value }
    TeakSettingsActionRow(original.title, trailing = current?.title.orEmpty(), onClick = open)
}

@Composable
internal fun MaterialQualityPage(controller: IndexedSettingsStateHolder, runtime: SettingsPageRuntime) {
    val state by controller.state.collectAsState()
    val original = controller.index.settings.getValue(MaterialQualityKey)
    val entry = state.exposure.project(original)
    val list = rememberLazyListState()
    TrackTeakPageScroll(list)
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = settingsListPadding()) {
        item { TeakLargeTitle(original.title) }
        item {
            if (entry == null) {
                Text("该设置当前不可用", modifier = Modifier.padding(20.dp))
            } else {
                TeakSettingsCard(modifier = Modifier.fillMaxWidth()) {
                    MaterialQualitySelector(entry, original, state.values[MaterialQualityKey] ?: original.default,
                        showTitle = false) { updateIndexedSetting(controller, runtime, MaterialQualityKey, it) }
                }
            }
        }
    }
}

@Composable
internal fun MaterialQualitySelector(
    entry: Setting,
    original: Setting,
    value: SettingValue,
    showTitle: Boolean = true,
    onSelect: (SettingValue) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val current = original.options.firstOrNull { it.value == value }
    val description = when ((value as? SettingValue.Number)?.value) {
        0 -> "关闭玻璃材质，优先保持流畅"
        2 -> "保留完整玻璃效果"
        else -> "平衡玻璃效果与性能"
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
        if (showTitle) {
            Text(entry.title, fontSize = 16.sp, color = colors.onBackground)
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in entry.options) {
                val tier = (option.value as? SettingValue.Number)?.value ?: continue
                MaterialPreviewTile(
                    materialPreview(LocalTeakThemeMode.current, tier), option.title, option.value == value,
                    Modifier.weight(1f), onClick = { onSelect(option.value) },
                )
            }
            repeat((3 - entry.options.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
        }
        // 灰度撤回已保存的档位时，保留名称，不把另一张卡片标成已选。
        val text = if (entry.options.none { it.value == value } && current != null) "当前档位为${current.title}" else description
        Text(text, modifier = Modifier.padding(top = 10.dp), fontSize = MiuixTheme.textStyles.body2.fontSize,
            color = colors.onBackgroundVariant)
    }
}

@Composable
private fun MaterialPreviewTile(image: Int, label: String, checked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val accent = colors.primary
    Column(modifier.clip(shape).selectable(checked, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Image(painterResource(image), contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(1.5f)
                .border(if (checked) 2.dp else 1.dp, if (checked) accent else colors.onBackground.copy(alpha = .1f), shape)
                .padding(4.dp).clip(RoundedCornerShape(10.dp)))
        Row(Modifier.padding(top = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.size(14.dp).border(if (checked) 4.dp else 1.dp,
                if (checked) accent else colors.onBackgroundVariant, CircleShape))
            Text(label, color = if (checked) accent else colors.onBackground, fontSize = 14.sp)
        }
    }
}

// 按持久化值映射，云控过滤选项后下标可能改变。预览只读取底栏截图，不启动材质渲染。
internal fun materialPreview(theme: ThemeMode, tier: Int): Int = when (theme) {
    ThemeMode.Color -> when (tier) {
        0 -> R.drawable.dock_color_smooth
        2 -> R.drawable.dock_color_premium
        else -> R.drawable.dock_color_balanced
    }
    ThemeMode.Origin -> when (tier) {
        0 -> R.drawable.dock_origin_smooth
        2 -> R.drawable.dock_origin_premium
        else -> R.drawable.dock_origin_balanced
    }
    ThemeMode.Hyper, ThemeMode.Material3 -> when (tier) {
        0 -> R.drawable.dock_hyper_smooth
        2 -> R.drawable.dock_hyper_premium
        else -> R.drawable.dock_hyper_balanced
    }
}
