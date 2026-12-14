package com.aritxonly.bdfun.infra.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.aritxonly.bdfun.core.application.PlaybackSource
import com.aritxonly.bdfun.core.application.PlaybackDashSource
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.exoplayer.dash.DefaultDashChunkSource

/** 仅清单从内存读取，音视频分片仍用原有缓存、请求头和备用线路。 */
internal fun createDashMediaSource(dash: PlaybackDashSource, data: DataSource.Factory): MediaSource? {
    if (dash.manifest.isBlank()) return null
    val manifest = DataSource.Factory { ByteArrayDataSource(dash.manifest.toByteArray()) }
    return DashMediaSource.Factory(DefaultDashChunkSource.Factory(data), manifest).createMediaSource(
        MediaItem.Builder()
            .setUri(Uri.parse("memory:///video.mpd"))
            .setMimeType(MimeTypes.APPLICATION_MPD)
            .build(),
    )
}

internal fun createProgressiveMediaSource(source: PlaybackSource, data: androidx.media3.datasource.DataSource.Factory): MediaSource {
    val video: MediaSource = ProgressiveMediaSource.Factory(data).createMediaSource(MediaItem.fromUri(source.videoUrl))
    val audioUrl = source.audioUrl
    return if (audioUrl.isNullOrBlank()) video else MergingMediaSource(video,
        ProgressiveMediaSource.Factory(data).createMediaSource(MediaItem.fromUri(audioUrl)))
}

/** 交给 Media3 自适应选择器处理倍速、带宽估计与缓冲滞回，手动档始终只有一个索引。 */
internal fun androidx.media3.common.Tracks.Group.playbackIndices(
    selected: Int,
    adaptiveIds: Set<Int>,
): List<Int> {
    val ceiling = getTrackFormat(selected)
    val mime = ceiling.sampleMimeType
    if (adaptiveIds.isEmpty() || !isAdaptiveSupported || mime == null ||
        ceiling.bitrate <= 1 || (ceiling.id?.toIntOrNull() ?: -1) !in adaptiveIds) return listOf(selected)
    return (0 until length).filter { i ->
        val format = getTrackFormat(i)
        i == selected || (isTrackSupported(i) && (format.id?.toIntOrNull() ?: -1) in adaptiveIds &&
            format.sampleMimeType == mime && format.bitrate in 2..ceiling.bitrate &&
            format.width in 1..ceiling.width && format.height in 1..ceiling.height)
    }
}
