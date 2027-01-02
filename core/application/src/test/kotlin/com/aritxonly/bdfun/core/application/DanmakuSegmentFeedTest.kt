package com.aritxonly.bdfun.core.application

import com.aritxonly.bdfun.core.domain.DANMAKU_SEGMENT_MS
import com.aritxonly.bdfun.core.model.video.DanmakuItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DanmakuSegmentFeedTest {
    private fun item(id: Long, timeMs: Long) = DanmakuItem(
        timeMs = timeMs,
        mode = 1,
        color = 0xFFFFFF,
        size = 25f,
        text = "dm-$id",
        id = id,
    )

    @Test fun failedSegmentIsNotCachedAndRetriesAfterCooldown() = runBlocking {
        var now = 100_000L
        var seg9Calls = 0
        val seg9Item = item(901L, 8L * DANMAKU_SEGMENT_MS + 10_000L)
        val feed = DanmakuSegmentFeed(
            loader = { _, index ->
                if (index == 9) {
                    seg9Calls++
                    if (seg9Calls == 1) null else listOf(seg9Item)
                } else {
                    emptyList()
                }
            },
            retryCooldownMs = 15_000L,
            clockMs = { now },
        )

        // 42:00 触发窗口 [7, 8, 9]；第 9 段首次失败不应写入缓存
        feed.ensure(cid = 42L, positionMs = 7L * DANMAKU_SEGMENT_MS)
        assertEquals(1, seg9Calls)
        assertTrue(feed.items(42L).isEmpty())

        // 退避期（10s < 15s）内不重复请求
        now += 10_000L
        feed.ensure(cid = 42L, positionMs = 7L * DANMAKU_SEGMENT_MS + 10_000L)
        assertEquals(1, seg9Calls)

        // 退避期过后（再过 5s，累计 15s）自动重试并恢复第 9 段弹幕
        now += 5_000L
        feed.ensure(cid = 42L, positionMs = 8L * DANMAKU_SEGMENT_MS + 10_000L)
        assertEquals(2, seg9Calls)
        assertEquals(listOf(seg9Item), feed.items(42L))
    }

    @Test fun loaderExceptionDoesNotPoisonSegmentCache() = runBlocking {
        var now = 0L
        var attempts = 0
        val recovered = item(301L, 2L * DANMAKU_SEGMENT_MS + 5_000L)
        val feed = DanmakuSegmentFeed(
            loader = { _, index ->
                if (index == 3) {
                    attempts++
                    if (attempts == 1) throw RuntimeException("transient failure")
                    listOf(recovered)
                } else {
                    emptyList()
                }
            },
            retryCooldownMs = 10_000L,
            clockMs = { now },
        )

        feed.ensure(cid = 7L, positionMs = DANMAKU_SEGMENT_MS)
        assertEquals(1, attempts)
        assertTrue(feed.items(7L).isEmpty())

        now += 10_000L
        feed.ensure(cid = 7L, positionMs = DANMAKU_SEGMENT_MS + 10_000L)
        assertEquals(2, attempts)
        assertEquals(listOf(recovered), feed.items(7L))
    }

    @Test fun authoritativeEmptySegmentIsCachedWithoutRetrying() = runBlocking {
        var now = 0L
        var calls = 0
        val feed = DanmakuSegmentFeed(
            loader = { _, index ->
                if (index == 13) calls++
                emptyList()
            },
            retryCooldownMs = 1_000L,
            clockMs = { now },
        )

        feed.ensure(cid = 9L, positionMs = 11L * DANMAKU_SEGMENT_MS)
        now += 60_000L
        feed.ensure(cid = 9L, positionMs = 11L * DANMAKU_SEGMENT_MS + 30_000L)
        assertEquals(1, calls)
    }

    @Test fun cancellationDoesNotEnterCooldownAndAllowsImmediateRetry() = runBlocking {
        var attempts = 0
        val recovered = item(501L, 4L * DANMAKU_SEGMENT_MS + 1_000L)
        val feed = DanmakuSegmentFeed(
            loader = { _, index ->
                if (index == 5) {
                    attempts++
                    if (attempts == 1) throw CancellationException("page closed")
                    listOf(recovered)
                } else {
                    emptyList()
                }
            },
            retryCooldownMs = 60_000L,
            clockMs = { 0L },
        )

        var cancelled = false
        try {
            feed.ensure(cid = 11L, positionMs = 3L * DANMAKU_SEGMENT_MS)
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
        assertEquals(1, attempts)

        feed.ensure(cid = 11L, positionMs = 3L * DANMAKU_SEGMENT_MS)
        assertEquals(2, attempts)
        assertEquals(listOf(recovered), feed.items(11L))
    }

    @Test fun seedClearsFailureCooldownAndPopulatesSegment() = runBlocking {
        var calls = 0
        val feed = DanmakuSegmentFeed(
            loader = { _, _ ->
                calls++
                null
            },
            retryCooldownMs = 60_000L,
            clockMs = { 1_000L },
        )

        feed.ensure(cid = 15L, positionMs = 0L)
        val seeded = listOf(item(1L, 5_000L))
        feed.seed(15L, seeded)
        assertEquals(seeded, feed.items(15L))
        val beforeCalls = calls
        feed.ensure(cid = 15L, positionMs = 0L)
        assertEquals(beforeCalls, calls)
    }
}
