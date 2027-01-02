package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.feed.FeedPage

data class PortraitBatch(val items: List<VideoItem>, val cursor: Long)

fun interface PortraitFeedRepository {
    suspend fun load(cursor: Long): Outcome<PortraitBatch>
    suspend fun loadPage(cursor: Long, page: Int, sessionId: String, seedAid: Long): Outcome<PortraitBatch> =
        load(cursor)
    suspend fun fallback(page: Int): Outcome<List<VideoItem>> = Outcome.Success(emptyList())
}

enum class HomeFeedAction { Cold, Refresh, Append, LoginChange, PullDown }

data class HomeFeedRequest(val page: Int, val action: HomeFeedAction, val idx: Long = 0L)

interface FeedRepository {
    suspend fun recommend(request: HomeFeedRequest): Outcome<List<VideoItem>>
    suspend fun dynamics(offset: String): Outcome<FeedPage>
}
