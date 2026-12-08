package com.aritxonly.teak.common.material

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.aritxonly.teak.common.theme.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import io.github.suqi8.coui.kmp.basic.Button as ColorButton
import io.github.suqi8.coui.kmp.basic.ButtonDefaults as ColorButtonDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.theme.LocalContentColor

/** 页面的按钮保留图标、文字和内边距，主题负责交互反馈与表面。 */
@Composable
fun TeakSlotButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    colors: ButtonColors? = null,
    insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
    content: @Composable RowScope.() -> Unit,
) {
    if (LocalTeakThemeMode.current == ThemeMode.Color) {
        val palette = if (colors == null) ColorButtonDefaults.buttonColors() else ColorButtonDefaults.buttonColors(
            color = colors.color, disabledColor = colors.disabledColor,
            contentColor = colors.contentColor, disabledContentColor = colors.disabledContentColor,
        )
        ColorButton(onClick = onClick, modifier = modifier, enabled = enabled, cornerRadius = cornerRadius,
            minWidth = minWidth, minHeight = minHeight, colors = palette, insideMargin = insideMargin,
            materialBackdrop = colors == null) {
            CompositionLocalProvider(LocalContentColor provides if (enabled) palette.contentColor else palette.disabledContentColor) {
                content()
            }
        }
    } else {
        Button(onClick = onClick, modifier = modifier, enabled = enabled, cornerRadius = cornerRadius,
            minWidth = minWidth, minHeight = minHeight, colors = colors ?: ButtonDefaults.buttonColors(),
            insideMargin = insideMargin, content = content)
    }
}
