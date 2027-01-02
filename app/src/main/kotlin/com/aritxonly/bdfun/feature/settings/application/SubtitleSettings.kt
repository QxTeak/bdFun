package com.aritxonly.bdfun.feature.settings.application

import com.aritxonly.bdfun.core.domain.SettingsPreferences
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

internal class SubtitleSettings(
    private val prefs: SettingsPreferences,
    private val cell: (String, Float) -> SettingsCell<Float>,
) {
    val fontScale = setting("subtitleFontScaleState", "subtitle_font_scale", 1f, .6f..2f)
    val opacity = setting("subtitleOpacityState", "subtitle_opacity", 1f, 0f..1f)
    val backgroundOpacity = setting("subtitleBackgroundOpacityState", "subtitle_background_opacity", .45f, 0f..1f)

    private fun setting(stateKey: String, key: String, default: Float, range: ClosedFloatingPointRange<Float>): ReadWriteProperty<Any?, Float> {
        val state = cell(stateKey, prefs.getFloat(key, default).takeIf { it.isFinite() }?.coerceIn(range) ?: default)
        return object : ReadWriteProperty<Any?, Float> {
            override fun getValue(thisRef: Any?, property: KProperty<*>) = state.value
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: Float) {
                val safe = value.takeIf { it.isFinite() }?.coerceIn(range) ?: default
                state.value = safe
                prefs.edit().putFloat(key, safe).apply()
            }
        }
    }
}
