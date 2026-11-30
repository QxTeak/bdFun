package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.navigateToVideoAtComment
import com.aritxonly.bdfun.navigateToFeed
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.bdfun.core.model.message.MessageItem
import kotlinx.coroutines.launch
import com.aritxonly.bdfun.feature.message.application.MessageOpenTarget
import com.aritxonly.bdfun.feature.message.application.messageOpenTarget

private val messageDynamicIdPattern = Regex("(?:dynamic|opus)/([0-9]+)")

internal fun openMessageItem(
    item: MessageItem, kind: MessageFeedKind,
    controller: com.aritxonly.bdfun.feature.message.application.MessageFeedStateHolder,
    scope: kotlinx.coroutines.CoroutineScope, context: android.content.Context,
) {
    com.aritxonly.bdfun.data.LogCollector.record(
        "MSGOPEN",
        "id=${item.id} business=${item.businessId} aid=${item.aid} bvid=${item.bvid} " +
            "root=${item.rootRpid} target=${item.targetRpid} source=${item.sourceRpid} " +
            "kind=$kind",
    )
    val target = messageOpenTarget(item, kind)
    if (target == MessageOpenTarget.Feed) {
        val id = messageDynamicIdPattern.find(item.nativeUri)?.groupValues?.get(1)
            ?: android.net.Uri.parse(item.nativeUri).getQueryParameter("dynamic_id")
            // 有的动态消息只把动态 id 放在 navigation.aid 里（新动态 id 是 64 位，不会和 av 号混淆）。
            ?: item.aid.takeIf { it > Int.MAX_VALUE.toLong() }?.toString()
        if (!id.isNullOrBlank()) scope.launch {
            try {
                val dynamic = when (val result = controller.dynamic(id)) {
                    is Outcome.Success -> result.value ?: error("动态已删除或暂不可用")
                    is Outcome.Failure -> error(result.error.messageOr("动态加载失败"))
                }
                // 动态评论的点赞/回复也要定位到具体楼层，而不是只打开动态详情。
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
                navigateToFeed(context, dynamic, commentRoot = root, commentTarget = focus)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { context.showToast(e.message ?: "动态加载失败") }
        } else context.showToast("这条消息未提供可打开的动态链接")
        return
    }
    if (target == MessageOpenTarget.MissingVideo) {
        context.showToast("这条消息没有可打开的视频")
        return
    }
    target as MessageOpenTarget.Video
    navigateToVideoAtComment(
        context = context,
        aid = item.aid,
        bvid = item.bvid,
        title = item.title,
        rootRpid = target.rootRpid,
        targetRpid = target.targetRpid,
        seekMs = item.seekMs,
    )
}
