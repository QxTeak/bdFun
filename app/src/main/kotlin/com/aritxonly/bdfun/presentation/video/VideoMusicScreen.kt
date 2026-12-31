package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.model.video.*
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.feature.video.application.VideoMusicStateHolder
import com.aritxonly.bdfun.navigateToSpace
import com.aritxonly.bdfun.navigateToVideo
import com.aritxonly.bdfun.openVideoMusic
import com.aritxonly.teakui.icons.AppGlyph
import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import com.aritxonly.teakui.chrome.TeakLargeTitle
import com.aritxonly.teakui.chrome.TeakLoadingRow
import com.aritxonly.teakui.settings.*
import com.aritxonly.teakui.theme.LocalTeakContentColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch

@Composable
internal fun VideoMusicScreen(
    song: VideoMusic, videos: Boolean, holder: VideoMusicStateHolder, settings: SettingsBindings, back: () -> Unit,
) {
    val state by holder.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(holder) { holder.load(song, videos) }
    val title = if (videos) "使用音乐的视频" else "音乐详情"
    val page = LocalVideoPageState.current
    val detail = state.detail
    val comments = detail != null && !detail.comments.disabled && detail.comments.oid > 0
    TeakActivityScaffold(
        settings, back, ActivityPageOptions(title = title, customMorphMenuHost = comments),
        slots = ActivityPageSlots(topOverlay = {
            if (comments) CommentThreadBackdropLayers(page.commentThreadVisible, thread = { CommentThreadOverlaySlot() }) {
                CommentEditorScrim(page.replyEditing, page.replyAuxiliary, page.replyBackProgress) { page.dismissReply++ }
                CommentReplyBar(Modifier.align(Alignment.BottomCenter), expandedVideoStyle = true, showSyncToDynamic = false)
                com.aritxonly.teakui.navigation.LocalTeakMorphMenu.current?.let {
                    com.aritxonly.teakui.navigation.TeakMorphMenuOverlay(it)
                }
            }
        }),
    ) {
        val context = LocalContext.current
        if (comments && detail != null) {
            Box(Modifier.fillMaxSize().background(LocalTeakContentColors.current.background)) {
                CommentScreen(
                    request = CommentScreenRequest(detail.comments.oid, 0, detail.title.ifBlank { song.title },
                        commentType = detail.comments.pageType.takeIf { it > 0 } ?: 47),
                    onBack = back, commentSectionIndex = 2,
                    layout = CommentScreenLayout(bare = true, trackBackProgress = true, flatList = true, scrollTop = true,
                        immersiveStatusBar = true, insets = CommentScreenInsets(
                            top = TeakChromeDefaults.ContentTopPadding,
                            refreshIndicatorTop = rememberStatusBarTop() + TeakChromeDefaults.TopBarHeight,
                        )),
                    header = {
                        item("title") { TeakLargeTitle(title = title, modifier = Modifier.padding(start = 12.dp)) }
                        item("song") { MusicInfo(song, detail, Modifier.padding(horizontal = 12.dp)) }
                    },
                )
            }
        } else TeakSettingsPage(title) {
            if (!videos) item("song") { MusicInfo(song, detail) }
            when {
                state.loading -> item { TeakLoadingRow() }
                state.error != null -> item { TeakSettingsCard {
                    TeakSettingsActionRow(state.error.orEmpty(), "重试") { scope.launch { holder.load(song, videos) } }
                } }
                videos && state.videos.isNotEmpty() -> items(state.videos, key = { "${it.bvid}:${it.cid}" }) { video ->
                    RelatedRow(video, { navigateToVideo(context, video) }, horizontalPadding = 0.dp)
                }
                else -> item {
                    val text = when {
                        videos -> "暂无使用这首音乐的视频"
                        detail == null -> "暂无更多音乐信息"
                        else -> "这首音乐暂未开放评论"
                    }
                    Text(text, Modifier.padding(vertical = 24.dp), color = MiuixTheme.colorScheme.onBackgroundVariant)
                }
            }
        }
    }
}

