package com.aritxonly.bdfun.di

import android.content.Context
import com.aritxonly.bdfun.core.application.RecommendationOptimizer
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.domain.HomeFeedAction
import com.aritxonly.bdfun.core.domain.HomeFeedSource
import com.aritxonly.bdfun.core.domain.RecommendationStorage
import com.aritxonly.bdfun.core.domain.acceptsCachedRecommendation
import com.aritxonly.bdfun.core.model.feed.RecommendationArchive
import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.infra.storage.FileRecommendationStorage
import kotlinx.coroutines.CoroutineScope
import java.io.File
import java.security.MessageDigest

/** 由账号资源槽串行创建，首个首页之后的重建表示会话已切换。 */
internal class HomeFeedStart {
    private var action = HomeFeedAction.Cold
    fun next() = action.also { action = HomeFeedAction.LoginChange }
}

internal fun recommendationPageSize(context: Context?, page: Int, cardStyle: Int): Int {
    val phone = (context?.resources?.configuration?.screenWidthDp ?: 600) < 600
    return if (!phone || page != 1) 20 else if (cardStyle == 1) 5 else 10
}

internal fun createRecommendationOptimizer(
    context: Context?, scope: CoroutineScope, owner: () -> Pair<String, Long>,
): RecommendationOptimizer {
    val storage = context?.let { FileRecommendationStorage(File(it.filesDir, "recommendation")) }
        ?: object : RecommendationStorage {
            override fun read() = RecommendationArchive()
            override fun write(archive: RecommendationArchive) = Unit
        }
    return RecommendationOptimizer(storage, scope, {
        val (account, revision) = owner()
        val key = if (account.isEmpty()) "" else MessageDigest.getInstance("SHA-256")
            .digest(account.toByteArray()).joinToString("") { "%02x".format(it) }
        key to revision
    }, log = { com.aritxonly.bdfun.data.LogCollector.record("RECOMMENDATION", it) })
}

/** 两种排序的兜底快照分开保存，关闭优化不会读到优化后缓存的顺序。 */
internal fun homeFeedCacheFileName(account: Long, source: HomeFeedSource, optimized: Boolean): String {
    val sourceKey = when (source) {
        HomeFeedSource.App -> "app"
        HomeFeedSource.Web -> "web"
        HomeFeedSource.WebOnly -> "web_only"
    }
    val suffix = if (optimized) "_optimized" else ""
    return "home_feed/${account}_${sourceKey}$suffix.json"
}

internal fun createHomeRecommendationCache(
    context: Context, account: Long, source: () -> HomeFeedSource, optimizer: RecommendationOptimizer,
    prefetchDimensions: (List<VideoItem>) -> Unit = {},
): com.aritxonly.bdfun.core.domain.HomeFeedCache {
    fun delegate(current: HomeFeedSource) = com.aritxonly.bdfun.infra.storage.FileHomeFeedCache(
        File(context.cacheDir, homeFeedCacheFileName(account, current, optimizer.state.value.enabled)))
    return object : com.aritxonly.bdfun.core.domain.HomeFeedCache {
        override suspend fun read(): Outcome<List<VideoItem>> {
            val current = source()
            val result = when (val loaded = delegate(current).read()) {
                is Outcome.Success -> Outcome.Success(loaded.value.filter { current.acceptsCachedRecommendation(it) })
                is Outcome.Failure -> loaded
            }
            (result as? Outcome.Success)?.value?.take(4)?.let(prefetchDimensions)
            return result
        }
        override suspend fun write(items: List<VideoItem>): Outcome<Unit> {
            val current = source()
            return delegate(current).write(items.filter { current.acceptsCachedRecommendation(it) })
        }
    }
}
