package com.aritxonly.bdfun.feature.home.application

import com.aritxonly.bdfun.core.common.*
import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.model.feed.FeedPage
import com.aritxonly.bdfun.core.model.video.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class HomeRefreshSupplementTest {
    private fun item(n: Int) = VideoItem("v$n", n.toLong(), "", "", "", "", 0, 0, 0, 0, 0,
        VideoItemExtras(categoryName = "game",
            recommendation = RecommendationContext(RecommendationCursor(n.toString()))))
    private class Feed : FeedRepository {
        val requests = mutableListOf<HomeFeedRequest>()
        var load: suspend (HomeFeedRequest) -> Outcome<List<VideoItem>> = { Outcome.Success(emptyList()) }
        override suspend fun recommend(request: HomeFeedRequest): Outcome<List<VideoItem>> {
            requests += request
            return load(request)
        }
        override suspend fun dynamics(offset: String): Outcome<FeedPage> = error("unused")
    }
    private val videos = object : VideoRepository {
        override suspend fun videoDetail(bvid: String): Outcome<VideoDetail> = Outcome.Failure(AppError.Network("offline"))
        override suspend fun related(bvid: String): Outcome<List<VideoItem>> = Outcome.Success(emptyList())
    }
    @Test fun sixPlusTwoPlusTwoAndNextPage() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success((1..16).map(::item)) } }
        val state = HomeFeedStateHolder(feed, videos).apply { refreshLimit = 10 }
        state.ensureLoaded()
        feed.load = { request -> Outcome.Success(when (request.page) {
            1 -> (17..18).map(::item); 2 -> (19..20).map(::item); else -> (21..22).map(::item)
        }) }
        state.refresh()
        assertEquals((11..20).map { "v$it" }, state.state.value.videos.take(10).map { it.bvid })
        assertEquals(listOf(1, 1, 2), feed.requests.map { it.page })
        assertTrue(feed.requests.last().supplement)
        assertEquals("11", feed.requests.last().cursor?.value)
        state.loadMore()
        assertEquals(3, feed.requests.last().page)
    }
    @Test fun sixFreshThenTwoSupplementPagesOfTwo() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success((1..10).map(::item)) } }
        val state = HomeFeedStateHolder(feed, videos).apply { refreshLimit = 10 }
        state.ensureLoaded()
        feed.load = { request -> Outcome.Success(when (request.page) {
            1 -> (11..16).map(::item); 2 -> (17..18).map(::item); else -> (19..20).map(::item)
        }) }
        state.refresh()
        assertEquals((11..20).map { "v$it" }, state.state.value.videos.take(10).map { it.bvid })
        assertEquals(listOf(1, 1, 2, 3), feed.requests.map { it.page })
        assertEquals(listOf("11", "11"), feed.requests.takeLast(2).map { it.cursor?.value })
        state.loadMore()
        assertEquals(4, feed.requests.last().page)
    }
    @Test fun duplicateNormalPageStillSupplementsTwice() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success((1..10).map(::item)) } }
        val state = HomeFeedStateHolder(feed, videos).apply { refreshLimit = 10 }
        state.ensureLoaded()
        feed.load = { request -> Outcome.Success(when (request.page) {
            1 -> (1..10).map(::item); 2 -> (11..12).map(::item); else -> (13..20).map(::item)
        }) }
        state.refresh()
        assertEquals((11..20).map { "v$it" }, state.state.value.videos.take(10).map { it.bvid })
        assertEquals(listOf(1, 1, 2, 3), feed.requests.map { it.page })
    }
    @Test fun timeoutOnSecondSupplementKeepsFirstResults() = runBlocking {
        val feed = Feed().apply { load = { Outcome.Success((1..10).map(::item)) } }
        val state = HomeFeedStateHolder(feed, videos, requestTimeoutMs = 80).apply { refreshLimit = 10 }
        state.ensureLoaded()
        feed.load = { request -> when (request.page) {
            1 -> Outcome.Success(listOf(item(11)))
            2 -> Outcome.Success(listOf(item(12)))
            else -> { delay(1_000); Outcome.Success(listOf(item(13))) }
        } }
        state.refresh()
        assertEquals(listOf("v11", "v12"), state.state.value.videos.take(2).map { it.bvid })
        assertEquals(listOf(1, 1, 2, 3), feed.requests.map { it.page })
        assertNull(state.state.value.error)
    }
}
