package com.aritxonly.bdfun

import com.aritxonly.bdfun.ui.ContentSwitch
import com.aritxonly.bdfun.ui.contentSwitchItem

import com.aritxonly.bdfun.feature.library.application.historyProgress
import com.aritxonly.bdfun.navigateToVideo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.ui.RelatedRow

internal fun androidx.compose.foundation.lazy.LazyListScope.spaceCollectionVideoItems(
    content: SpaceScreenContent, actions: SpaceScreenActions, motion: ContentSwitch<*>,
) {
    val context = actions.context
    val collectionVideos = com.aritxonly.bdfun.feature.space.application.sortSpaceVideos(content.snapshot.collection.items, content.ui.videoByPlay)
    val collectionLoading = content.snapshot.collection.loading
    // 每一条都作为独立的 Lazy 项，不再把几十条一起塞进一个 Column。
    // 这样滚动时只组合屏幕内可见的几行，投稿页不会一次卡住。
    itemsIndexed(
        items = collectionVideos,
        key = { _, video -> "collection-${video.bvid}" },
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
    if (collectionLoading) {
        if (!motion.switching) item(key = "collection-loading") { SpaceLoadingRow() }
    } else if (collectionVideos.isEmpty()) {
        item(key = "collection-empty") { SpaceEmpty("合集里还没有视频") }
    }
}
