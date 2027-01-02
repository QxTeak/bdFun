package com.aritxonly.bdfun.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class PortraitClearScreenState {
    var active by mutableStateOf(false)
        private set
    var controlsVisible by mutableStateOf(false)
        private set
    var interactionTick by mutableStateOf(0)
        private set
    val chromeVisible: Boolean get() = !active

    fun toggle() {
        active = !active
        controlsVisible = false
    }

    fun onSurfaceTap(togglePlayback: () -> Unit): Boolean {
        interactionTick++
        if (active && !controlsVisible) {
            controlsVisible = true
            return false
        }
        togglePlayback()
        return true
    }

    fun hideControls() { controlsVisible = false }
    fun onVideoSwitched() { hideControls() }
    fun onLeavePortrait() { active = false; controlsVisible = false }
}
