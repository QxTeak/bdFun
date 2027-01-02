package com.aritxonly.bdfun.di

import com.aritxonly.bdfun.core.domain.HomeFeedSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RecommendationAssemblyTest {
    @Test fun cacheFileSeparatesEffectiveSourceAndSortMode() {
        assertEquals("home_feed/1_app.json", homeFeedCacheFileName(1L, HomeFeedSource.App, optimized = false))
        assertNotEquals(
            homeFeedCacheFileName(1L, HomeFeedSource.Web, optimized = false),
            homeFeedCacheFileName(1L, HomeFeedSource.WebOnly, optimized = false),
        )
        assertNotEquals(
            homeFeedCacheFileName(1L, HomeFeedSource.App, optimized = false),
            homeFeedCacheFileName(1L, HomeFeedSource.App, optimized = true),
        )
    }
}
