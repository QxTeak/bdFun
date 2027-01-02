package com.aritxonly.bdfun.infra.bili

import com.aritxonly.bdfun.core.domain.HomeFeedAction
import com.aritxonly.bdfun.core.domain.HomeFeedRequest
import java.util.UUID

internal const val HOME_DIMENSION_LIMIT = 4

internal fun homeAppParams(request: HomeFeedRequest, loggedIn: Boolean): MutableMap<String, String> {
    val action = request.action
    val cursor = request.cursor?.value?.toLongOrNull() ?: 0L
    val flush = when (action) {
        HomeFeedAction.Cold -> 0
        HomeFeedAction.PullDown -> 6
        HomeFeedAction.Refresh -> 7
        HomeFeedAction.Append -> 8
        HomeFeedAction.LoginChange -> 21
    }
    val starting = action == HomeFeedAction.Cold || action == HomeFeedAction.LoginChange
    return mutableMapOf(
        "idx" to if (starting) "0" else cursor.toString(),
        "flush" to flush.toString(),
        "pull" to (action != HomeFeedAction.Append).toString(),
        "login_event" to when {
            !starting -> "0"
            loggedIn -> "2"
            else -> "1"
        },
        "open_event" to if (action == HomeFeedAction.Cold) "cold" else "",
        "build" to PhoneClientIdentity.build.toString(),
        "mobi_app" to PhoneClientIdentity.mobiApp,
        "platform" to "android",
        "c_locale" to "zh_CN",
        "s_locale" to "zh_CN",
        "channel" to "master",
        "column" to "2",
        "device_type" to "0",
        "disable_rcmd" to "0",
        "fnval" to "976",
        "fnver" to "0",
        "force_host" to "2",
        "fourk" to "1",
        "guidance" to "0",
        "https_url_req" to "1",
        "qn" to "32",
        "recsys_mode" to "0",
        "statistics" to """{"appId":5,"platform":3,"version":"${PhoneClientIdentity.version}","abtest":""}""",
        "voice_balance" to "0",
    )
}

private val feedSession = UUID.randomUUID().toString().take(8)

internal fun BiliApiContext.appRecommendHeaders(): Map<String, String> = buildMap {
    cookieJar.value("buvid3").takeIf { it.isNotBlank() }?.let { put("buvid", it) }
    put("session_id", feedSession)
    val trace = UUID.randomUUID().toString().replace("-", "")
    put("x-bili-trace-id", "$trace:${trace.takeLast(16)}:0:0")
}
