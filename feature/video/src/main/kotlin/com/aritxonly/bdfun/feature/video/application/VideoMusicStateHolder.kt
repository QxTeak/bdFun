package com.aritxonly.bdfun.feature.video.application

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.bdfun.core.domain.VideoMetadataRepository
import com.aritxonly.bdfun.core.model.video.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VideoMusicState(
    val loading: Boolean = true,
    val detail: VideoMusicDetail? = null,
    val videos: List<VideoItem> = emptyList(),
    val error: String? = null,
)

class VideoMusicStateHolder(private val repository: VideoMetadataRepository) {
    private val mutable = MutableStateFlow(VideoMusicState())
    val state = mutable.asStateFlow()
    private var generation = 0L

    suspend fun load(song: VideoMusic, videos: Boolean) {
        val request = ++generation
        mutable.value = VideoMusicState()
        val next = when {
            song.id.isBlank() -> VideoMusicState(loading = false)
            videos -> when (val result = repository.musicVideos(song.id)) {
                is Outcome.Success -> VideoMusicState(false, videos = result.value)
                is Outcome.Failure -> VideoMusicState(false, error = result.error.messageOr("视频加载失败"))
            }
            else -> when (val result = repository.musicDetail(song.id, song.aid, song.cid)) {
                is Outcome.Success -> VideoMusicState(false, detail = result.value)
                is Outcome.Failure -> VideoMusicState(false, error = result.error.messageOr("音乐详情加载失败"))
            }
        }
        if (generation == request) mutable.value = next
    }
}
