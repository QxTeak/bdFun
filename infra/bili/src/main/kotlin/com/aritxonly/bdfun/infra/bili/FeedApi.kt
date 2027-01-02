package com.aritxonly.bdfun.infra.bili

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.aritxonly.bdfun.core.domain.*
import com.aritxonly.bdfun.core.model.video.*
import com.aritxonly.bdfun.infra.bili.mapper.*
import com.aritxonly.bdfun.infra.bili.BILI_APP_UA as APP_UA
import com.aritxonly.bdfun.infra.bili.BILI_APP as APP
import com.aritxonly.bdfun.infra.bili.BILI_APP_HEADERS as APP_HEADERS
import com.aritxonly.bdfun.infra.bili.cleanBiliHtml as cleanHtml

internal suspend fun BiliApiContext.recommend(request: HomeFeedRequest, web: Boolean, pageSize: Int = 20): List<VideoItem> = withContext(Dispatchers.IO) {
    // 首页状态页码从 1 开始；PiliPlus 的推荐刷新索引从 0 开始。
    val requestIndex = (request.page - 1).coerceAtLeast(0)
    val source = resolveHomeFeedSource(web, isLoggedIn, cookieJar.value("access_key").isNotBlank())
    if (request.prefetch) {
        return@withContext if (source == HomeFeedSource.App) appRecommend(request) else emptyList()
    }
    if (source == HomeFeedSource.WebOnly) {
        // 纯网页会话没有手机令牌，避免回退到无账号画像的游客推荐。
        val items = webRecommend(requestIndex, pageSize)
        if (!request.supplement) prefetchVideoDimensions(items.take(HOME_DIMENSION_LIMIT))
        return@withContext items
    }
    if (request.supplement) {
        return@withContext if (source == HomeFeedSource.Web) webRecommend(requestIndex, pageSize) else appRecommend(request)
    }
    var primaryError: Exception? = null
    val primary = try {
        if (source == HomeFeedSource.Web) webRecommend(requestIndex, pageSize) else appRecommend(request)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        primaryError = e
        emptyList()
    }
    if (primary.isNotEmpty()) {
        log(
            "FEED",
            "source=${if (source == HomeFeedSource.Web) "web" else "app"} count=${primary.size} " +
                "first=${primary.firstOrNull()?.bvid}",
        )
        prefetchVideoDimensions(primary.take(HOME_DIMENSION_LIMIT))
        return@withContext primary
    }

    // 纯网络错误说明整个网络都不通，立刻报错，避免再用另一个接口白等一轮。
    val netError = primaryError
    if (netError is BiliException && netError.code == -1) throw netError

    // Web 推荐失败/为空时用 App 推荐兜底，反之亦然；总比整页空白强。
    val fallback = try {
        if (source == HomeFeedSource.Web) appRecommend(request) else webRecommend(requestIndex, pageSize)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        emptyList()
    }
    if (fallback.isNotEmpty()) {
        log(
            "FEED",
            "source=${if (source == HomeFeedSource.Web) "web->app-fallback" else "app->web-fallback"} " +
                "count=${fallback.size} first=${fallback.firstOrNull()?.bvid}",
        )
        prefetchVideoDimensions(fallback.take(HOME_DIMENSION_LIMIT))
        return@withContext fallback
    }
    if (primaryError != null) throw primaryError
    emptyList()
}

internal suspend fun BiliApiContext.webRecommend(freshIndex: Int, pageSize: Int): List<VideoItem> {
    val data = dataRequest(
        "/x/web-interface/wbi/index/top/feed/rcmd",
        mapOf(
            "version" to "1",
            "fresh_type" to "4",
            "feed_version" to "V8",
            "fresh_idx" to freshIndex.toString(),
            "brush" to freshIndex.toString(),
            "homepage_ver" to "1",
            "ps" to pageSize.coerceIn(1, 20).toString(),
        ),
        signed = true,
    )
    return mapFeedVideos(data, "item", this@webRecommend::parseFeedVideo)
}

