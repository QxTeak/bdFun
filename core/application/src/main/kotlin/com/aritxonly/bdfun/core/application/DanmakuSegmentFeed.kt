package com.aritxonly.bdfun.core.application

import com.aritxonly.bdfun.core.domain.DANMAKU_SEGMENT_MS
import com.aritxonly.bdfun.core.domain.danmakuSegmentWindow
import com.aritxonly.bdfun.core.model.video.DanmakuItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 视频弹幕的分段窗口：只保证「当前播放位置 ±1 段」已加载。
 *
 * 首次进视频时详情接口只会带回第 1、2 段；播放推进到新的一段时，
 * 由 [ensure] 补下前后各一段。这样不用在打开视频时把两小时的分段全部拉下来。
 */
class DanmakuSegmentFeed(
    private val retryCooldownMs: Long = 15_000L,
    private val clockMs: () -> Long = System::currentTimeMillis,
    private val loader: suspend (cid: Long, index: Int) -> List<DanmakuItem>?,
) {
    private val lock = Mutex()
    private val segments = object : LinkedHashMap<Pair<Long, Int>, List<DanmakuItem>>(12, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<Pair<Long, Int>, List<DanmakuItem>>?,
        ): Boolean = size > 12
    }
    /** 失败分段的退避记录：不写入 [segments] 防止进程内永久缓存为空，冷却过后自动重试。 */
    private val failedAt = object : LinkedHashMap<Pair<Long, Int>, Long>(32, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<Pair<Long, Int>, Long>?,
        ): Boolean = size > 64
    }
    private val inFlight = HashSet<Pair<Long, Int>>()

    private val mutableRevision = MutableStateFlow(0L)

    /** 段数据变化时自增；界面用它触发一次合并。 */
    val revision = mutableRevision.asStateFlow()

    /** 把详情接口已经带回的分段登记进缓存，避免又下载一遍。 */
    fun seed(cid: Long, items: List<DanmakuItem>) {
        if (cid <= 0L || items.isEmpty()) return
        val grouped = items.groupBy { (it.timeMs.coerceAtLeast(0L) / DANMAKU_SEGMENT_MS).toInt() + 1 }
        var changed = false
        synchronized(segments) {
            grouped.forEach { (index, list) ->
                val key = cid to index
                failedAt.remove(key)
                // 首屏数据代表这个 cid 的真实分段，必须允许覆盖：切集瞬间若有旧列表被
                // 误写进同一个 key，只填不覆盖会让这份脏数据一直占着，后续也再不会刷新。
                if (segments[key] != list) {
                    segments[key] = list
                    changed = true
                }
            }
        }
        if (changed) mutableRevision.update { it + 1 }
    }

    /** 保证当前段前后各一段已加载；同一段不会并发重复请求，失败段在退避结束后允许重试。 */
    suspend fun ensure(cid: Long, positionMs: Long) {
        if (cid <= 0L) return
        val window = danmakuSegmentWindow(positionMs)
        val now = clockMs()
        val missing = synchronized(segments) {
            window.filter { index ->
                val key = cid to index
                key !in segments && key !in inFlight && !isCoolingDown(key, now)
            }
        }
        if (missing.isEmpty()) return
        lock.withLock {
            for (index in missing) {
                val key = cid to index
                val attemptAt = clockMs()
                val already = synchronized(segments) {
                    if (key in segments || isCoolingDown(key, attemptAt) || !inFlight.add(key)) true else false
                }
                if (already) continue
                try {
                    val items = try {
                        loader(cid, index)
                    } catch (cancel: kotlinx.coroutines.CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        null
                    }
                    if (items != null) {
                        synchronized(segments) {
                            failedAt.remove(key)
                            segments[key] = items
                        }
                        mutableRevision.update { it + 1 }
                    } else {
                        synchronized(segments) {
                            if (key !in segments) failedAt[key] = clockMs()
                        }
                    }
                } finally {
                    // 取消时也要把在途标记清掉，否则这一段以后再也不会重试。
                    synchronized(segments) { inFlight.remove(key) }
                }
            }
        }
    }

    private fun isCoolingDown(key: Pair<Long, Int>, now: Long): Boolean {
        val failed = failedAt[key] ?: return false
        if (retryCooldownMs > 0L && now - failed in 0L until retryCooldownMs) return true
        failedAt.remove(key)
        return false
    }

    /** 当前 cid 已缓存的全部弹幕（按时间排序）。 */
    fun items(cid: Long): List<DanmakuItem> = synchronized(segments) {
        segments.entries.filter { it.key.first == cid }
            .flatMap { it.value }
            .sortedBy { it.timeMs }
    }
}
