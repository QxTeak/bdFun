package com.aritxonly.bdfun.core.domain

/** 一个视频播完之后往哪走。 */
enum class PlaybackContinuation {
    /** 单集循环：重播当前这一集。 */
    RepeatSingle,

    /** 切到同一播放列表里的下一项（分 P 或合集里的下一个稿件）。 */
    NextPage,

    /** 切到来源列表（稍后再看 / 历史 / 收藏夹…）里的下一个视频。 */
    NextInQueue,

    /** 来源列表正在加载，等待结果后再决定是否回退。 */
    WaitForQueue,

    /** 合集已经放到最后一集，回到合集的第一集重新循环。 */
    RestartCollection,

    /** 什么都不做，停在播完的状态。 */
    Stop,
}

/**
 * 单集循环独立于自动连播。其他模式开启自动连播时，来源列表优先，
 * 没有下一项时回退到视频原有的分 P 或合集；列表循环在合集末尾回到开头。
 *
 * @param hasNextPage 分 P 或合集里还有下一项
 * @param hasNextPart 下一项仍是同一稿件的分 P（合集条目不算）
 * @param hasNextInQueue 来源列表里还有下一个视频
 * @param hasCollection 当前视频带合集，且 [hasNextPage] 为 false 时说明合集已经放到末尾
 */
fun playbackContinuation(
    loopMode: Int,
    autoPlayNext: Boolean,
    hasNextPage: Boolean,
    hasNextPart: Boolean,
    hasNextInQueue: Boolean,
    hasCollection: Boolean,
    queueLoading: Boolean = false,
): PlaybackContinuation = when (loopMode) {
    1 -> PlaybackContinuation.RepeatSingle
    2 -> when {
        !autoPlayNext -> PlaybackContinuation.Stop
        hasNextInQueue -> PlaybackContinuation.NextInQueue
        queueLoading -> PlaybackContinuation.WaitForQueue
        hasNextPage -> PlaybackContinuation.NextPage
        hasCollection -> PlaybackContinuation.RestartCollection
        else -> PlaybackContinuation.Stop
    }
    else -> when {
        autoPlayNext && hasNextInQueue -> PlaybackContinuation.NextInQueue
        autoPlayNext && queueLoading -> PlaybackContinuation.WaitForQueue
        autoPlayNext && hasNextPage -> PlaybackContinuation.NextPage
        else -> PlaybackContinuation.Stop
    }
}
