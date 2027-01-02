package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.DANMAKU_SEGMENT_MS
import com.aritxonly.bdfun.core.domain.danmakuSegmentCount
import com.aritxonly.bdfun.core.domain.danmakuSegmentWindow
import com.aritxonly.bdfun.core.domain.danmakuUserHash
import com.aritxonly.bdfun.core.model.video.DanmakuItem
import com.aritxonly.bdfun.infra.bili.BILI_API as API
import com.aritxonly.bdfun.infra.bili.BILI_UA as UA
import com.aritxonly.bdfun.infra.bili.mapper.parseDanmakuSegmentOrNull
import com.aritxonly.bdfun.infra.bili.mapper.parseDanmakuXml
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException

internal sealed interface DanmakuSegmentResponse {
    class Payload(val bytes: ByteArray) : DanmakuSegmentResponse
    data object Empty : DanmakuSegmentResponse
    data object Failed : DanmakuSegmentResponse
}

/**
 * 拉弹幕：与 BiliPai 一致走 protobuf 分段接口 seg.so，按播放位置只取「当前段 ±1」。
 *
 * 首次进视频只加载第 1、2 段；后续分段由 [BiliApiContext.danmakuSegment] 随播放位置补齐。
 * 分段弹幕全部为空（UP 关闭 / 服务端没有弹幕）时才退回旧 XML 接口，并只保留窗口内的数据。
 */
internal suspend fun BiliApiContext.danmaku(cid: Long, durationSec: Int = 0): List<DanmakuItem> =
    danmakuWindow(cid, danmakuSegmentWindow(0L, danmakuSegmentCount(durationSec)))

/** 并发拉取指定分段（带进程内缓存），返回合并后的弹幕。 */
internal suspend fun BiliApiContext.danmakuWindow(cid: Long, indices: List<Int>): List<DanmakuItem> =
    withContext(Dispatchers.IO) {
        if (cid <= 0L || indices.isEmpty()) return@withContext emptyList()
        val parsed = coroutineScope {
            indices.distinct().map { index ->
                async { danmakuSegmentOrNull(cid, index)?.takeIf { it.isNotEmpty() } }
            }.awaitAll()
        }.filterNotNull()
        if (parsed.isNotEmpty()) return@withContext parsed.flatten()
        danmakuXmlForWindow(cid, indices)
    }

/**
 * 单段弹幕：权威空段（如越界 304 / 有效空 protobuf）返回空列表并缓存；
 * 网络、风控或解析失败返回 null 且不缓存，交由上层退避重试。
 */
internal suspend fun BiliApiContext.danmakuSegmentOrNull(cid: Long, index: Int): List<DanmakuItem>? =
    withContext(Dispatchers.IO) {
        if (cid <= 0L || index <= 0) return@withContext null
        danmakuSegmentCache.get(cid, index)?.let { return@withContext it }
        ensureBuvid()
        val items = when (val response = fetchDanmakuSegmentResponse(http, cid, index, log)) {
            DanmakuSegmentResponse.Empty -> emptyList()
            DanmakuSegmentResponse.Failed -> return@withContext null
            is DanmakuSegmentResponse.Payload ->
                parseDanmakuSegmentOrNull(response.bytes, danmakuUserHash(mid)) ?: return@withContext null
        }
        danmakuSegmentCache.put(cid, index, items)
        items
    }

/** 公共入口：单段请求只返回该段（失败时返回 null，避免上层把瞬时故障永久缓存为空）。 */
internal suspend fun BiliApiContext.danmakuSegment(cid: Long, index: Int): List<DanmakuItem>? =
    danmakuSegmentOrNull(cid, index)

/** XML 兜底：只保留窗口内的时间段，避免为了 6 分钟弹幕拉整支视频。 */
private suspend fun BiliApiContext.danmakuXmlForWindow(cid: Long, indices: List<Int>): List<DanmakuItem> {
    val all = danmakuXml(cid)
    if (all.isEmpty()) return emptyList()
    val ranges = indices.distinct().map { index ->
        val start = (index - 1) * DANMAKU_SEGMENT_MS
        start..(start + DANMAKU_SEGMENT_MS)
    }
    return all.filter { item -> ranges.any { item.timeMs in it } }
}

