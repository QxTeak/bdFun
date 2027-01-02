package com.aritxonly.bdfun.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentSwitchTest {
    @Test fun allRowsStartAndEndTogetherWithoutUnboundedDelays() {
        for (exit in listOf(false, true)) {
            for (index in 0..8) {
                val samples = (0..100).map { switchVisibility(it / 100f, index, exit) }
                assertEquals(0f, samples.first(), 0.0001f)
                assertEquals(1f, samples.last(), 0.0001f)
                assertTrue(samples.zipWithNext().all { (a, b) -> a <= b && b <= 1f })
            }
            assertEquals(switchVisibility(.5f, 5, exit), switchVisibility(.5f, 500, exit), 0f)
        }
    }

    @Test fun leadingCardsMoveBeforeLaterLayersStart() {
        assertTrue(switchVisibility(.25f, 0, false) > .65f)
        assertEquals(0f, switchVisibility(.25f, 3, false), .001f)
        assertTrue(switchVisibility(.65f, 0, true) < .6f)
        assertEquals(1f, switchVisibility(.65f, 4, true), .001f)
    }

    @Test fun firstItemLeadsInBothDirections() {
        assertTrue(switchVisibility(.5f, 0, true) < switchVisibility(.5f, 4, true))
        assertTrue(switchVisibility(.5f, 0, false) > switchVisibility(.5f, 4, false))
    }
}
