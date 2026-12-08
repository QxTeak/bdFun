package com.aritxonly.bdfun.ui

import com.aritxonly.teak.common.theme.TeakUiStyle
import com.aritxonly.teak.common.theme.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.TeakForm

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.teakSectionSurface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 关于页只改变卡片容器的不透明度，文字和控件保持完整对比度。 */
@Composable
internal fun SettingsIndexGroupCard(title: String, aboutProgress: Float?, content: @Composable ColumnScope.() -> Unit) {
    if (aboutProgress == null) {
        TeakSettingsCard(title = title, content = content)
        return
    }
    val colors = MiuixTheme.colorScheme
    Column(Modifier.padding(top = TeakUiStyle.design.contentInset(12.dp))) {
        Text(title, color = colors.onBackgroundVariant, fontSize = 11.5.sp,
            modifier = Modifier.padding(start = TeakUiStyle.design.sectionTitleStart, top = TeakUiStyle.design.sectionTitleTop, bottom = 5.dp))
        val alpha = .5f + aboutProgress.coerceIn(0f, 1f) * .5f
        if (LocalTeakThemeMode.current == ThemeMode.Color) {
            TeakForm.GroupCard(Modifier.fillMaxWidth(), alpha, content)
            return@Column
        }
        Column(
            Modifier.fillMaxWidth()
                .teakSectionSurface(
                    TeakUiStyle.design, TeakContinuousCornerShape(22.dp),
                    colors.surfaceContainer.copy(alpha = alpha),
                ),
            content = content,
        )
    }
}
