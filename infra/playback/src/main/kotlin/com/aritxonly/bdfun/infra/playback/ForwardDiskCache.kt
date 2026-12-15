package com.aritxonly.bdfun.infra.playback

import android.content.Context
import android.net.ConnectivityManager
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.exoplayer.ExoPlayer
import com.aritxonly.bdfun.core.application.PlaybackSource
import java.io.IOException
import kotlinx.coroutines.*

private const val DISK_MIB = 1024L * 1024
private const val BLOCK = 512 * 1024

/** 仅由正常播放完成的 Range 推进锚点，预取本身不能无限扩大窗口。 */
@OptIn(UnstableApi::class)
internal data class ReadFrontier(val request: DataSpec, val next: Long, val end: Long) {
    val key: String = CacheKeyFactory.DEFAULT.buildCacheKey(request)

    fun limit(bitrate: Int, speed: Float, audio: Boolean): Long {
        val bytes = (bitrate.toDouble() * speed * 30 / 8).toLong()
        val cap = if (audio) 4 * DISK_MIB else 64 * DISK_MIB
        return next + minOf(end - next, bytes.coerceIn(0, cap))
    }
}

/** 在网络读取结束后才短暂占用缓存孔洞。播放线程始终可以直接取数。 */
@OptIn(UnstableApi::class)
internal class DiskRangeWriter(private val cache: Cache, private val upstream: DataSource.Factory) {
    private val buffer by lazy { ByteArray(BLOCK) }

    fun fillOne(track: ReadFrontier, limit: Long, active: () -> Boolean): Boolean {
        var start = track.next
        val end = minOf(limit, track.end)
        while (start < end && active()) {
            val available = cache.getCachedLength(track.key, start, end - start)
            if (available > 0) {
                start += available
                continue
            }
            val size = minOf(-available, buffer.size.toLong()).toInt()
            if (size <= 0) return false
            val spec = track.request.buildUpon().setPosition(start).setLength(size.toLong()).build()
            if (!fetch(spec, size, active) || !active()) return false
            val hole = cache.startReadWriteNonBlocking(track.key, start, size.toLong()) ?: return false
            if (hole.isCached) return false
            try {
                if (!active() || hole.length in 0L until size.toLong()) return false
                val file = cache.startFile(track.key, start, size.toLong())
                try {
                    file.outputStream().use { it.write(buffer, 0, size) }
                    if (!active()) {
                        file.delete()
                        return false
                    }
                    cache.commitFile(file, size.toLong())
                    return true
                } catch (error: IOException) {
                    file.delete()
                    throw error
                }
            } finally {
                cache.releaseHoleSpan(hole)
            }
        }
        return false
    }

    private fun fetch(spec: DataSpec, size: Int, active: () -> Boolean): Boolean {
        val data = upstream.createDataSource()
        try {
            data.open(spec)
            val range = data.responseHeaders.entries.firstOrNull { it.key.equals("Content-Range", true) }
                ?.value?.firstOrNull()
            if (range != null && !range.startsWith("bytes ${spec.position}-", ignoreCase = true)) return false
            var offset = 0
            while (offset < size && active()) {
                val read = data.read(buffer, offset, size - offset)
                if (read <= 0) return false
                offset += read
            }
            return offset == size
        } finally {
            data.close()
        }
    }
}

