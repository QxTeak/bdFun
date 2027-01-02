package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.VideoAiSummary
import com.aritxonly.bdfun.core.domain.VideoAiSummaryResult
import com.aritxonly.bdfun.core.domain.VideoMetadataRepository

data class VideoAiTarget(val bvid: String, val cid: Long, val upMid: Long)

sealed interface VideoAiSummaryState {
    data object Loading : VideoAiSummaryState
    data object Empty : VideoAiSummaryState
    data object Processing : VideoAiSummaryState
    data object LoginRequired : VideoAiSummaryState
    data object Failed : VideoAiSummaryState
    data class Ready(val value: VideoAiSummary) : VideoAiSummaryState
}

class VideoAiSummaryLoader(private val repository: VideoMetadataRepository) {
    suspend fun load(target: VideoAiTarget): VideoAiSummaryState =
        videoAiSummaryState(repository.aiSummary(target.bvid, target.cid, target.upMid))
}

internal fun videoAiSummaryState(result: Outcome<VideoAiSummaryResult>): VideoAiSummaryState = when (result) {
    is Outcome.Success -> result.value.let { value ->
        when {
            value.processing -> VideoAiSummaryState.Processing
            else -> value.summary?.let { VideoAiSummaryState.Ready(it) } ?: VideoAiSummaryState.Empty
        }
    }
    is Outcome.Failure -> VideoAiSummaryState.Failed
}
