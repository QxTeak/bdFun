package com.aritxonly.bdfun.feature.message.application

import com.aritxonly.bdfun.core.model.message.MessageItem

internal sealed interface MessageOpenTarget {
    data class Feed(val id: String?, val rootRpid: Long, val targetRpid: Long) : MessageOpenTarget
    data object MissingVideo : MessageOpenTarget
    data class Video(val rootRpid: Long, val targetRpid: Long) : MessageOpenTarget
}

internal fun messageOpenTarget(item: MessageItem, kind: MessageFeedKind): MessageOpenTarget {
    val looksLikeVideo = item.aid in 1L..9_999_999_999L
    val dynamicId = messageDynamicLinkId(item.nativeUri)
    val feedBusiness = item.businessId != 0 && item.businessId != 1
    val focus = if (kind == MessageFeedKind.Like) {
        item.targetRpid.takeIf { it > 0L } ?: item.sourceRpid
    } else {
        item.targetRpid.takeIf { it > 0L }
            ?: item.sourceRpid.takeIf { it > 0L }
            ?: item.rootRpid
    }
    val root = item.rootRpid.takeIf { it > 0L }
        ?: item.targetRpid.takeIf { it > 0L }
        ?: focus
    if (dynamicId != null || (feedBusiness && !looksLikeVideo)) {
        val feedId = dynamicId ?: item.aid.takeIf { it > Int.MAX_VALUE }?.toString()
        return MessageOpenTarget.Feed(feedId, root, focus)
    }
    if (item.aid <= 0L && item.bvid.isBlank()) return MessageOpenTarget.MissingVideo
    return MessageOpenTarget.Video(root, focus)
}

/** 通知有时把稿件和评论标识包在客户端路由中。 */
internal fun normalizeMessageLink(item: MessageItem): MessageItem {
    val uri = item.nativeUri.trim()
    val wrapped = commentPath.find(uri)
    val aid = wrapped?.takeIf { it.groupValues[1] == "1" }?.groupValues?.get(2)?.toLongOrNull()
    val videoId = videoPath.find(uri)?.groupValues?.drop(1)?.firstOrNull(String::isNotBlank)
    val nativeAid = aid ?: videoId?.let { id ->
        (if (id.startsWith("av", ignoreCase = true)) id.drop(2) else id).toLongOrNull()
    }
    val nativeBvid = videoId?.takeIf { it.startsWith("BV", ignoreCase = true) }
        ?.let { "BV" + it.drop(2) }
    val anchor = numericMessageParameter(uri, "comment_secondary_id")
        ?: if (wrapped != null) numericMessageParameter(uri, "anchor") else null
    val root = numericMessageParameter(uri, "comment_root_id")
        ?: wrapped?.groupValues?.get(3)?.toLongOrNull()
    return item.copy(navigation = item.navigation.copy(
        aid = nativeAid ?: item.aid,
        bvid = nativeBvid ?: if (nativeAid != null && nativeAid != item.aid) "" else item.bvid,
        businessId = if (nativeAid != null || nativeBvid != null) 1 else item.businessId,
        nativeUri = uri,
        rootRpid = root ?: item.rootRpid,
        targetRpid = anchor ?: item.targetRpid,
    ))
}

private val videoPath = Regex(
    "^(?:bilibili://video/(BV[0-9A-Za-z]{10}|(?:av)?[0-9]+)|https?://(?:(?:www|m)\\.)?bilibili\\.com/video/(BV[0-9A-Za-z]{10}|av[0-9]+))(?=[/?#]|$)",
    RegexOption.IGNORE_CASE,
)

private val commentPath = Regex(
    "^bilibili://comment/(?:detail|msg_fold)/([0-9]+)/([0-9]+)/([0-9]+)(?=[/?#]|$)",
    RegexOption.IGNORE_CASE,
)

private fun numericMessageParameter(link: String, key: String): Long? =
    link.substringBefore('#').substringAfter('?', "").split('&')
        .firstOrNull { it.substringBefore('=') == key }
        ?.substringAfter('=', "")?.toLongOrNull()?.takeIf { it > 0L }

private val dynamicPath = Regex(
    "^(?:bilibili://(?:dynamic|opus|following)/(?:detail/)?|https?://(?:(?:www\\.|m\\.)?bilibili\\.com/opus/|t\\.bilibili\\.com/))([0-9]+)(?=[/?#]|$)",
    RegexOption.IGNORE_CASE,
)

private fun messageDynamicLinkId(link: String): String? {
    dynamicPath.find(link)?.groupValues?.get(1)?.let { return it }
    commentPath.find(link)?.takeIf { it.groupValues[1] == "17" }
        ?.groupValues?.get(2)?.let { return it }
    val query = link.substringBefore('#').substringAfter('?', "").split('&')
    fun parameter(key: String) = query.firstOrNull { it.substringBefore('=') == key }
        ?.substringAfter('=', "")
    fun numeric(key: String) = parameter(key)?.takeIf { it.toLongOrNull()?.let { id -> id > 0 } == true }
    return numeric("dynamic_id") ?: numeric("oid").takeIf {
        (parameter("type") ?: parameter("comment_type")) == "17"
    }
}
