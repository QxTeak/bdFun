package com.aritxonly.bdfun

import com.aritxonly.bdfun.ui.ContentSwitch
import com.aritxonly.bdfun.ui.contentSwitchItem

import com.aritxonly.bdfun.feature.library.application.historyProgress
import com.aritxonly.bdfun.navigateToVideo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.RelatedRow

internal fun androidx.compose.foundation.lazy.LazyListScope.spaceVideoItems(
    content: SpaceScreenContent, actions: SpaceScreenActions, motion: ContentSwitch<*>,
) {
    val context = actions.context
    val allVideos = content.snapshot.videos.items
    val videoLoading = content.snapshot.videos.loading
    itemsIndexed(
        items = allVideos,
        key = { _, video -> "video-${video.bvid}" },
    ) { index, video ->
        SpaceSubmissionVideoRow(modifier = Modifier.contentSwitchItem(motion, index)) {
            RelatedRow(
                item = video,
                isSubmission = true,
                history = content.snapshot.recent[video.bvid, video.cid]?.historyProgress(),
                metaLabel = com.aritxonly.bdfun.ui.formatDate(video.pubdate),
                onClick = {
                    navigateToVideo(context, video)
                },
                horizontalPadding = 0.dp,
            )
        }
    }
    if (videoLoading) {
        if (!motion.switching) item(key = "video-loading") { SpaceLoadingRow() }
    } else if (allVideos.isEmpty()) {
        item(key = "video-empty") { SpaceEmpty("还没有投稿") }
    }
}
