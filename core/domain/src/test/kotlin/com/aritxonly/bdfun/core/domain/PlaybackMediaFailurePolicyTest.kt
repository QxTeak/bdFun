package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackMediaFailurePolicyTest {
    private fun invalidHevc(): IndexOutOfBoundsException = IndexOutOfBoundsException("Index 0 out of bounds for length 0").apply {
        stackTrace = arrayOf(
            StackTraceElement("androidx.media3.extractor.HevcConfig", "parseImpl", "HevcConfig.java", 162),
        )
    }

    @Test fun nestedHevcConfigOutOfBoundsIsRecognized() {
        val playback = RuntimeException("playback", RuntimeException("source", invalidHevc()))
        assertTrue(playback.isMalformedHevcConfigFailure())
        assertTrue(invalidHevc().isMalformedHevcConfigFailure())
    }

    @Test fun unrelatedOutOfBoundsIsNotMisclassified() {
        val unrelated = IndexOutOfBoundsException("Index 3 out of bounds for length 2").apply {
            stackTrace = arrayOf(StackTraceElement("com.aritxonly.bdfun.Other", "read", "Other.kt", 1))
        }
        val parser = IndexOutOfBoundsException("Index 1 out of bounds for length 0").apply {
            stackTrace = arrayOf(StackTraceElement("androidx.media3.extractor.HevcConfig", "otherMethod", "HevcConfig.java", 1))
        }
        assertFalse(unrelated.isMalformedHevcConfigFailure())
        assertFalse(parser.isMalformedHevcConfigFailure())
        assertFalse(RuntimeException("plain").isMalformedHevcConfigFailure())
    }
}
