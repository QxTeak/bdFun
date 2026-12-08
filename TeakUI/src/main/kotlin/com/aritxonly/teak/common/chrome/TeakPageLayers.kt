package com.aritxonly.teak.common.chrome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import com.aritxonly.teak.common.material.LocalSystemGlassBackdrop
import com.aritxonly.teak.common.material.LocalTeakMaterialSpec
import com.aritxonly.teak.common.theme.LocalTeakThemeMode
import com.aritxonly.teakui.ThemeMode
import com.aritxonly.teakui.color.LocalCouiBlurEnabled
import com.aritxonly.teakui.color.LocalPageBackdrop
import com.aritxonly.teakui.color.rememberMaterialBackdropProvider
import com.aritxonly.teakui.color.rememberPageBackdrop
import com.aritxonly.teakui.color.rememberPopupMaterialBlur
import io.github.suqi8.coui.kmp.blur.Backdrop as CouiBackdrop
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.TopAppBarGlowDefaults
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.theme.COUITheme

private val LocalColorChromeSource = staticCompositionLocalOf<CouiBackdrop?> { null }
private val LocalRecordingPage = staticCompositionLocalOf { false }

/** 保留页面原有的布局、手势和转场，只为外层工具及弹窗注册本页的采样源。 */
@Composable
fun TeakPageLayerHost(modifier: Modifier = Modifier, backdrop: top.yukonga.miuix.kmp.blur.Backdrop?, content: @Composable BoxScope.() -> Unit) {
    if (LocalTeakThemeMode.current != ThemeMode.Color) {
        CompositionLocalProvider(LocalSystemGlassBackdrop provides backdrop) { Box(modifier, content = content) }
        return
    }
    CompositionLocalProvider(LocalCouiBlurEnabled provides LocalTeakMaterialSpec.current.textureBlurEnabled) {
        val source = rememberPageBackdrop()
        CompositionLocalProvider(
            LocalRecordingPage provides false,
            LocalPageBackdrop provides source,
            LocalColorChromeSource provides source,
            LocalMaterialBackdrop provides rememberMaterialBackdropProvider(source),
            LocalPopupMaterialBlur provides rememberPopupMaterialBlur(source),
        ) { Box(modifier, content = content) }
    }
}

/** 两种材质消费同一份业务绘制结果。独立图层让第二个采样源复用显示列表。 */
@Composable
fun Modifier.teakPageCapture(): Modifier {
    if (LocalTeakThemeMode.current != ThemeMode.Color) return this
    val source = LocalPageBackdrop.current ?: return this
    return this.layerBackdrop(source).graphicsLayer()
}

@Composable
fun TeakPageSourceBox(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier) { TeakPageRecording { content() } }
}

@Composable
fun TeakPageRecording(content: @Composable () -> Unit) {
    if (LocalTeakThemeMode.current == ThemeMode.Color) {
        // 正文中的普通容器不能读取正在录制自己的 RenderNode；独立弹窗仍可使用页面录层。
        CompositionLocalProvider(LocalRecordingPage provides true, LocalMaterialBackdrop provides null, content = content)
    } else CompositionLocalProvider(LocalSystemGlassBackdrop provides null, content = content)
}

@Composable
fun ColorPageGlow(modifier: Modifier = Modifier, baseColor: Color? = null, dark: Boolean? = null) {
    val colors = COUITheme.colorScheme
    val source = LocalColorChromeSource.current
    Box(modifier) {
        if (source != null && !LocalRecordingPage.current && LocalCouiBlurEnabled.current) {
            TopAppBarGlow(
                backdrop = source,
                scrollOffsetPx = with(LocalDensity.current) { TopAppBarGlowDefaults.AlphaScrollThreshold.toPx() },
                isDark = dark ?: colors.isDark,
                baseColor = baseColor ?: colors.backgroundWithCard,
                enabled = true,
            )
        } else {
            Box(Modifier.fillMaxSize().background(baseColor ?: colors.bar))
        }
    }
}

/** 搜索等独立浮层已录制自己的内容；位于它外侧的工具条可直接复用其显示列表。 */
@Composable
fun TeakPageMaterialFrom(source: top.yukonga.miuix.kmp.blur.Backdrop?, content: @Composable () -> Unit) {
    if (source == null) {
        content()
    } else if (LocalTeakThemeMode.current != ThemeMode.Color) {
        CompositionLocalProvider(LocalSystemGlassBackdrop provides source, content = content)
    } else {
        val backdrop = remember(source) { CouiChromeBackdrop(source) }
        CompositionLocalProvider(
            LocalRecordingPage provides false,
            LocalColorChromeSource provides backdrop,
            LocalMaterialBackdrop provides rememberMaterialBackdropProvider(backdrop),
            LocalPopupMaterialBlur provides rememberPopupMaterialBlur(backdrop),
            content = content,
        )
    }
}

private class CouiChromeBackdrop(private val source: top.yukonga.miuix.kmp.blur.Backdrop) : CouiBackdrop {
    override val isCoordinatesDependent get() = source.isCoordinatesDependent
    override val offsetResidualX get() = source.offsetResidualX
    override val offsetResidualY get() = source.offsetResidualY

    override fun DrawScope.drawBackdrop(
        density: Density, coordinates: LayoutCoordinates?, layerBlock: (GraphicsLayerScope.() -> Unit)?,
        downscaleFactor: Int,
    ) {
        val target = this
        with(source) { target.drawBackdrop(density, coordinates, layerBlock, downscaleFactor.toFloat()) }
    }
}

@Composable
internal fun Modifier.colorPopupSurface(shape: Shape): Modifier {
    val source = LocalColorChromeSource.current
    val colors = COUITheme.colorScheme
    return if (source != null && LocalCouiBlurEnabled.current && !LocalRecordingPage.current) {
        couiMaterialBlur(source, MaterialBlurDefaults.popup(colors.isDark), shape = shape)
    } else background(colors.bar, shape)
}