/**
 * 拉取 seg.so 原始响应。
 *
 * 必须在 IO 线程内读完响应体（HTTP/1.1 下在主线程读 Socket 会抛 NetworkOnMainThreadException）；
 * 对瞬时 IO / 5xx 按与 [BiliHttpClient] 一致的策略重试，遇 412 记录风控日志且不立即重试。
 */
internal suspend fun fetchDanmakuSegmentResponse(
    http: BiliHttpClient,
    cid: Long,
    index: Int,
    log: (String, String) -> Unit,
    retryDelayMs: (Int) -> Long = ::httpRetryDelayMs,
): DanmakuSegmentResponse = withContext(Dispatchers.IO) {
    val request = Request.Builder()
        .url("$API/x/v2/dm/web/seg.so?type=1&oid=$cid&segment_index=$index")
        .header("User-Agent", UA)
        .header("Referer", "https://www.bilibili.com/")
        .get()
        .build()
    val attempts = httpRequestAttempts("GET")
    var lastReason = "unknown"
    for (attempt in 0 until attempts) {
        try {
            http.await(request).use { response ->
                val code = response.code
                val biliStatus = response.header("bili-status-code")?.toIntOrNull()
                if (code == 304 || biliStatus == -304) return@withContext DanmakuSegmentResponse.Empty
                if (code == 412) {
                    log("API", "risk control path=/x/v2/dm/web/seg.so http=412 cid=$cid seg=$index")
                    return@withContext DanmakuSegmentResponse.Failed
                }
                if (isRetryableHttpStatus(code)) {
                    lastReason = "http=$code"
                } else if (!response.isSuccessful) {
                    log("API", "fail path=/x/v2/dm/web/seg.so cid=$cid seg=$index http=$code")
                    return@withContext DanmakuSegmentResponse.Failed
                } else if (biliStatus != null && biliStatus != 0) {
                    log("API", "fail path=/x/v2/dm/web/seg.so cid=$cid seg=$index bili=$biliStatus")
                    return@withContext DanmakuSegmentResponse.Failed
                } else {
                    val bytes = response.body?.bytes() ?: ByteArray(0)
                    if (bytes.isNotEmpty()) return@withContext DanmakuSegmentResponse.Payload(bytes)
                    val contentType = response.header("Content-Type")
                        ?: response.body?.contentType()?.toString().orEmpty()
                    val isOctetStream = contentType.contains("octet-stream", ignoreCase = true)
                    if (attempt == attempts - 1 && isOctetStream) {
                        return@withContext DanmakuSegmentResponse.Empty
                    }
                    lastReason = "empty-body"
                }
            }
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (e: IOException) {
            lastReason = e.javaClass.simpleName
        } catch (e: Exception) {
            log("API", "fail path=/x/v2/dm/web/seg.so cid=$cid seg=$index err=${e.javaClass.simpleName}")
            return@withContext DanmakuSegmentResponse.Failed
        }
        if (attempt < attempts - 1) delay(retryDelayMs(attempt))
    }
    log("API", "fail path=/x/v2/dm/web/seg.so cid=$cid seg=$index reason=$lastReason")
    DanmakuSegmentResponse.Failed
}

internal suspend fun BiliApiContext.danmakuXml(cid: Long): List<DanmakuItem> = withContext(Dispatchers.IO) {
    val request = Request.Builder()
        .url("$API/x/v1/dm/list.so?oid=$cid")
        .header("User-Agent", UA)
        .header("Referer", "https://www.bilibili.com/")
        .get()
        .build()
    val bytes = http.await(request).use { response ->
        if (!response.isSuccessful) return@withContext emptyList()
        response.body?.bytes() ?: return@withContext emptyList()
    }
    val xml = decodeDanmakuBytes(bytes)
    parseDanmakuXml(xml, danmakuUserHash(mid))
}
