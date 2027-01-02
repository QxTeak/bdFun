package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.VideoAiPoint
import com.aritxonly.bdfun.core.domain.VideoAiSection
import com.aritxonly.bdfun.core.domain.VideoAiSummary
import com.aritxonly.bdfun.core.domain.VideoAiSummaryResult
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoAiSummaryTest {
    @Test fun mapsLoaderOutcomesToDistinctSheetStates() {
        val summary = VideoAiSummary("概览", listOf(VideoAiSection("章节", listOf(VideoAiPoint("要点", 88)))))
        assertEquals(VideoAiSummaryState.Ready(summary),
            videoAiSummaryState(Outcome.Success(VideoAiSummaryResult(summary = summary))))
        assertEquals(VideoAiSummaryState.Processing,
            videoAiSummaryState(Outcome.Success(VideoAiSummaryResult(processing = true))))
        assertEquals(VideoAiSummaryState.Empty,
            videoAiSummaryState(Outcome.Success(VideoAiSummaryResult())))
        assertEquals(VideoAiSummaryState.Failed,
            videoAiSummaryState(Outcome.Failure(AppError.Unknown("失败"))))
    }
}
