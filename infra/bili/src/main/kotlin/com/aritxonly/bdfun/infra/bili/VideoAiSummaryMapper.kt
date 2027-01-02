package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.VideoAiPoint
import com.aritxonly.bdfun.core.domain.VideoAiSection
import com.aritxonly.bdfun.core.domain.VideoAiSummary
import com.aritxonly.bdfun.core.domain.VideoAiSummaryResult
import org.json.JSONObject

internal fun aiSummaryParams(bvid: String, cid: Long, upMid: Long): Map<String, String> = buildMap {
    put("bvid", bvid)
    put("cid", cid.toString())
    if (upMid > 0) put("up_mid", upMid.toString())
}

internal fun mapVideoAiSummary(data: JSONObject): VideoAiSummary? {
    val model = data.optJSONObject("model_result") ?: return null
    val summary = model.optString("summary", "").trim()
    val rows = model.optJSONArray("outline")
    val outline = buildList {
        for (index in 0 until (rows?.length() ?: 0)) {
            val row = rows?.optJSONObject(index) ?: continue
            val parts = row.optJSONArray("part_outline")
            val points = buildList {
                for (partIndex in 0 until (parts?.length() ?: 0)) {
                    val part = parts?.optJSONObject(partIndex) ?: continue
                    val content = part.optString("content", "").trim()
                    if (content.isNotEmpty()) {
                        add(VideoAiPoint(content, part.optLong("timestamp", -1L).takeIf { it >= 0 }))
                    }
                }
            }
            val title = row.optString("title", "").trim()
            if (title.isNotEmpty() || points.isNotEmpty()) {
                add(VideoAiSection(title, points))
            }
        }
    }
    return if (summary.isEmpty() && outline.isEmpty()) null else VideoAiSummary(summary, outline)
}

internal fun mapVideoAiSummaryResult(data: JSONObject): VideoAiSummaryResult = when (data.optInt("code", 0)) {
    0 -> VideoAiSummaryResult(summary = mapVideoAiSummary(data))
    1 -> VideoAiSummaryResult(processing = true)
    else -> VideoAiSummaryResult()
}
