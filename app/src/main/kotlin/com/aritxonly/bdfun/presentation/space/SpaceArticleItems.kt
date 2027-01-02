package com.aritxonly.bdfun

import com.aritxonly.bdfun.ui.ContentSwitch
import com.aritxonly.bdfun.ui.contentSwitchItem

import com.aritxonly.bdfun.openInAppWebPage

import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.Modifier
import com.aritxonly.bdfun.ui.showToast

internal fun androidx.compose.foundation.lazy.LazyListScope.spaceArticleItems(
    content: SpaceScreenContent, actions: SpaceScreenActions, motion: ContentSwitch<*>,
) {
    val context = actions.context
    val articles = content.snapshot.articles.items
    val articleLoading = content.snapshot.articles.loading
    itemsIndexed(articles, key = { _, article -> "article-${article.id}" }) { index, article ->
        SpaceArticleRow(
            article = article,
            modifier = Modifier.contentSwitchItem(motion, index),
            onClick = {
                runCatching {
                    openInAppWebPage(context, "https://www.bilibili.com/read/cv${article.id}")
                }.onFailure { context.showToast("无法打开图文") }
            },
        )
    }
    if (articleLoading) {
        if (!motion.switching) item(key = "article-loading") { SpaceLoadingRow() }
    }
}
