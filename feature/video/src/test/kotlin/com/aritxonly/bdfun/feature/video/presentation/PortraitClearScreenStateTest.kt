package com.aritxonly.bdfun.ui

import org.junit.Assert.*
import org.junit.Test

class PortraitClearScreenStateTest {
    @Test fun firstTapRevealsControlsSecondTogglesPlayback() {
        val state = PortraitClearScreenState()
        state.toggle()
        var toggles = 0
        assertFalse(state.controlsVisible)
        assertFalse(state.onSurfaceTap { toggles++ })
        assertTrue(state.active)
        assertTrue(state.controlsVisible)
        assertTrue(state.onSurfaceTap { toggles++ })
        assertEquals(1, toggles)
    }

    @Test fun switchingVideoKeepsClearModeAndControlVisibility() {
        val mode = PortraitMode(false, {})
        mode.clearScreen.toggle()
        mode.clearScreen.onSurfaceTap {}
        mode.manualPause = true
        mode.onVideoSwitched()
        assertTrue(mode.clearScreen.active)
        assertTrue(mode.clearScreen.controlsVisible)
        mode.clearScreen.hideControls()
        assertFalse(mode.clearScreen.controlsVisible)
        assertFalse(mode.manualPause)
        mode.onLeavePortrait()
        assertFalse(mode.clearScreen.active)
    }
}
