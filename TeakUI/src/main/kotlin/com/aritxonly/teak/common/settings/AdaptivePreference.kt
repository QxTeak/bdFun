package com.aritxonly.teak.common.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.state.ToggleableState
import io.github.suqi8.coui.kmp.basic.Checkbox as ColorCheckbox
import io.github.suqi8.coui.kmp.basic.CheckboxDefaults as ColorCheckboxDefaults
import top.yukonga.miuix.kmp.basic.Checkbox as HyperCheckbox
import top.yukonga.miuix.kmp.basic.CheckboxDefaults as HyperCheckboxDefaults
import com.aritxonly.teak.common.theme.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode

@Composable
internal fun isColorTheme() = LocalTeakThemeMode.current == ThemeMode.Color

/** 页面提供原有图标、选中态和动作，各主题负责整行的触摸与排版。 */
@Composable
fun TeakNavigationPreference(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    startAction: @Composable (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    if (isColorTheme()) {
        io.github.suqi8.coui.kmp.preference.ArrowPreference(
            title = title, modifier = modifier, summary = summary, startAction = startAction, onClick = onClick,
        )
    } else {
        top.yukonga.miuix.kmp.preference.ArrowPreference(
            title = title, modifier = modifier, summary = summary, startAction = startAction, onClick = onClick,
        )
    }
}

/** 复选框允许整行接管点击，保留空回调和半选态。 */
@Composable
fun TeakCheckbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    uncheckedBackground: Color? = null,
) {
    if (isColorTheme()) {
        val colors = uncheckedBackground?.let { ColorCheckboxDefaults.checkboxColors(uncheckedBackgroundColor = it) }
            ?: ColorCheckboxDefaults.checkboxColors()
        ColorCheckbox(state, onClick, modifier, enabled = enabled, colors = colors)
    } else {
        val colors = uncheckedBackground?.let { HyperCheckboxDefaults.checkboxColors(uncheckedBackgroundColor = it) }
            ?: HyperCheckboxDefaults.checkboxColors()
        HyperCheckbox(state, onClick, modifier, enabled = enabled, colors = colors)
    }
}

/** 拖动时只更新预览，抬手后由页面保存，避免字号变化中断手势。 */
@Composable
fun TeakPreferenceSlider(
    title: String,
    value: Float,
    valueText: String,
    valueRange: ClosedFloatingPointRange<Float>,
    keyPoints: List<Float>,
    magnetThreshold: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    if (isColorTheme()) {
        io.github.suqi8.coui.kmp.preference.SliderPreference(
            value, onValueChange, title = title, valueText = valueText, valueRange = valueRange,
            keyPoints = keyPoints, showKeyPoints = false, magnetThreshold = magnetThreshold,
            onValueChangeFinished = onValueChangeFinished,
        )
    } else {
        top.yukonga.miuix.kmp.preference.SliderPreference(
            value, onValueChange, title = title, valueText = valueText, valueRange = valueRange,
            keyPoints = keyPoints, showKeyPoints = false, magnetThreshold = magnetThreshold,
            onValueChangeFinished = onValueChangeFinished,
        )
    }
}
