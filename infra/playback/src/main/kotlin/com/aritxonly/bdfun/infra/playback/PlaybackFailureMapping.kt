package com.aritxonly.bdfun.infra.playback

import androidx.media3.common.PlaybackException
import com.aritxonly.bdfun.core.application.PlaybackFailure
import com.aritxonly.bdfun.core.domain.MALFORMED_HEVC_CONFIG_FAILURE
import com.aritxonly.bdfun.core.domain.isMalformedHevcConfigFailure

internal fun PlaybackException.toPlaybackFailure(): PlaybackFailure {
    val code = if (isMalformedHevcConfigFailure()) MALFORMED_HEVC_CONFIG_FAILURE else errorCodeName
    return PlaybackFailure(code, message)
}
