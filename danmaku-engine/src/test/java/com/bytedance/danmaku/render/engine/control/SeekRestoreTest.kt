package com.bytedance.danmaku.render.engine.control

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import org.robolectric.RuntimeEnvironment
import com.bytedance.danmaku.render.engine.render.IRenderLayer
import com.bytedance.danmaku.render.engine.render.RenderEngine
import com.bytedance.danmaku.render.engine.render.draw.text.TextData
import com.bytedance.danmaku.render.engine.utils.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [33], manifest = org.robolectric.annotation.Config.NONE)
class SeekRestoreTest {
    @Test fun pausedSeekRestoresScrollProgressAndFixedRemainingTime() {
        val view = View(RuntimeEnvironment.getApplication())
        val controller = DanmakuController(view)
        controller.onLayoutSizeChanged(1000, 500)
        val scroll = TextData().apply { text = "scroll"; showAtTime = 2000; layerType = LAYER_TYPE_SCROLL }
        val top = TextData().apply { text = "top"; showAtTime = 4000; layerType = LAYER_TYPE_TOP_CENTER }
        val bottom = TextData().apply { text = "bottom"; showAtTime = 4000; layerType = LAYER_TYPE_BOTTOM_CENTER }
        controller.setData(listOf(scroll, top, bottom))
        controller.start(6000)
        controller.pause()
        controller.restoreAfterSeek(6000)
        controller.draw(view, Canvas(Bitmap.createBitmap(1000, 500, Bitmap.Config.ARGB_8888)))
        val field = DanmakuController::class.java.getDeclaredField("mRenderEngine").apply { isAccessible = true }
        val engine = field.get(controller) as RenderEngine
        val layersField = RenderEngine::class.java.getDeclaredField("mRenderLayers").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val layers = layersField.get(engine) as List<IRenderLayer>
        val items = layers.flatMap { it.getPreDrawItems() }.associateBy { it.data }
        val moving = requireNotNull(items[scroll])
        assertEquals(4000L, moving.showDuration)
        assertEquals((1000f - moving.width) / 2f, moving.x, 0.1f)
        assertEquals(2000L, requireNotNull(items[top]).showDuration)
        assertEquals(2000L, requireNotNull(items[bottom]).showDuration)
        assertTrue(items.size == 3)
    }
}
