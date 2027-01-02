package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.VideoAiSummary
import com.aritxonly.bdfun.core.domain.VideoMetadataRepository

data class VideoAiTarget(val bvid: String, val cid: Long, val upMid: Long)

sealed interface VideoAiSummaryState {
    data object Loading : VideoAiSummaryState
    data object Empty : VideoAiSummaryState
    data object Failed : VideoAiSummaryState
    data class Ready(val value: VideoAiSummary) : VideoAiSummaryState
}

class VideoAiSummaryLoader(private val repository: VideoMetadataRepository) {
    suspend fun load(target: VideoAiTarget): VideoAiSummaryState =
        when (val result = repository.aiSummary(target.bvid, target.cid, target.upMid)) {
            is Outcome.Success -> result.value?.let { VideoAiSummaryState.Ready(it) } ?: VideoAiSummaryState.Empty
            is Outcome.Failure -> VideoAiSummaryState.Failed
        }
}
