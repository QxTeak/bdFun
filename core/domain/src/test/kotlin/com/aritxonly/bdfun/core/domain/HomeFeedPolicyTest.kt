package com.aritxonly.bdfun.core.domain

import com.aritxonly.bdfun.core.model.video.VideoItem
import com.aritxonly.bdfun.core.model.video.VideoItemExtras
import com.aritxonly.bdfun.core.model.video.RecommendationContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeFeedPolicyTest {
    @Test fun effectiveSourceUsesTokenCapabilityBeforeSetting() {
        assertEquals(HomeFeedSource.WebOnly, resolveHomeFeedSource(web = false, hasSession = true, hasAppToken = false))
        assertEquals(HomeFeedSource.Web, resolveHomeFeedSource(web = true, hasSession = true, hasAppToken = true))
        assertEquals(HomeFeedSource.Web, resolveHomeFeedSource(web = true, hasSession = false, hasAppToken = false))
        assertEquals(HomeFeedSource.App, resolveHomeFeedSource(web = false, hasSession = true, hasAppToken = true))
        assertEquals(HomeFeedSource.App, resolveHomeFeedSource(web = false, hasSession = false, hasAppToken = false))
    }

    @Test fun webOnlyCacheRejectsAppRecommendationCardsOnly() {
        val appCard = video(app = true)
        val webCard = video(app = false)

        assertFalse(HomeFeedSource.WebOnly.acceptsCachedRecommendation(appCard))
        assertTrue(HomeFeedSource.WebOnly.acceptsCachedRecommendation(webCard))
        assertTrue(HomeFeedSource.Web.acceptsCachedRecommendation(appCard))
        assertTrue(HomeFeedSource.App.acceptsCachedRecommendation(webCard))
    }

    private fun video(app: Boolean) = VideoItem(
        bvid = "BV1", aid = 1, title = "", cover = "", ownerName = "", ownerFace = "",
        ownerMid = 0, play = 0, danmaku = 0, duration = 0, pubdate = 0,
        extras = VideoItemExtras(recommendation = if (app) RecommendationContext() else null),
    )
}
