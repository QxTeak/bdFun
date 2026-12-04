package com.aritxonly.bdfun

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.util.Log

/** 让缩略图放大到屏幕宽度时正好贴合屏幕圆角。 */
internal fun Bitmap.withDisplayCorners(deviceRadiusPx: Int, screenWidthPx: Int): Bitmap {
    if (deviceRadiusPx <= 0 || screenWidthPx <= 0 || width <= 0 || height <= 0) return this
    val radius = deviceRadiusPx.toFloat() * width / screenWidthPx
    if (radius < 0.5f) return this
    return try {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val path = Path().apply {
            addRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), radius, radius, Path.Direction.CW)
        }
        canvas.clipPath(path)
        canvas.drawBitmap(this, 0f, 0f, null)
        out
    } catch (error: Throwable) {
        Log.w("TeakOneTake", "圆角裁剪失败", error)
        this
    }
}
