package com.aritxonly.bdfun.infra.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class AdaptiveDashTest {
    private fun format(id: Int, rate: Int, mime: String = MimeTypes.VIDEO_H264) =
        Format.Builder().setId(id.toString()).setAverageBitrate(rate).setSampleMimeType(mime)
            .setWidth(1280).setHeight(720).build()

    private fun group(adaptive: Boolean) = Tracks.Group(
        TrackGroup("video", format(80, 3000), format(64, 1500), format(32, 900),
            format(16, 500, MimeTypes.VIDEO_H265), format(120, 6000), format(125, 1000)),
        adaptive, IntArray(6) { if (it == 2) C.FORMAT_UNSUPPORTED_TYPE else C.FORMAT_HANDLED },
        BooleanArray(6),
    )

    @Test fun automaticExcludesUnsupportedOtherCodecHigherRateAndOtherOutput() {
        assertEquals(listOf(0, 1), group(true).playbackIndices(0, setOf(80, 64, 32, 16, 120)))
    }

    @Test fun manualOrNonAdaptiveSelectionStaysFixed() {
        assertEquals(listOf(0), group(true).playbackIndices(0, emptySet()))
        assertEquals(listOf(0), group(false).playbackIndices(0, setOf(80, 64)))
        assertEquals(listOf(1), group(true).playbackIndices(1, setOf(80, 64)))
    }
}
