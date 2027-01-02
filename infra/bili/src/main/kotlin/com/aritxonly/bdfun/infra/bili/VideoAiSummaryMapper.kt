package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.VideoAiSection
import com.aritxonly.bdfun.core.domain.VideoAiSummary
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
                    val content = parts?.optJSONObject(partIndex)?.optString("content", "")?.trim().orEmpty()
                    if (content.isNotEmpty()) add(content)
                }
            }
            val title = row.optString("title", "").trim()
            if (title.isNotEmpty() || points.isNotEmpty()) {
                add(VideoAiSection(title, row.optLong("timestamp", 0), points))
            }
        }
    }
    return if (summary.isEmpty() && outline.isEmpty()) null else VideoAiSummary(summary, outline)
}
