package com.aritxonly.bdfun

import org.junit.Assert.assertEquals
import org.junit.Test

class LibrarySlideTransformTest {
    @Test fun followsMiuixPositionsAndClampsProgress() {
        assertEquals(ActivitySlideTransform(0f, -.25f, .9f, .5f), activitySlideTransform(0f))
        assertEquals(ActivitySlideTransform(.5f, -.125f, .95f, .25f), activitySlideTransform(.5f))
        assertEquals(ActivitySlideTransform(1f, 0f, 1f, 0f), activitySlideTransform(1f))
        assertEquals(activitySlideTransform(0f), activitySlideTransform(-2f))
        assertEquals(activitySlideTransform(1f), activitySlideTransform(2f))
    }
}
