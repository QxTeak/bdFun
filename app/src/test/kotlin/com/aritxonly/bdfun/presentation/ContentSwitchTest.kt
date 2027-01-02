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

    @Test fun entryOvershootsGentlyNearLandingThenSettlesWithinOriginalWindow() {
        for (index in 0..8) {
            assertEquals(1f, switchTranslation(0f, index, false), 0.0001f)
            assertEquals(0f, switchTranslation(1f, index, false), 0.0001f)
            val samples = (0..1000).map { switchTranslation(it / 1000f, index, false) }
            val lowest = samples.min()
            assertTrue("layer $index should rebound above its landing point", lowest < -0.012f)
            assertTrue("layer $index rebound should stay gentle", lowest > -0.03f)
            val reboundAt = samples.indexOf(lowest) / 1000f
            val landing = index.coerceAtMost(5) * 0.096f + 0.52f
            assertTrue(
                "layer $index rebound should happen near its landing",
                reboundAt in (landing - 0.16f)..(landing - 0.02f),
            )
            assertTrue(samples.take(60).all { it >= 0f })
        }
        assertEquals(switchTranslation(.88f, 5, false), switchTranslation(.88f, 500, false), 0f)
    }

    @Test fun exitStillMovesDownWithoutRebound() {
        for (index in 0..8) {
            val samples = (0..100).map { step ->
                val progress = step / 100f
                val offset = switchTranslation(progress, index, true)
                assertEquals(1f - switchVisibility(progress, index, true), offset, 0.0001f)
                offset
            }
            assertEquals(1f, samples.first(), 0.0001f)
            assertEquals(0f, samples.last(), 0.0001f)
            assertTrue(samples.all { it >= 0f })
            assertTrue(samples.zipWithNext().all { (a, b) -> a >= b })
        }
    }

    @Test fun interruptedTransitionContinuesFromCurrentOffsetWithoutJumping() {
        for (from in listOf(1f, 0.55f, 0.12f, -0.06f)) {
            for (exiting in listOf(false, true)) {
                assertEquals(from, switchLayerTranslation(0f, exiting, from), 0.0001f)
                assertEquals(if (exiting) 1f else 0f, switchLayerTranslation(1f, exiting, from), 0.0001f)
            }
        }
    }
}
