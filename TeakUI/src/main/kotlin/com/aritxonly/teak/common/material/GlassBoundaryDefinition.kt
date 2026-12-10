package com.aritxonly.teak.common.material

import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

/** Keep only the thin luminous rim; body contrast is handled separately. */
internal fun Modifier.glassBoundary(
    shape: Shape,
    spec: GlassEdgeOpticsSpec,
    isDark: Boolean,
    optical: Boolean,
    color: Color = Color.Unspecified,
    widthScale: Float = 1f,
): Modifier {
    val width = spec.edgeStrokeWidth(isDark) * widthScale
    if (width.value <= 0f) return this
    return border(width, spec.edgeBrush(isDark, optical, color), shape)
}

/** 柔光玻璃的独立边缘，用于内容本身已经填满形状的控件。 */
@Composable
fun Modifier.teakGlassEdgeHighlight(
    shape: Shape,
    color: Color = Color.Unspecified,
    widthScale: Float = 1f,
): Modifier {
    val material = LocalTeakMaterialSpec.current
    val isDark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val tuning = material.fineTuning
    val recipe = remember(tuning) { TeakGlassRecipes.floatingNavigation(tuning) }
    val optical = material.textureBlurEnabled && LocalTeakBackdrop.current != null &&
        recipe.refraction.enabled && isRuntimeShaderSupported()
    return glassBoundary(shape, recipe.edgeOptics, isDark, optical, color, widthScale)
}
