package com.aritxonly.bdfun.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SubtitleStyleTest {
    @Test fun transparencySliderInvertsOpacityAndClamps() {
        assertEquals(.55f, subtitleSliderValue(.45f, true), .001f)
        assertEquals(.45f, subtitleSliderValue(.55f, true), .001f)
        assertEquals(0f, subtitleSliderValue(2f, true), .001f)
        assertEquals(-50f, subtitleSliderValue(-50f, false), .001f)
    }
}
