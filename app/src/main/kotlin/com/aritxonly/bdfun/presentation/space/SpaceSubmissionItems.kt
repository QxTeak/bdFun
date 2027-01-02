package com.aritxonly.bdfun

import androidx.compose.runtime.Composable
import com.aritxonly.bdfun.ui.SwitchedContent
import com.aritxonly.bdfun.ui.rememberContentSwitch

@Composable
internal fun rememberSubmissionSwitch(content: SpaceScreenContent): SwitchedContent<Pair<Int, SpaceScreenContent>> {
    val mode = content.ui.submissionMode
    val selection = mode to content.ui.selectedCollection?.id.takeIf { mode == 2 }
    return rememberContentSwitch(selection, mode to content, submissionReady(content))
}

private fun submissionReady(content: SpaceScreenContent): Boolean =
    when (content.ui.submissionMode) {
        0 -> content.snapshot.videos.run { !loading || items.isNotEmpty() }
        1 -> content.snapshot.articles.run { !loading || items.isNotEmpty() }
        2 -> content.snapshot.collection.run { !loading || items.isNotEmpty() }
        else -> true
    }

internal fun androidx.compose.foundation.lazy.LazyListScope.spaceSubmissionItems(
    content: SpaceScreenContent, actions: SpaceScreenActions,
    displayed: SwitchedContent<Pair<Int, SpaceScreenContent>>,
) {
    spaceSubmissionChips(content, actions)
    if (displayed.switching && !displayed.outgoing && !submissionReady(displayed.value.second)) return
    val (mode, body) = displayed.value
    val motion = displayed.motion
    if (mode == 0 || mode == 2) spacePlaybackControls(body, actions, motion)
    when (mode) {
        1 -> spaceArticleItems(body, actions, motion)
        3 -> spaceCollectionItems(body, actions, motion)
        2 -> spaceCollectionVideoItems(body, actions, motion)
        else -> spaceVideoItems(body, actions, motion)
    }
}
