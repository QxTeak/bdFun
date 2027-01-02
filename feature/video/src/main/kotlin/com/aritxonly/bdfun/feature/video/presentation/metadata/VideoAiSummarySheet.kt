package com.aritxonly.bdfun.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.aritxonly.bdfun.feature.video.application.VideoAiTarget
import com.aritxonly.bdfun.feature.video.application.VideoAiSummaryLoader
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.feature.video.application.VideoAiSummaryState
import com.aritxonly.teakui.chrome.TeakLoadingRow
import com.aritxonly.teakui.material.TeakTextAction
import com.aritxonly.teakui.modal.MiuixBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun rememberAiSummaryAction(
    target: VideoAiTarget, loader: VideoAiSummaryLoader, maxHeight: Dp, loginRequired: Boolean, onSeek: (Long) -> Unit,
): () -> Unit = key(target, loginRequired) {
    var opened by remember { mutableStateOf(false) }
    var state by remember {
        mutableStateOf<VideoAiSummaryState>(
            if (loginRequired) VideoAiSummaryState.LoginRequired else VideoAiSummaryState.Loading,
        )
    }
    if (opened && !loginRequired && state == VideoAiSummaryState.Loading) {
        LaunchedEffect(loader) { state = loader.load(target) }
    }
    VideoAiSummarySheet(opened, state, maxHeight, onRetry = { state = VideoAiSummaryState.Loading },
        onSeek = { opened = false; onSeek(it) }, onDismiss = { opened = false })
    val open: () -> Unit = { opened = true }
    open
}

@Composable
private fun VideoAiSummarySheet(
    opened: Boolean,
    state: VideoAiSummaryState,
    maxHeight: Dp,
    onRetry: () -> Unit,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    MiuixBottomSheet(show = opened, title = "AI 视频总结", maxBodyHeight = maxHeight,
        onDismissRequest = onDismiss) { padding ->
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = padding) {
            item {
                Text("内容由 AI 生成，仅供参考", Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    color = colors.onBackgroundVariant, fontSize = 12.sp)
            }
            when (state) {
                VideoAiSummaryState.Loading -> item {
                    TeakLoadingRow()
                }
                VideoAiSummaryState.Empty -> item {
                    Text("暂无 AI 总结", Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                        color = colors.onBackgroundVariant)
                }
                VideoAiSummaryState.LoginRequired -> item {
                    Text("登录后可查看", Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                        color = colors.onBackgroundVariant)
                }
                VideoAiSummaryState.Processing -> item {
                    SummaryRetry("AI 正在生成总结，请稍后再试", onRetry)
                }
                VideoAiSummaryState.Failed -> item {
                    SummaryRetry("加载失败，请重试", onRetry)
                }
                is VideoAiSummaryState.Ready -> {
                    if (state.value.summary.isNotBlank()) item {
                        Text(state.value.summary, Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            color = colors.onBackground, fontSize = 14.sp, lineHeight = 22.sp)
                    }
                    items(state.value.outline) { section ->
                        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                            if (section.title.isNotBlank()) {
                                Text(section.title, color = colors.onBackground, fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium)
                            }
                            section.points.forEach { point ->
                                val seconds = point.timestamp
                                val seek = if (seconds == null) Modifier else Modifier.clickable {
                                    onSeek(seconds.coerceIn(0, Long.MAX_VALUE / 1000) * 1000)
                                }
                                Row(Modifier.fillMaxWidth().then(seek).padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.Top) {
                                    if (seconds != null) {
                                        Text(aiSummaryTime(seconds), color = colors.primary, fontSize = 12.sp)
                                        Spacer(Modifier.width(10.dp))
                                    }
                                    Text(if (seconds == null) "• ${point.content}" else point.content,
                                        Modifier.weight(1f), color = colors.onBackgroundVariant,
                                        fontSize = 13.sp, lineHeight = 20.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRetry(message: String, onRetry: () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(message, color = MiuixTheme.colorScheme.onBackgroundVariant, fontSize = 14.sp)
        TeakTextAction(text = "重试", onClick = onRetry)
    }
}

private fun aiSummaryTime(seconds: Long): String {
    val value = seconds.coerceAtLeast(0)
    val hours = value / 3600
    val minutes = value % 3600 / 60
    val remainder = value % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainder)
    else "%02d:%02d".format(minutes, remainder)
}
