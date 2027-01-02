package com.aritxonly.bdfun.feature.home.application

import com.aritxonly.bdfun.core.common.*
import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.model.feed.FeedPage
import com.aritxonly.bdfun.core.model.video.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class HomePrefetchTest {
    private fun item(n: Int, category: String = "game") = VideoItem("v$n", n.toLong(), "", "", "", "", 0, 0, 0, 0, 0,
        VideoItemExtras(categoryName = category,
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
    private var details = 0
    private val videos = object : VideoRepository {
        override suspend fun videoDetail(bvid: String): Outcome<VideoDetail> { details++; return Outcome.Failure(AppError.Network("offline")) }
        override suspend fun related(bvid: String): Outcome<List<VideoItem>> = Outcome.Success(emptyList())
    }
    private suspend fun holder(feed: Feed): HomeFeedStateHolder {
        feed.load = { Outcome.Success((1..10).map(::item)) }
        return HomeFeedStateHolder(feed, videos).apply { refreshLimit = 10; ensureLoaded() }
    }
    @Test fun fullPrefetchRefreshUsesNoFurtherRequestAndRepeatedTriggerDoesNothing() = runBlocking {
        val feed = Feed(); val state = holder(feed)
        feed.load = { Outcome.Success((11..20).map(::item)) }
        state.prefetchRefresh(); state.prefetchRefresh()
        assertEquals(2, feed.requests.size)
        assertTrue(feed.requests.last().prefetch)
        assertEquals("1", feed.requests.last().cursor?.value)
        withTimeout(200) { state.refresh() }
        assertEquals(2, feed.requests.size)
        assertEquals((11..20).map { "v$it" }, state.state.value.videos.take(10).map { it.bvid })
    }
    @Test fun cancelledPrefetchDoesNotPublish() = runBlocking {
        val feed = Feed(); val state = holder(feed)
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        feed.load = { pending.await() }
        val job = launch(start = CoroutineStart.UNDISPATCHED) { state.prefetchRefresh() }
        job.cancelAndJoin()
        feed.load = { Outcome.Success((21..30).map(::item)) }
        state.refresh()
        assertEquals("v21", state.state.value.videos.first().bvid)
    }
    @Test fun closeDiscardsInFlightPrefetch() = runBlocking {
        val feed = Feed(); val state = holder(feed)
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        feed.load = { pending.await() }
        val job = launch(start = CoroutineStart.UNDISPATCHED) { state.prefetchRefresh() }
        state.close(); pending.complete(Outcome.Success((11..20).map(::item))); job.join()
        assertEquals("v1", state.state.value.videos.first().bvid)
        state.prefetchRefresh(); assertEquals(2, feed.requests.size)
    }
    @Test fun modeChangeDiscardsOldPrefetch() = runBlocking {
        val feed = Feed(); val state = holder(feed)
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        feed.load = { pending.await() }
        val job = launch(start = CoroutineStart.UNDISPATCHED) { state.prefetchRefresh() }
        state.modeChanged(); pending.complete(Outcome.Success((11..20).map(::item))); job.join()
        feed.load = { Outcome.Success((21..30).map(::item)) }
        state.refresh()
        assertEquals("v21", state.state.value.videos.first().bvid)
    }
    @Test fun categoryExclusionsSkipMissingCategoriesWithoutDetails() = runBlocking {
        val feed = Feed(); val state = holder(feed)
        state.dismissRecommendation(item(1), category = "other"); state.commitDismissed()
        feed.load = { Outcome.Success(listOf(item(11, ""), item(12, "other"), item(13, "music"))) }
        state.prefetchRefresh()
        assertEquals(0, details)
        feed.load = { Outcome.Failure(AppError.Network("offline")) }
        state.refresh()
        assertEquals("v13", state.state.value.videos.first().bvid)
    }
    @Test fun insufficientPrefetchFillsGapWithNormalRefresh() = runBlocking {
        val feed = Feed(); val state = holder(feed)
        feed.load = { request -> Outcome.Success(if (request.prefetch) (11..16).map(::item) else (17..20).map(::item)) }
        state.prefetchRefresh(); state.refresh()
        assertEquals((11..20).map { "v$it" }, state.state.value.videos.take(10).map { it.bvid })
        assertEquals(3, feed.requests.size)
    }
    @Test fun refreshInvalidatesInFlightPrefetch() = runBlocking {
        val feed = Feed(); val state = holder(feed)
        val pending = CompletableDeferred<Outcome<List<VideoItem>>>()
        feed.load = { if (it.prefetch) pending.await() else Outcome.Success((21..30).map(::item)) }
        val job = launch(start = CoroutineStart.UNDISPATCHED) { state.prefetchRefresh() }
        state.refresh(); pending.complete(Outcome.Success((11..20).map(::item))); job.join()
        assertEquals("v21", state.state.value.videos.first().bvid)
        state.prefetchRefresh()
        assertEquals(4, feed.requests.size)
    }
}
