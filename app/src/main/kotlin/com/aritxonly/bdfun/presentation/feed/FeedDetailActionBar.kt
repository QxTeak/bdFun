package com.aritxonly.bdfun

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.feature.feed.application.FeedDetailUiState
import com.aritxonly.bdfun.ui.ContinuousCornerShape
import com.aritxonly.bdfun.ui.MiuixReactionIcons
import com.aritxonly.bdfun.ui.TeakIcon
import com.aritxonly.bdfun.ui.formatCount
import com.aritxonly.bdfun.ui.rememberTeakHaptics
import com.aritxonly.teak.common.icons.AppGlyph
import com.aritxonly.teak.common.material.*
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Forward
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun FeedDetailActionBar(snapshot: FeedDetailUiState, actions: FeedDetailActions, onComment: () -> Unit) {
    var showRepost by rememberSaveable { mutableStateOf(false) }
    val haptics = rememberTeakHaptics()
    val tint = if (MiuixTheme.colorScheme.onBackground.luminance() > 0.5f) Color.White else Color.Black
    val shape = ContinuousCornerShape(23.dp)
    val recipe = TeakGlassRecipes.floatingNavigation(LocalTeakMaterialSpec.current.fineTuning)
    TeakGlassSurface(
        modifier = Modifier.width(196.dp).height(46.dp).teakGlassControlShadow(shape),
        shape = shape, recipe = recipe, backdrop = LocalTeakBackdrop.current,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            @Composable fun Action(label: String, value: String, enabled: Boolean = true,
                                   icon: @Composable () -> Unit, onClick: () -> Unit) {
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable(
                        interactionSource = null, indication = null,
                        enabled = enabled, onClickLabel = label, role = Role.Button,
                    ) { haptics.tap(); onClick() },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    icon()
                    Text(value, color = tint, fontSize = 10.sp, lineHeight = 11.sp, maxLines = 1)
                }
            }
            Action(if (snapshot.liked) "取消点赞" else "点赞", formatCount(snapshot.likeCount.coerceAtLeast(0).toLong()),
                icon = { AppGlyph(MiuixReactionIcons.commentLike(snapshot.liked), tint, size = 18.dp) }, onClick = actions::like)
            Action("评论", formatCount(snapshot.detail.comment.toLong()), icon = {
                Icon(painterResource(TeakIcon.CommentBubble), contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }, onClick = onComment)
            Action(if (snapshot.favorited) "取消收藏" else "收藏", snapshot.favoriteCount?.let { formatCount(it.toLong()) } ?: if (snapshot.favorited) "已收藏" else "收藏", enabled = !snapshot.favoriteBusy,
                icon = { AppGlyph(if (snapshot.favorited) TeakIcon.Star else TeakIcon.PlayerStar, tint, size = 18.dp) },
                onClick = actions::favorite)
            Action("转发", formatCount(snapshot.repostCount.toLong()), icon = {
                AppGlyph(MiuixIcons.Forward, tint, size = 18.dp)
            }, onClick = { showRepost = true })
        }
    }
    FeedRepostSheet(showRepost, snapshot.repostBusy, onDismiss = { showRepost = false }) { message ->
        actions.repost(message) { showRepost = false }
    }
}

@Composable
private fun FeedRepostSheet(show: Boolean, busy: Boolean, onDismiss: () -> Unit, onSend: (String) -> Unit) {
    var message by rememberSaveable { mutableStateOf("") }
    MiuixBottomSheet(
        show = show,
        title = "转发动态",
        onDismissRequest = onDismiss,
        allowDismiss = !busy,
        maxBodyHeight = 244.dp,
        endAction = {
            TextButton(enabled = !busy, onClick = { onSend(message.trim()) }) {
                Text(if (busy) "转发中" else "转发")
            }
        },
    ) { padding ->
        OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            modifier = Modifier.fillMaxWidth().padding(padding).padding(horizontal = 20.dp),
            minLines = 3,
            placeholder = { Text("说点什么") },
        )
    }
}
