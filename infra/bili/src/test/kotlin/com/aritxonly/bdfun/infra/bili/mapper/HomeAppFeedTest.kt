package com.aritxonly.bdfun.infra.bili.mapper

import com.aritxonly.bdfun.infra.bili.homeAppParams
import com.aritxonly.bdfun.core.domain.HomeFeedAction
import com.aritxonly.bdfun.core.domain.HomeFeedRequest
import com.aritxonly.bdfun.core.domain.HomeFeedSource
import com.aritxonly.bdfun.core.domain.resolveHomeFeedSource
import com.aritxonly.bdfun.core.model.video.RecommendationCursor
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class HomeAppFeedTest {
    @Test fun effectiveSourceUsesSettingsAndAvailableToken() {
        assertEquals(HomeFeedSource.WebOnly, resolveHomeFeedSource(web = false, hasSession = true, hasAppToken = false))
        assertEquals(HomeFeedSource.Web, resolveHomeFeedSource(web = true, hasSession = true, hasAppToken = true))
        assertEquals(HomeFeedSource.Web, resolveHomeFeedSource(web = true, hasSession = false, hasAppToken = false))
        assertEquals(HomeFeedSource.App, resolveHomeFeedSource(web = false, hasSession = true, hasAppToken = true))
        assertEquals(HomeFeedSource.App, resolveHomeFeedSource(web = false, hasSession = false, hasAppToken = false))
    }

    @Test fun actionsCarryServerCursorAndOneShotEvents() {
        fun params(action: HomeFeedAction, loggedIn: Boolean = true) =
            homeAppParams(HomeFeedRequest(7, action, RecommendationCursor("9876543210")), loggedIn)
        val first = params(HomeFeedAction.Cold)
        assertEquals("android", first["mobi_app"])
        assertEquals("9170300", first["build"])
        assertEquals("9.17.0", JSONObject(first.getValue("statistics")).getString("version"))
        assertEquals("cold", first["open_event"])
        assertEquals("0", first["flush"])
        assertEquals("0", first["idx"])
        assertEquals("2", first["login_event"])
        assertEquals("1", params(HomeFeedAction.Cold, false)["login_event"])
        val change = params(HomeFeedAction.LoginChange, false)
        assertEquals("21", change["flush"])
        assertEquals("1", change["login_event"])
        assertEquals("0", change["idx"])
        assertEquals("", change["open_event"])
        for ((action, flush) in listOf(HomeFeedAction.PullDown to "6",
            HomeFeedAction.Refresh to "7", HomeFeedAction.Append to "8")) {
            val next = params(action)
            assertEquals("9876543210", next["idx"])
            assertEquals((action != HomeFeedAction.Append).toString(), next["pull"])
            assertEquals(flush, next["flush"])
            assertEquals("0", next["login_event"])
            assertEquals("", next["open_event"])
        }
    }

    @Test fun mixedFeedPreservesServerOrderWithoutAdsOrDisabledCards() {
        val data = JSONObject("""{"items":[
            {"card_goto":"av","param":"9","idx":9876543210},
            {"card_goto":"av","param":"8","ad_info":{}},
            {"card_goto":"ad","param":"7"},
            {"card_goto":"av","param":"6","can_play":0},
            {"card_goto":"av","param":"3"}
        ]}""")
        val items = mapAppRecommendations(data) { it }.items
        assertEquals(listOf(9L, 3L), items.map { it.aid })
        assertEquals("9876543210", items.first().recommendationCursor?.value)
    }
}
