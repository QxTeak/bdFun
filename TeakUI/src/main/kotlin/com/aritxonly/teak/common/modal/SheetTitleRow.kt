package com.aritxonly.teak.common.modal

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SheetTitleRow(
    title: String,
    startAction: (@Composable () -> Unit)?,
    endAction: (@Composable () -> Unit)?,
    modifier: Modifier,
) {
    Layout(modifier = modifier, content = {
        Box { startAction?.invoke() }
        Box { endAction?.invoke() }
        Text(title, style = MiuixTheme.textStyles.title4, fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }) { children, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val loose = constraints.copy(minWidth = 0, minHeight = 0, maxWidth = width / 2)
        val start = children[0].measure(loose)
        val end = children[1].measure(loose)
        // 两侧都预留较宽控件的空间，让标题保持居中且省略在控件之外。
        val side = maxOf(start.width, end.width) + 12.dp.roundToPx()
        val text = children[2].measure(loose.copy(maxWidth = (width - 2 * side).coerceAtLeast(0)))
        layout(width, height) {
            start.placeRelative(0, (height - start.height) / 2)
            end.placeRelative(width - end.width, (height - end.height) / 2)
            text.placeRelative((width - text.width) / 2, (height - text.height) / 2)
        }
    }
}