internal suspend fun BiliApiContext.appRecommend(request: HomeFeedRequest): List<VideoItem> {
    // App 推荐域名是 app.bilibili.com；用 api.bilibili.com 会 404，随后悄悄退回 Web 推荐。
    val access = cookieJar.value("access_key")
    val params = homeAppParams(request, access.isNotBlank())
    appSigner.sign(params, BILI_APP_KEY, BILI_APP_SEC, access)
    val data = dataRequest(
        "/x/v2/feed/index",
        params,
        base = APP,
        userAgent = PhoneClientIdentity.userAgent,
        headers = appRecommendHeaders(),
    )
    val mapped = mapAppRecommendations(data, ::cleanHtml)
    log("FEED", "app-raw=${mapped.rawCount} kept=${mapped.items.size}")
    return mapped.items
}

internal suspend fun BiliApiContext.portraitBatch(
    cursor: Long, page: Int, sessionId: String, seedAid: Long,
) = withContext(Dispatchers.IO) {
    // Story 以 display_id 翻页。进入新的视频流时重新生成会话，不复用首页会话。
    val params = mutableMapOf(
        "build" to "8430300", "mobi_app" to "android", "platform" to "android",
        "device" to "android", "display_id" to page.toString(), "bvid" to "",
        "statistics" to BILI_APP_STATISTICS, "c_locale" to "zh_CN",
    )
    if (seedAid > 0) params["aid"] = seedAid.toString()
    signAppParams(params)
    val headers = APP_HEADERS + mapOf("session_id" to sessionId, "buvid" to cookieJar.value("buvid3"))
    val data = dataRequest("/x/v2/feed/index/story", params, base = APP,
        userAgent = APP_UA, headers = headers)
    val batch = com.aritxonly.bdfun.infra.bili.mapper.readPortraitBatch(data, cursor)
    log("FEED", "story page=$page idx=$cursor next=${batch.cursor} raw=${data.optJSONArray("items")?.length()} kept=${batch.items.size}")
    batch
}

internal suspend fun BiliApiContext.dislikeRecommendation(video: VideoItem, reason: RecommendationReason) {
    if (video.appRecommendation) {
        check(cookieJar.value("access_key").isNotBlank()) { "请重新扫码登录以提交 App 推荐反馈" }
        val params = mutableMapOf("goto" to "av", "id" to video.aid.toString(),
            "reason_id" to reason.id.toString(), "build" to "1", "mobi_app" to "android")
        signAppParams(params)
        dataRequest("/x/feed/dislike", params, base = APP)
    } else {
        postRequest("/x/web-interface/feedback/dislike", mapOf(
            "app_id" to "100", "platform" to "5", "from_spmid" to "", "spmid" to "333.1007.0.0",
            "goto" to "av", "id" to video.aid.toString(), "mid" to video.ownerMid.toString(),
            "track_id" to video.recommendationTrackId, "feedback_page" to "1",
            "reason_id" to reason.id.toString(), "csrf" to csrf), tolerateEmptyBody = false)
    }
}

/**
 * 撤销 App 推荐的“不感兴趣”反馈；参数与提交时一致（reason_id 也要带上），
 * 否则服务端会按“缺少来源反馈”返回参数错误。
 */
internal suspend fun BiliApiContext.cancelDislikeRecommendation(
    video: VideoItem, reason: RecommendationReason,
) {
    check(cookieJar.value("access_key").isNotBlank()) { "请重新扫码登录以撤销推荐反馈" }
    val params = mutableMapOf(
        "goto" to "av", "id" to video.aid.toString(),
        "reason_id" to reason.id.toString(),
        "build" to "1", "mobi_app" to "android",
    )
    signAppParams(params)
    dataRequest("/x/feed/dislike/cancel", params, base = APP)
}

internal suspend fun BiliApiContext.popular(page: Int = 1): PopularPage = withContext(Dispatchers.IO) {
    val data = dataRequest(
        "/x/web-interface/popular",
        mapOf("pn" to page.toString(), "ps" to "20"),
    )
    val pageData = readPopularPage(data, playOnly = true)
    prefetchVideoDimensions(pageData.videos)
    pageData
}

internal suspend fun BiliApiContext.ranking(rid: Int = 0): List<VideoItem> = withContext(Dispatchers.IO) {
    val data = dataRequest(
        "/x/web-interface/ranking/v2",
        mapOf("rid" to rid.toString(), "type" to "all"),
    )
    mapFeedVideos(data, "list", this@ranking::parseFeedVideo)
}

// ---------------------------------------------------------------- video

internal fun BiliApiContext.parseFeedVideo(item: JSONObject): VideoItem? =
    readFeedVideo(item)?.let { mapFeedVideo(it, ::cleanHtml) }
