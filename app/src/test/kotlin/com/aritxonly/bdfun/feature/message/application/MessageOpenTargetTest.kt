package com.aritxonly.bdfun.feature.message.application

import com.aritxonly.bdfun.core.model.message.MessageNavigation

import com.aritxonly.bdfun.core.model.message.MessageItem
import org.junit.Assert.*
import org.junit.Test

class MessageOpenTargetTest {
    private val item = MessageItem(
        id = "one",
        title = "标题",
        content = "正文",
        time = 1,
        name = "姓名",
        avatar = "",
        navigation = MessageNavigation(
            aid = 1,
        ),
    )

    @Test fun videoIdentifierCanComeFromNativeLink() {
        val base = item.copy(navigation = MessageNavigation(nativeUri = "https://www.bilibili.com/video/BV1bY4y1v7Mb?x=1"))
        val resolved = normalizeMessageLink(base)
        assertEquals("BV1bY4y1v7Mb", resolved.bvid)
        assertEquals(MessageOpenTarget.Video(0, 0), messageOpenTarget(resolved, MessageFeedKind.Reply))
        assertEquals(123L, normalizeMessageLink(base.copy(navigation = MessageNavigation(nativeUri = "bilibili://video/av123"))).aid)
        assertEquals("", normalizeMessageLink(base.copy(navigation = MessageNavigation(nativeUri = "https://evil.example/video/BV1bY4y1v7Mb"))).bvid)
    }

    @Test fun foldedVideoCommentLinkProvidesAidAndReplyAnchors() {
        val link = "bilibili://comment/msg_fold/1/22222/33333/11111/?anchor=44444&enterUri=bilibili://video/22222"
        val resolved = normalizeMessageLink(item.copy(navigation = MessageNavigation(nativeUri = link)))
        assertEquals(22222L, resolved.aid)
        assertEquals(MessageOpenTarget.Video(33333, 44444), messageOpenTarget(resolved, MessageFeedKind.Reply))
    }

    @Test fun nativeDynamicRoutesUseTheDynamicAndCommentIds() {
        for (link in listOf(
            "bilibili://following/detail/832703053858603029?comment_root_id=123&comment_secondary_id=456",
            "bilibili://comment/detail/17/832703053858603029/123/?anchor=456",
        )) {
            val resolved = normalizeMessageLink(item.copy(navigation = MessageNavigation(nativeUri = link)))
            assertEquals(MessageOpenTarget.Feed("832703053858603029", 123, 456),
                messageOpenTarget(resolved, MessageFeedKind.Reply))
        }
    }

    @Test fun ordinaryVideoAidOverridesBusinessIdIncludingUpperBoundary() {
        for (aid in listOf(1L, 9_999_999_999L)) {
            assertEquals(MessageOpenTarget.Video(0, 0), messageOpenTarget(item.copy(
                navigation = item.navigation.copy(
                    aid = aid,
                    businessId = 17,
                ),
            ), MessageFeedKind.Reply))
        }
        assertEquals(MessageOpenTarget.Feed("10000000000", 0, 0), messageOpenTarget(item.copy(
            navigation = item.navigation.copy(
                aid = 10_000_000_000,
                businessId = 17,
            ),
        ), MessageFeedKind.Reply))
    }

    @Test fun nonVideoBusinessUsesFeedEvenWithBvid() {
        assertEquals(MessageOpenTarget.Feed(null, 0, 0), messageOpenTarget(item.copy(
            navigation = item.navigation.copy(
                aid = 0,
                bvid = "BV1",
                businessId = 2,
            ),
        ), MessageFeedKind.Like))
    }

    @Test fun opusDetailDeepLinkTakesPriorityForLikesAndReplies() {
        val dynamic = item.copy(navigation = item.navigation.copy(
            nativeUri = "bilibili://opus/detail/1073543151725051921?comment_root_id=11&comment_secondary_id=22",
            rootRpid = 11,
            targetRpid = 22,
        ))
        for (kind in listOf(MessageFeedKind.Like, MessageFeedKind.Reply)) {
            assertEquals(MessageOpenTarget.Feed("1073543151725051921", 11, 22), messageOpenTarget(dynamic, kind))
        }
    }

    @Test fun dynamicWebAndCommentLinksOpenWithoutVideoIdentifiers() {
        for (link in listOf(
            "https://www.bilibili.com/opus/321#reply11",
            "https://t.bilibili.com/321",
            "bilibili://comment?oid=321&comment_type=17",
        )) {
            val dynamic = item.copy(navigation = item.navigation.copy(aid = 0, nativeUri = link, rootRpid = 11))
            assertEquals(MessageOpenTarget.Feed("321", 11, 11), messageOpenTarget(dynamic, MessageFeedKind.Reply))
        }
    }

    @Test fun videoBusinessAcceptsBvidAndRejectsMissingBothIdentifiers() {
        for (business in listOf(0, 1)) {
            assertEquals(MessageOpenTarget.MissingVideo, messageOpenTarget(item.copy(
                navigation = item.navigation.copy(
                    aid = 0,
                    businessId = business,
                ),
            ), MessageFeedKind.Reply))
            assertEquals(MessageOpenTarget.Video(0, 0), messageOpenTarget(item.copy(
                navigation = item.navigation.copy(
                    aid = 0,
                    bvid = "BV1",
                    businessId = business,
                ),
            ), MessageFeedKind.Reply))
        }
    }

    @Test fun replyFocusPrefersTargetThenSourceThenRoot() {
        val reply = item.copy(
            navigation = item.navigation.copy(
                rootRpid = 11,
                targetRpid = 22,
                sourceRpid = 33,
            ),
        )
        assertEquals(MessageOpenTarget.Video(11, 22), messageOpenTarget(reply, MessageFeedKind.Reply))
        assertEquals(MessageOpenTarget.Video(11, 33), messageOpenTarget(reply.copy(navigation = reply.navigation.copy(targetRpid = 0)), MessageFeedKind.Reply))
        assertEquals(MessageOpenTarget.Video(11, 11), messageOpenTarget(reply.copy(navigation = reply.navigation.copy(targetRpid = 0, sourceRpid = 0)), MessageFeedKind.Reply))
    }

    @Test fun likeFocusKeepsOriginalSourceFallbackWithoutRootFallback() {
        assertEquals(MessageOpenTarget.Video(11, 0), messageOpenTarget(item.copy(
            navigation = item.navigation.copy(
                rootRpid = 11,
            ),
        ), MessageFeedKind.Like))
        assertEquals(MessageOpenTarget.Video(22, 22), messageOpenTarget(item.copy(
            navigation = item.navigation.copy(
                targetRpid = 22,
                sourceRpid = 33,
            ),
        ), MessageFeedKind.Like))
        assertEquals(MessageOpenTarget.Video(33, 33), messageOpenTarget(item.copy(
            navigation = item.navigation.copy(
                sourceRpid = 33,
            ),
        ), MessageFeedKind.Like))
    }
}
