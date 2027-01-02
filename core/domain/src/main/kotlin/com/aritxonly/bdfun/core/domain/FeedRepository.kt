package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.video.RecommendationCursor
import com.aritxonly.bdfun.core.model.feed.FeedPage

data class PortraitBatch(val items: List<VideoItem>, val cursor: Long)

fun interface PortraitFeedRepository {
    suspend fun load(cursor: Long): Outcome<PortraitBatch>
    suspend fun loadPage(cursor: Long, page: Int, sessionId: String, seedAid: Long): Outcome<PortraitBatch> =
        load(cursor)
    suspend fun fallback(page: Int): Outcome<List<VideoItem>> = Outcome.Success(emptyList())
}

enum class HomeFeedAction { Cold, Refresh, Append, LoginChange, PullDown }

/** 实际请求来源由登录凭证和用户设置共同决定，缓存也按此区分。 */
enum class HomeFeedSource { App, Web, WebOnly }

fun resolveHomeFeedSource(web: Boolean, hasSession: Boolean, hasAppToken: Boolean): HomeFeedSource = when {
    hasSession && !hasAppToken -> HomeFeedSource.WebOnly
    web -> HomeFeedSource.Web
    else -> HomeFeedSource.App
}

data class HomeFeedRequest(
    val page: Int,
    val action: HomeFeedAction,
    /** 上一批返回的不透明翻页凭证；具体编码和解释都留在 infra。 */
    val cursor: RecommendationCursor? = null,
    /** 补齐刷新行数时只取卡片，避免触发额外的逐条详情和跨源重试。 */
    val supplement: Boolean = false,
    /** 为下一次刷新预留一批卡片，是否可用由具体来源决定。 */
    val prefetch: Boolean = false,
)

interface FeedRepository {
    suspend fun recommend(request: HomeFeedRequest): Outcome<List<VideoItem>>
    suspend fun dynamics(offset: String): Outcome<FeedPage>
}
