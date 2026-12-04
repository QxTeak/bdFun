package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.material.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.Backdrop
import com.aritxonly.teak.common.theme.TeakUiStyle

@Composable
internal fun ComposerTrigger(label: String, onClick: () -> Unit, recipe: GlassMaterialRecipe, backdrop: Backdrop?) {
    val haptics = rememberTeakHaptics()
    val shape = ContinuousCornerShape(23.dp)
    // 投影挂在玻璃表面外层，不能跟内层一起裁切。
    val shadow = if (TeakUiStyle.isClassic) Modifier else Modifier.teakGlassControlShadow(shape)
    Box(Modifier.fillMaxWidth().then(shadow).clickable(
        interactionSource = null, indication = null, onClick = { haptics.tap(); onClick() },
    )) {
        TeakGlassSurface(modifier = Modifier.fillMaxWidth().height(46.dp),
            shape = shape, recipe = recipe, backdrop = backdrop, contentAlignment = Alignment.CenterStart) {
            Text(label, modifier = Modifier.padding(horizontal = 16.dp), style = ComposerTextStyle,
                color = MiuixTheme.colorScheme.onBackgroundVariant, maxLines = 1)
        }
    }
}
