package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.model.video.VideoMusicDetail
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import com.aritxonly.teakui.theme.LocalTeakContentColors

@Composable
internal fun MusicHero(
    detail: VideoMusicDetail?, title: String, artist: String, cover: String, seed: Color,
    onVideos: (() -> Unit)?,
) {
    val context = LocalContext.current
    val top = rememberStatusBarTop() + TeakChromeDefaults.TopBarHeight
    val paper = LocalTeakContentColors.current.background
    Column(Modifier.fillMaxWidth().musicGlow(seed, paper)
        .padding(start = 20.dp, end = 20.dp, top = top + 14.dp, bottom = 94.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.widthIn(max = 520.dp).fillMaxWidth(.60f).aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = .15f))) {
                if (cover.isNotBlank()) {
                    AsyncImage(rememberImageRequest(cover, size = 720), null,
                        Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    DiscFace(Modifier.fillMaxSize(), showEmptyMarker = true) {}
                    DiscCenterHole()
                }
            }
            Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                detail?.stats?.let { stats ->
                    if (stats.heat > 0) MusicHeroStat(formatCount(stats.heat), "热度")
                    if (stats.listenPv > 0) MusicHeroStat(formatCount(stats.listenPv), "总播放量")
                }
                if (onVideos != null) {
                    Column(Modifier.clickable(onClick = onVideos)) {
                        val count = detail?.stats?.usedVideoCount
                        if (count != null) {
                            MusicHeroStat(formatCount(count), "使用稿件量 ›")
                        } else {
                            Text("使用稿件 ›", Modifier.padding(vertical = 8.dp),
                                color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
        Text(title, Modifier.padding(top = 16.dp).combinedClickable(onClick = {}, onLongClick = {
            context.copyToClipboard("音乐", title)
        }), color = Color.White, fontSize = 24.sp, lineHeight = 28.sp,
            fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
        val byline = listOf(artist, detail?.musicPublish.orEmpty()).filter(String::isNotBlank).joinToString(" · ")
        if (byline.isNotEmpty()) Text(byline, Modifier.padding(top = 5.dp), color = Color.White, fontSize = 16.sp)
        Spacer(Modifier.height(14.dp))
        MusicCredit("原唱", detail?.originArtist.orEmpty().ifBlank { artist })
        MusicCredit("专辑", detail?.album.orEmpty())
    }
}

@Composable
private fun MusicCredit(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(label, Modifier.width(52.dp), color = Color.White.copy(alpha = .78f), fontSize = 14.sp)
        Text(value, color = Color.White, fontSize = 15.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun MusicHeroStat(value: String, label: String) {
    Column {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 25.sp)
        Text(label, color = Color.White.copy(alpha = .76f), fontSize = 13.sp, lineHeight = 17.sp)
    }
}
