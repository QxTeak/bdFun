package com.aritxonly.bdfun.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.material.TeakGlassSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 同一输入表面跨收起和展开位置移动，保留焦点并连续改变高度、曲率和材质。 */
@Composable
internal fun CommentMorphSurface(content: CommentComposerContent, actions: CommentComposerActions,
    material: CommentComposerMaterial, expanded: Boolean) {
    val progress by animateFloatAsState(if (expanded) 1f else 0f, tween(260), label = "composerMaterial")
    val height by animateDpAsState(if (expanded) 100.dp else 46.dp, tween(260), label = "composerHeight")
    val radius by animateDpAsState(if (expanded) 18.dp else 23.dp, tween(260), label = "composerCorner")
    TeakGlassSurface(
        modifier = Modifier.fillMaxWidth().heightIn(min = height, max = 160.dp),
        shape = ContinuousCornerShape(radius), recipe = material.recipe, backdrop = material.backdrop,
        materialAlpha = 1f - progress, materialAlphaProvider = null,
        flatBackgroundAlpha = 1f, flatBackgroundColor = MiuixTheme.colorScheme.surfaceContainer,
        contentAlignment = BiasAlignment(horizontalBias = -1f, verticalBias = -progress),
    ) {
        Box(Modifier.fillMaxWidth()) {
            CommentComposerTextField(content, actions, expanded)
            if (!expanded) CommentComposerActionRow(content, actions)
        }
    }
}
