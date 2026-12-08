package com.aritxonly.teak.common.material

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import com.aritxonly.teakui.systemMaterial
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teak.common.theme.LocalTeakThemeMode
import io.github.suqi8.coui.kmp.basic.FloatingToolbarDefaults
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.theme.COUITheme

/** 表面按调用方原轮廓绘制；按钮、唱片和视频详情仍沿用业务提供的前景、交互与布局。 */
@Composable
internal fun ColorGlassSurface(
    modifier: Modifier, shape: Shape, tint: Color?, tintStyle: GlassTintStyle, materialAlpha: Float,
    contentAlignment: Alignment, content: @Composable BoxScope.() -> Unit,
) {
    val surface = colorGlassMaterial(shape)
    Box(modifier, propagateMinConstraints = true, contentAlignment = contentAlignment) {
        val seed = if (tintStyle == GlassTintStyle.Neutral) null else tint
        Box(Modifier.matchParentSize().graphicsLayer { alpha = materialAlpha.coerceIn(0f, 1f) }
            .then(surface).then(if (seed != null) Modifier.background(seed, shape) else Modifier))
        Box(Modifier.clip(shape), contentAlignment = contentAlignment, content = content)
    }
}

@Composable
internal fun colorGlassMaterial(shape: Shape): Modifier {
    val colors = COUITheme.colorScheme
    val provider = LocalMaterialBackdrop.current
    return when {
        shape == TeakGlassDefaults.Shape || shape == CircleShape -> Modifier.systemMaterial()
        provider == null -> Modifier.background(colors.bar, shape)
        else -> remember(provider, shape, colors.isDark) {
            provider.materialBackdrop(FloatingToolbarDefaults.backdropSpec(colors.isDark), shape)
        }
    }
}

/** 直播间的白色控件需要原有的深色遮罩。 */
@Composable
fun Modifier.teakMediaControlMaterial(shape: Shape, scrim: Color): Modifier {
    return if (LocalTeakThemeMode.current == ThemeMode.Color) {
        then(colorGlassMaterial(shape)).background(scrim, shape)
    } else background(scrim)
}
