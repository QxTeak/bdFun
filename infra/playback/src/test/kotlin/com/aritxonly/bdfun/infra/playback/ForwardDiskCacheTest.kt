package com.aritxonly.bdfun.infra.playback

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.ByteArrayDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceInputStream
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.job
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode
import java.io.File

@OptIn(UnstableApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
@SQLiteMode(SQLiteMode.Mode.LEGACY)
class ForwardDiskCacheTest {
    private lateinit var directory: File
    private lateinit var cache: SimpleCache
    private val bytes = ByteArray(128) { it.toByte() }
    private val url = "https://example.invalid/video"
    private val requests = mutableListOf<DataSpec>()
    private val upstream = DataSource.Factory {
        val source = ByteArrayDataSource(bytes)
        object : DataSource by source {
            override fun open(dataSpec: DataSpec): Long {
                requests.add(dataSpec)
                return source.open(dataSpec)
            }
        }
    }

    @Before fun setup() {
        directory = File(RuntimeEnvironment.getApplication().cacheDir, "forward-${System.nanoTime()}")
        cache = SimpleCache(directory, LeastRecentlyUsedCacheEvictor(1024 * 1024),
            StandaloneDatabaseProvider(RuntimeEnvironment.getApplication()))
    }

    @After fun cleanup() {
        cache.release()
        directory.deleteRecursively()
    }

    private fun frontier(next: Long, end: Long = 128): ReadFrontier {
        val request = DataSpec.Builder().setUri(url).setPosition(4).setLength(4).build()
        return ReadFrontier(request, next, end)
    }

    @Test fun completedPlaybackRangeDrivesPrefetchAndSeekDropsOldAnchor() = runBlocking {
        val disk = ForwardDiskCache(this, DiskRangeWriter(cache, upstream), null) { true }
        val reader = disk.observe(DataSource.Factory {
            val data = ByteArrayDataSource(bytes)
            object : DataSource by data {
                override fun getResponseHeaders() = mapOf("Content-Range" to listOf("bytes 4-7/128"))
            }
        })
        fun readForeground() {
            DataSourceInputStream(reader.createDataSource(), frontier(8).request).use { it.readBytes() }
        }
        readForeground()
        disk.invalidate()
        disk.schedule(true, 1_000, 0, 1f)
        coroutineContext.job.children.toList().joinAll()
        assertTrue(requests.isEmpty())
        readForeground()
        disk.schedule(false, 1_000, 0, 1f)
        assertTrue(requests.isEmpty())
        disk.schedule(true, 1_000, 0, 1f)
        coroutineContext.job.children.toList().joinAll()
        assertEquals(8L, requests.single().position)
        assertEquals(120L, requests.single().length)
        disk.close()
    }

    @Test fun fillsExactOffsetAndForegroundReadsCachedBytes() {
        val track = frontier(8)
        assertTrue(DiskRangeWriter(cache, upstream).fillOne(track, 16) { true })
        assertEquals(8L, requests.single().position)
        assertEquals(8L, requests.single().length)
        val foreground = CacheDataSource.Factory().setCache(cache).setUpstreamDataSourceFactory(upstream)
        val spec = DataSpec.Builder().setUri(url).setPosition(8).setLength(8).build()
        val actual = DataSourceInputStream(foreground.createDataSource(), spec).use { it.readBytes() }
        assertArrayEquals(bytes.copyOfRange(8, 16), actual)
        assertEquals(1, requests.size)
    }

    @Test fun skipsCachedSpanAndFillsOnlyNextHole() {
        val writer = DiskRangeWriter(cache, upstream)
        assertTrue(writer.fillOne(frontier(8), 12) { true })
        assertTrue(writer.fillOne(frontier(8), 16) { true })
        assertEquals(listOf(8L, 12L), requests.map { it.position })
        assertEquals(listOf(4L, 4L), requests.map { it.length })
        assertFalse(writer.fillOne(frontier(8), 16) { true })
    }

    @Test fun cancellationDoesNotCommitFetchedData() {
        val track = frontier(8)
        var checks = 0
        assertFalse(DiskRangeWriter(cache, upstream).fillOne(track, 16) { ++checks < 3 })
        assertTrue(cache.getCachedLength(track.key, 8, 8) < 0)
    }

    @Test fun truncatedUpstreamDoesNotCommitPartialRange() {
        val short = DataSource.Factory { ByteArrayDataSource(bytes.copyOf(12)) }
        val track = frontier(8)
        assertFalse(DiskRangeWriter(cache, short).fillOne(track, 16) { true })
        assertTrue(cache.getCachedLength(track.key, 8, 8) < 0)
    }

    @Test fun frontierLimitRespectsRateSpeedResourceAndTrackCaps() {
        val track = frontier(100, 200L * 1024 * 1024)
        assertEquals(100L + 750_000, track.limit(200_000, 1f, false))
        assertEquals(100L + 1_500_000, track.limit(200_000, 2f, false))
        assertEquals(100L + 4 * 1024 * 1024, track.limit(100_000_000, 2f, true))
        assertEquals(100L + 64 * 1024 * 1024, track.limit(100_000_000, 2f, false))
        assertEquals(128L, frontier(100).limit(200_000, 1f, false))
        assertEquals(100L, track.limit(0, 1f, false))
    }
}
