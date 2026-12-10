package com.aritxonly.bdfun

import android.graphics.Bitmap
import android.graphics.Rect

internal fun android.app.Instrumentation.checkNeutralToolbar(bitmap: Bitmap, glyph: Rect) {
    // 收藏页的顶栏底下是纯色。取搜索图标及其周围玻璃，可以同时发现图标和底板误用品牌色。
    val radius = (14 * targetContext.resources.displayMetrics.density).toInt()
    for (y in glyph.centerY() - radius until glyph.centerY() + radius) {
        for (x in glyph.centerX() - radius until glyph.centerX() + radius) {
            val pixel = bitmap.getColor(x, y)
            val chroma = maxOf(pixel.red(), pixel.green(), pixel.blue()) -
                minOf(pixel.red(), pixel.green(), pixel.blue())
            check(chroma < .035f) { "收藏页顶栏工具出现主题染色" }
        }
    }
}

internal fun checkTabAccent(bitmap: Bitmap, bounds: Rect, rgb: Int) {
    val expected = android.graphics.Color.valueOf(rgb or android.graphics.Color.BLACK)
    // ALG 的静止透镜叠加 10% 黑色，检查经过该层混合后的实色笔画。
    var matched = 0
    for (y in bounds.top until bounds.bottom) for (x in bounds.left until bounds.right) {
        val pixel = bitmap.getColor(x, y)
        if (kotlin.math.abs(pixel.red() - expected.red() * .9f) < .04f &&
            kotlin.math.abs(pixel.green() - expected.green() * .9f) < .04f &&
            kotlin.math.abs(pixel.blue() - expected.blue() * .9f) < .04f) matched++
    }
    check(matched >= 8) { "Tab 选中项未绘制当前主题色" }
}
