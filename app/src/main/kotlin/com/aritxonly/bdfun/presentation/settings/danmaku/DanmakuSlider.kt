package com.aritxonly.bdfun.ui

import androidx.compose.runtime.Composable
import com.aritxonly.bdfun.AppAccent

@Composable
internal fun DmSliderRow(
    label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>,
    onChangeStart: () -> Unit, showTicks: Boolean = false, labels: List<String> = emptyList(),
    snapOnRelease: ((Float) -> Float)? = null, onValueChange: (Float) -> Unit,
) {
    val palette = LocalDanmakuPanelPalette.current
    PlayerSettingsSliderRow(label, valueText, value, range, onChangeStart,
        PlayerSettingsSliderColors(palette.text, palette.secondary, palette.track, palette.tick, palette.thumb, AppAccent),
        showTicks, labels, snapOnRelease, onValueChange)
}
