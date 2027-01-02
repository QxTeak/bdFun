package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.VideoAiPoint
import com.aritxonly.bdfun.core.domain.VideoAiSection
import com.aritxonly.bdfun.core.domain.VideoAiSummary
import com.aritxonly.bdfun.core.domain.VideoAiSummaryResult
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoAiSummaryMapperTest {
    @Test fun mapsSummaryAndPointTimestampsFromPartOutline() {
        val data = JSONObject("""{"code":0,"model_result":{"summary":" 概览 ","outline":[{"title":" 第一节 ","part_outline":[{"timestamp":88,"content":" 要点 "},{"timestamp":150,"content":"第二点"},{"content":"无时间点"},{"content":""}]}]}}""")
        val expected = VideoAiSummary("概览", listOf(VideoAiSection("第一节", listOf(
            VideoAiPoint("要点", 88), VideoAiPoint("第二点", 150), VideoAiPoint("无时间点", null),
        ))))
        assertEquals(expected, mapVideoAiSummary(data))
    }

    @Test fun emptyContentIsAbsentAndOutlineAloneIsPresent() {
        assertNull(mapVideoAiSummary(JSONObject("""{"code":0}""")))
        assertNull(mapVideoAiSummary(JSONObject("""{"model_result":{"summary":" ","outline":[{}]}}""")))
        assertEquals(VideoAiSummary("", listOf(VideoAiSection("章节", emptyList()))),
            mapVideoAiSummary(JSONObject("""{"model_result":{"outline":[{"title":"章节"}]}}""")))
    }

    @Test fun separatesProcessingUnsupportedAndReadyResponses() {
        assertEquals(VideoAiSummaryResult(processing = true), mapVideoAiSummaryResult(JSONObject("""{"code":1}""")))
        assertEquals(VideoAiSummaryResult(), mapVideoAiSummaryResult(JSONObject("""{"code":2,"model_result":{"summary":"忽略"}}""")))
        assertEquals(VideoAiSummaryResult(summary = VideoAiSummary("概览", emptyList())),
            mapVideoAiSummaryResult(JSONObject("""{"code":0,"model_result":{"summary":"概览"}}""")))
    }

    @Test fun requestIncludesOnlyPositiveUploaderId() {
        assertEquals(mapOf("bvid" to "BV1", "cid" to "42", "up_mid" to "7"), aiSummaryParams("BV1", 42, 7))
        assertEquals(mapOf("bvid" to "BV1", "cid" to "42"), aiSummaryParams("BV1", 42, 0))
    }
}
