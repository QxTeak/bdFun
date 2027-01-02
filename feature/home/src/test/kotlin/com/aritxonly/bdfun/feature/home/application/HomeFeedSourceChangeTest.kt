package com.aritxonly.bdfun.feature.home.application

import com.aritxonly.bdfun.core.common.AppError
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.model.feed.FeedPage
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.video.VideoDetail
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFeedSourceChangeTest {
    private class Feed : FeedRepository {
        var calls = 0
        var load: suspend () -> Outcome<List<VideoItem>> = { Outcome.Success(emptyList()) }
        override suspend fun recommend(request: HomeFeedRequest): Outcome<List<VideoItem>> {
            calls++
            return load()
        }
        override suspend fun dynamics(offset: String): Outcome<FeedPage> = error("unused")
    }

    private val videos = object : VideoRepository {
        override suspend fun videoDetail(bvid: String): Outcome<VideoDetail> =
            Outcome.Failure(AppError.Network("offline"))
        override suspend fun related(bvid: String): Outcome<List<VideoItem>> = Outcome.Success(emptyList())
    }

    private fun item(id: String) = VideoItem(
        bvid = id, aid = 1, title = id, cover = "", ownerName = "", ownerFace = "",
        ownerMid = 0, play = 0, danmaku = 0, duration = 0, pubdate = 0,
    )

    @Test fun effectiveSourceChangeReplacesOldCardsOnRefresh() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("old"))) } }
        var source = HomeFeedSource.App
        val holder = HomeFeedStateHolder(feed, videos, source = { source })
        holder.ensureLoaded()

        source = HomeFeedSource.WebOnly
        feed.load = { Outcome.Success(listOf(item("new"))) }
        holder.refresh()

        assertEquals(listOf("new"), holder.state.value.videos.map { it.bvid })
    }

    @Test fun effectiveSourceChangeStopsPaginationAndRequestsReplacement() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success(listOf(item("old"))) } }
        var source = HomeFeedSource.App
        val holder = HomeFeedStateHolder(feed, videos, source = { source })
        holder.ensureLoaded()

        source = HomeFeedSource.WebOnly
        holder.loadMore()

        assertEquals(1, feed.calls)
        assertEquals(1, holder.state.value.refreshRequest)
        assertEquals(listOf("old"), holder.state.value.videos.map { it.bvid })
    }
}
