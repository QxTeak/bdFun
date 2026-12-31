package com.aritxonly.bdfun.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.model.video.VideoMusicDetail

/** 只负责首屏信息排版，弥散背景与列表同级。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MusicHero(
    detail: VideoMusicDetail?, title: String, artist: String, cover: String,
    playback: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val topInset = rememberStatusBarTop() + com.aritxonly.teakui.chrome.TeakChromeDefaults.TopBarHeight
    val ink = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onBackground
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = topInset + 12.dp, bottom = 16.dp)) {
        Text("音乐详情", color = ink, fontSize = 23.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 20.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (cover.isNotBlank()) {
                    AsyncImage(rememberImageRequest(cover, size = 320), null,
                        Modifier.size(112.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                } else Box(Modifier.size(112.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(ink.copy(alpha = .08f))) {
                    DiscFace(Modifier.fillMaxSize(), showEmptyMarker = true) {}
                    DiscCenterHole()
                }
                Spacer(Modifier.height(12.dp))
                Text(title, Modifier.combinedClickable(onClick = {}, onLongClick = {
                    context.copyToClipboard("音乐", title)
                }), color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (artist.isNotBlank()) Text(artist, Modifier.padding(top = 4.dp),
                    color = ink.copy(alpha = .72f), fontSize = 13.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            detail?.stats?.let { stats ->
                Column(Modifier.padding(start = 16.dp), horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (stats.heat > 0) MusicHeroStat(formatCount(stats.heat), "热度")
                    if (stats.listenPv > 0) MusicHeroStat(formatCount(stats.listenPv), "播放量")
                    if (stats.wishCount > 0) MusicHeroStat(formatCount(stats.wishCount.toLong()), "想听")
                }
            }
        }
        playback()
    }
}

@Composable
private fun MusicHeroStat(value: String, label: String) {
    val ink = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onBackground
    Column(horizontalAlignment = Alignment.End) {
        Text(value, color = ink, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 23.sp)
        Text(label, color = ink.copy(alpha = .65f), fontSize = 11.sp, lineHeight = 14.sp)
    }
}