/** 每个播放源只允许一个串行预取任务，前台请求、换轨、定位和退出均可抢占。 */
@OptIn(UnstableApi::class)
internal class ForwardDiskCache(
    private val scope: CoroutineScope,
    private val writer: DiskRangeWriter,
    private val audioUrl: String?,
    private val allowed: () -> Boolean,
) {
    private val lengths = mutableMapOf<String, Long>()
    private var video: ReadFrontier? = null
    private var audio: ReadFrontier? = null
    private var generation = 0L
    private var activeReads = 0
    private var job: Job? = null
    private var nextCheck = 0L
    private var completed = emptyList<Pair<ReadFrontier, Long>>()
    private var closed = false

    @Synchronized fun invalidate() {
        generation++
        job?.cancel()
        completed = emptyList()
        video = null
        audio = null
    }

    @Synchronized fun close() {
        closed = true
        invalidate()
    }

    @Synchronized private fun begin(): Long {
        job?.cancel()
        activeReads++
        return generation
    }

    @Synchronized private fun finish(token: Long, frontier: ReadFrontier?) {
        activeReads--
        if (closed || token != generation || frontier == null) return
        val end = if (frontier.end > 0) {
            lengths[frontier.key] = frontier.end
            frontier.end
        } else lengths[frontier.key] ?: return
        val next = if (frontier.next < end) frontier.copy(end = end) else null
        if (frontier.request.uri.toString() == audioUrl) audio = next else video = next
    }

    fun observe(factory: DataSource.Factory) = DataSource.Factory {
        ForegroundRange(factory.createDataSource(), ::begin, ::finish)
    }

    fun update(player: ExoPlayer, constrained: Boolean) {
        val speed = player.playbackParameters.speed
        val ready = player.isPlaying && !player.isLoading && !constrained &&
            player.totalBufferedDuration >= 8_000 * speed && player.videoFormat != null
        schedule(ready, player.videoFormat?.bitrate ?: 0, player.audioFormat?.bitrate ?: 0, speed)
    }

    @Synchronized fun schedule(ready: Boolean, videoRate: Int, audioRate: Int, speed: Float) {
        if (!ready || closed || activeReads > 0) {
            job?.cancel()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now < nextCheck || job?.isCompleted == false) return
        val windows = listOfNotNull(
            audio?.let { it to it.limit(audioRate, speed, true) },
            video?.let { it to it.limit(videoRate, speed, false) },
        ).filter { (track, end) -> end > track.next }
        if (windows.isEmpty() || windows == completed) return
        nextCheck = now + 3_000
        job = scope.launch(Dispatchers.IO) {
            try {
                val pending = windows.toMutableList()
                // 即使多个播放器争用 LRU，也不反复补齐刚被淘汰的分片。
                var blocksLeft = windows.sumOf { (track, end) -> (end - track.next + BLOCK - 1) / BLOCK } + 8
                while (isActive && pending.isNotEmpty() && blocksLeft > 0 && allowed()) {
                    val (track, end) = pending.removeAt(0)
                    if (runInterruptible { writer.fillOne(track, end) { isActive } }) {
                        blocksLeft--
                        pending.add(track to end)
                    }
                }
                if (pending.isEmpty() || blocksLeft <= 0) {
                    synchronized(this@ForwardDiskCache) {
                        if (isActive) completed = windows
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                ensureActive()
                // 签名过期、网络失败或缓存不可写时退回前台按需读取。
                synchronized(this@ForwardDiskCache) { nextCheck = SystemClock.elapsedRealtime() + 30_000 }
            }
        }
    }

    companion object {
        fun create(context: Context, scope: CoroutineScope, cache: Cache, source: PlaybackSource): ForwardDiskCache {
            val http = DefaultHttpDataSource.Factory().setUserAgent(source.userAgent)
                .setDefaultRequestProperties(source.headers).setConnectTimeoutMs(2_500).setReadTimeoutMs(2_500)
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val writer = DiskRangeWriter(cache, AlternateDataSource.Factory(http))
            return ForwardDiskCache(scope, writer, source.audioUrl) {
                !manager.isActiveNetworkMetered && context.cacheDir.usableSpace > 256 * DISK_MIB
            }
        }
    }
}

/** 以服务器确认的资源总长度为边界；只接受完整交付的有界 HTTP 分片。 */
@OptIn(UnstableApi::class)
private class ForegroundRange(
    private val data: DataSource,
    private val begin: () -> Long,
    private val finish: (Long, ReadFrontier?) -> Unit,
) : DataSource by data {
    private var token: Long? = null
    private var spec: DataSpec? = null
    private var count = 0L
    private var total = 0L

    override fun open(dataSpec: DataSpec): Long {
        token = begin()
        count = 0
        total = 0
        spec = dataSpec.takeIf {
            it.httpMethod == DataSpec.HTTP_METHOD_GET && it.length > 0 &&
                (it.uri.scheme == "https" || it.uri.scheme == "http")
        }
        val result = data.open(dataSpec)
        if (spec != null) captureLength()
        return result
    }

    private fun captureLength() {
        val range = data.responseHeaders.entries.firstOrNull { it.key.equals("Content-Range", true) }
            ?.value?.firstOrNull() ?: return
        total = range.substringAfterLast('/', "").toLongOrNull() ?: 0L
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val read = data.read(buffer, offset, length)
        if (read > 0) count += read
        if (total == 0L && count == spec?.length) captureLength()
        return read
    }

    override fun close() {
        val id = token ?: return data.close()
        token = null
        var result: ReadFrontier? = null
        try {
            data.close()
            val request = spec ?: return
            if (count == request.length && count <= Long.MAX_VALUE - request.position) {
                result = ReadFrontier(request, request.position + count, total)
            }
        } finally {
            finish(id, result)
        }
    }
}
