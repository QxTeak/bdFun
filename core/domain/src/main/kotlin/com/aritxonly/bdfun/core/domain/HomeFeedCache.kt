package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.model.video.VideoItem

/** Web-only 会话没有 App 令牌，旧缓存里的 App 卡片不能继续展示或反馈。 */
fun HomeFeedSource.acceptsCachedRecommendation(item: VideoItem): Boolean =
    this != HomeFeedSource.WebOnly || !item.appRecommendation

/** 缓存只用于首屏兜底，更新失败不能清空已有列表。 */
interface HomeFeedCache {
    suspend fun read(): Outcome<List<VideoItem>>
    suspend fun write(items: List<VideoItem>): Outcome<Unit>
}