@Composable
private fun MusicInfo(song: VideoMusic, detail: VideoMusicDetail?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val title = detail?.title.orEmpty().ifBlank { song.title }
    val artist = detail?.originArtistList.orEmpty().ifBlank { detail?.originArtist.orEmpty() }.ifBlank { song.actor }
    val cover = detail?.mv?.cover.orEmpty().ifBlank { song.cover }
    val colors = MiuixTheme.colorScheme
    Column(modifier) {
        TeakSettingsCard {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (cover.isNotBlank()) {
                    AsyncImage(rememberImageRequest(cover, size = 320), null,
                        Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                } else rememberVideoDetailTailSlots().musicDisc(song, Modifier.size(48.dp))
                Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, color = colors.onBackground, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (artist.isNotBlank()) Text(artist, color = colors.onBackgroundVariant, fontSize = 15.sp)
                    detail?.album?.takeIf { it.isNotBlank() }?.let { Text(it, color = colors.onBackgroundVariant, fontSize = 13.sp) }
                }
            }
            if (detail != null) MusicMetrics(detail.stats)
            TeakSettingsActionRow("复制歌名") { context.copyToClipboard("音乐", title) }
            if (detail != null && detail.mv.cid > 0 && (detail.mv.bvid.isNotBlank() || detail.mv.aid > 0)) {
                TeakSettingsActionRow("看 MV") {
                    navigateToVideo(context, VideoItem(detail.mv.bvid, detail.mv.aid, title, cover, artist, "", 0,
                        0, 0, 0, 0, VideoItemExtras(cid = detail.mv.cid)))
                }
            }
            if (song.id.isNotBlank()) TeakSettingsActionRow("使用音乐的视频") { openVideoMusic(context, song, true) }
        }
        if (detail != null) MusicCredits(detail)
    }
}

@Composable
private fun MusicCredits(detail: VideoMusicDetail) {
    val context = LocalContext.current
    val stats = buildList {
        if (detail.musicPublish.isNotBlank()) add("发行日期" to detail.musicPublish)
        if (detail.musicSource.isNotBlank()) add("音乐来源" to detail.musicSource)
        if (detail.stats.achievements.isNotEmpty()) add("成就" to detail.stats.achievements.joinToString(" · "))
        if (detail.stats.rank.isNotBlank()) add("热歌榜排名" to detail.stats.rank)
    }
    val artists = detail.artists.filter { it.name.isNotBlank() }
    if (stats.isEmpty() && artists.isEmpty()) return
    TeakSettingsCard {
        artists.forEach { artist ->
            val label = artist.identity.ifBlank { "音乐人" }
            if (artist.mid > 0) TeakSettingsActionRow(label, artist.name) { navigateToSpace(context, artist.mid) }
            else TeakSettingsValueRow(label, artist.name)
        }
        stats.forEach { (name, value) -> TeakSettingsValueRow(name, value) }
    }
}

@Composable
private fun MusicMetrics(stats: VideoMusicStats) {
    if (stats.heat <= 0 && stats.listenPv <= 0 && stats.wishCount <= 0) return
    val color = MiuixTheme.colorScheme.onBackgroundVariant
    Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (stats.listenPv > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MetricGlyph(true, color = color, size = 12.dp)
                Text(formatCount(stats.listenPv), Modifier.padding(start = 3.dp), color = color, fontSize = 10.sp)
            }
        }
        if (stats.heat > 0) MusicMetric(teakIcons.drawables.Gauge, stats.heat, "热度")
        if (stats.wishCount > 0) MusicMetric(teakIcons.drawables.Headphones, stats.wishCount.toLong(), "想听")
    }
}

@Composable
private fun MusicMetric(icon: Int, value: Long, label: String) {
    val color = MiuixTheme.colorScheme.onBackgroundVariant
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics { contentDescription = "$label ${formatCount(value)}" }) {
        AppGlyph(icon, color, size = 12.dp)
        Text(formatCount(value), Modifier.padding(start = 3.dp), color = color, fontSize = 10.sp)
    }
}
