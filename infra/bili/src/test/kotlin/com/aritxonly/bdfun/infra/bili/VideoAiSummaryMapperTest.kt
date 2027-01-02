package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.VideoAiSection
import com.aritxonly.bdfun.core.domain.VideoAiSummary
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoAiSummaryMapperTest {
    @Test fun mapsSummaryAndOutlineInSeconds() {
        val data = JSONObject("""{"model_result":{"summary":" 概览 ","outline":[{"title":" 第一节 ","timestamp":88,"part_outline":[{"timestamp":90,"content":" 要点 "},{"content":""}]}]}}""")
        assertEquals(VideoAiSummary("概览", listOf(VideoAiSection("第一节", 88, listOf("要点")))), mapVideoAiSummary(data))
    }

    @Test fun emptyContentIsAbsentAndOutlineAloneIsPresent() {
        assertNull(mapVideoAiSummary(JSONObject("""{"code":1}""")))
        assertNull(mapVideoAiSummary(JSONObject("""{"model_result":{"summary":" ","outline":[{}]}}""")))
        assertEquals(VideoAiSummary("", listOf(VideoAiSection("章节", 0, emptyList()))),
            mapVideoAiSummary(JSONObject("""{"model_result":{"outline":[{"title":"章节"}]}}""")))
    }

    @Test fun requestIncludesOnlyPositiveUploaderId() {
        assertEquals(mapOf("bvid" to "BV1", "cid" to "42", "up_mid" to "7"), aiSummaryParams("BV1", 42, 7))
        assertEquals(mapOf("bvid" to "BV1", "cid" to "42"), aiSummaryParams("BV1", 42, 0))
    }
}
