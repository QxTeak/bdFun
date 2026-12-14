package com.aritxonly.bdfun.infra.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.TransferListener
import com.aritxonly.bdfun.core.application.PlaybackSource
import java.io.File

/** 进程内共用有界缓存，重播时可以读取之前已下载的媒体片段。 */
@OptIn(UnstableApi::class)
internal object PlaybackReplayCache {
    private const val MAX_BYTES = 512L * 1024 * 1024
    @Volatile private var cache: SimpleCache? = null

    fun wrap(context: Context, upstream: DataSource.Factory): DataSource.Factory {
        val instance = available(context) ?: return upstream
        return wrap(instance, upstream)
    }

    fun available(context: Context): SimpleCache? = runCatching { getCache(context.applicationContext) }.getOrNull()

    fun wrap(instance: SimpleCache, upstream: DataSource.Factory): DataSource.Factory {
        return CacheDataSource.Factory()
            .setCache(instance)
            .setUpstreamDataSourceFactory(upstream)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    private fun getCache(context: Context): SimpleCache = cache ?: synchronized(this) {
        cache ?: SimpleCache(
            File(context.cacheDir, "playback_replay"),
            LeastRecentlyUsedCacheEvictor(MAX_BYTES),
            StandaloneDatabaseProvider(context),
        ).also { cache = it }
    }
}

@OptIn(UnstableApi::class)
internal fun playbackUpstream(
    context: Context,
    source: PlaybackSource,
    transferCounter: TransferListener,
    monitor: NetworkSampleListener,
): DataSource.Factory {
    val http = DefaultHttpDataSource.Factory()
        .setTransferListener(transferCounter)
        .setConnectTimeoutMs(5_000).setReadTimeoutMs(10_000)
        .setUserAgent(source.userAgent).setDefaultRequestProperties(source.headers)
    return AlternateDataSource.Factory(monitor, DefaultDataSource.Factory(context, http))
}
