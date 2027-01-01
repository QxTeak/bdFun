package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import com.aritxonly.bdfun.PageBottomShade
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import com.aritxonly.teakui.chrome.TrackTeakPageScroll
import com.aritxonly.teakui.chrome.LocalTeakPageScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.model.video.*
import com.aritxonly.bdfun.feature.settings.presentation.SettingsBindings
import com.aritxonly.bdfun.feature.video.application.VideoMusicStateHolder
import com.aritxonly.bdfun.navigateToSpace
import com.aritxonly.bdfun.navigateToVideo
import com.aritxonly.bdfun.openVideoMusic
import com.aritxonly.teakui.chrome.TeakChromeDefaults
import com.aritxonly.teakui.chrome.TeakLoadingRow
import com.aritxonly.teakui.settings.*
import com.aritxonly.teakui.theme.LocalTeakContentColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.launch

@Composable
internal fun VideoMusicScreen(
    song: VideoMusic, videos: Boolean, holder: VideoMusicStateHolder, settings: SettingsBindings, back: () -> Unit,
    playback: @Composable () -> Unit = {},
) {
    val state by holder.state.collectAsState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(holder) { holder.load(song, videos) }
    val title = if (videos) "使用音乐的视频" else "音乐详情"
    var section by remember(song.id) { mutableIntStateOf(0) }
    val detail = state.detail
    val comments = detail != null && !detail.comments.disabled && detail.comments.oid > 0
    val scroll = com.aritxonly.teakui.chrome.rememberTeakPageScrollState()
    val distance = with(androidx.compose.ui.platform.LocalDensity.current) { AboutFadeDistance.toPx() }
    val fade = remember(scroll, distance) {
        derivedStateOf {
            val list = scroll.scrollableState as? androidx.compose.foundation.lazy.LazyListState
            when {
                list == null -> 0f
                list.firstVisibleItemIndex > 0 -> 1f
                else -> (list.firstVisibleItemScrollOffset / distance).coerceIn(0f, 1f)
            }
        }
    }
    val darkHeader by remember(videos, fade) { derivedStateOf { !videos && fade.value < .52f } }
    TeakActivityScaffold(
        settings, back, ActivityPageOptions(title = title, customMorphMenuHost = comments,
            titleAlwaysVisible = !videos, backRevealed = if (videos) null else true,
            topBarGlyphColor = if (darkHeader) Color.White else null,
            topBarMaterialProgress = if (!videos) 1f else null),
        pageState = scroll,
        disc = ActivityDiscOptions(discLift = if (videos) 0.dp else BackgroundDiscDockLift),
        slots = ActivityPageSlots(topOverlay = {
            if (!videos) MusicActions(song, comments, settings, holder) { section++ }
        }),
    ) {
        val context = LocalContext.current
        val dark = darkHeader || LocalTeakContentColors.current.background.luminance() < .5f
        LaunchedEffect(context, dark) { context.findHostActivity()?.syncSystemBarIcons(dark) }
        if (!videos) {
            Box(Modifier.fillMaxSize().background(LocalTeakContentColors.current.background)) {
                if (comments && detail != null) {
                    CommentScreen(
                        request = CommentScreenRequest(detail.comments.oid, 0, detail.title.ifBlank { song.title },
                            commentType = detail.comments.pageType.takeIf { it > 0 } ?: 47),
                        onBack = back, commentSectionIndex = 1, scrollToSectionRequest = section,
                        layout = CommentScreenLayout(bare = true, trackBackProgress = true, flatList = true, scrollTop = true,
                            immersiveStatusBar = true, insets = CommentScreenInsets(
                                top = 0.dp,
                                refreshIndicatorTop = rememberStatusBarTop() + TeakChromeDefaults.TopBarHeight,
                            )),
                        header = {
                            item("song") { MusicInfo(song, detail, playback) }
                        },
                    )
                } else {
                    val list = rememberLazyListState()
                    TrackTeakPageScroll(list, LocalTeakPageScrollState.current)
                    com.aritxonly.bdfun.feature.home.presentation.AppPullToRefresh(
                        isRefreshing = state.loading, onRefresh = { scope.launch { holder.load(song, false) } },
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = rememberStatusBarTop() + TeakChromeDefaults.TopBarHeight),
                    ) {
                        LazyColumn(state = list, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 96.dp)) {
                            item("song") { MusicInfo(song, detail, playback) }
                            when {
                                state.loading -> item { TeakLoadingRow() }
                                state.error != null -> item { TeakSettingsCard {
                                    TeakSettingsActionRow(state.error.orEmpty(), "重试") { scope.launch { holder.load(song, videos) } }
                                } }
                                else -> item {
                                    Text(if (detail == null) "暂无更多音乐信息" else "这首音乐暂未开放评论",
                                        Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                                        color = MiuixTheme.colorScheme.onBackgroundVariant)
                                }
                            }
                        }
                    }
                }
            }
        } else MusicVideoList(title, state) { scope.launch { holder.load(song, true) } }
    }
}

@Composable
private fun BoxScope.MusicActions(
    song: VideoMusic, comments: Boolean, settings: SettingsBindings, holder: VideoMusicStateHolder, onComment: () -> Unit,
) {
    val page = LocalVideoPageState.current
    if (!comments && song.id.isBlank()) return
    CommentThreadBackdropLayers(page.commentThreadVisible, thread = { CommentThreadOverlaySlot() }) {
        PageBottomShade(settings, background = LocalTeakContentColors.current.background)
        if (comments) {
            CommentEditorScrim(page.replyEditing, page.replyAuxiliary, page.replyBackProgress) { page.dismissReply++ }
            CommentReplyBar(
                Modifier.align(Alignment.BottomCenter), expandedVideoStyle = true, showSyncToDynamic = false,
                collapsedAction = { MusicBottomBar(song, holder, true, onComment = onComment) },
            )
            com.aritxonly.teakui.navigation.LocalTeakMorphMenu.current?.let {
                com.aritxonly.teakui.navigation.TeakMorphMenuOverlay(it)
            }
        } else MusicBottomBar(song, holder, false, Modifier.align(Alignment.BottomCenter)
            .navigationBarsPadding().padding(bottom = 12.dp), onComment)
    }
}

@Composable
private fun MusicInfo(
    song: VideoMusic, detail: VideoMusicDetail?,
    playback: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val title = detail?.title.orEmpty().ifBlank { song.title }
    val artist = detail?.originArtistList.orEmpty().ifBlank { detail?.originArtist.orEmpty() }.ifBlank { song.actor }
    val cover = detail?.mv?.cover.orEmpty().ifBlank { song.cover }
    val seed = rememberRoomSeed(cover)
    val dark = LocalTeakContentColors.current.background.luminance() < .5f
    Column {
        MusicHero(detail, title, artist, cover, seed,
            if (song.id.isBlank()) null else ({ openVideoMusic(context, song, true) }))
        if (detail != null && detail.heatTrend.isNotEmpty()) {
            val accent = androidx.compose.ui.graphics.lerp(seed, if (dark) Color.White else Color.Black,
                if (dark) .22f else .29f)
            Box(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) { MusicTrend(detail, accent) }
        }
        Box(Modifier.padding(horizontal = 20.dp)) { playback() }
        if (detail != null && detail.mv.cid > 0 && (detail.mv.bvid.isNotBlank() || detail.mv.aid > 0)) {
            TeakSettingsActionRow("看 MV") {
                navigateToVideo(context, VideoItem(detail.mv.bvid, detail.mv.aid, title, cover, artist, "", 0,
                    0, 0, 0, 0, VideoItemExtras(cid = detail.mv.cid)))
            }
        }
        if (detail != null) MusicCredits(detail, artist)
    }
}

@Composable
private fun MusicCredits(detail: VideoMusicDetail, displayedArtist: String) {
    val context = LocalContext.current
    val stats = buildList {
        if (detail.stats.achievements.isNotEmpty()) add("成就" to detail.stats.achievements.joinToString(" · "))
        if (detail.stats.rank.isNotBlank()) add("热歌榜排名" to detail.stats.rank)
    }
    val artists = detail.artists.filter { it.name.isNotBlank() && it.name !in displayedArtist && it.identity !in setOf("演唱", "演唱者", "歌手") }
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
private fun MusicVideoList(
    title: String, state: com.aritxonly.bdfun.feature.video.application.VideoMusicState, retry: () -> Unit,
) {
    val context = LocalContext.current
    TeakSettingsPage(title) {
        when {
            state.loading -> item { TeakLoadingRow() }
            state.error != null -> item { TeakSettingsCard {
                TeakSettingsActionRow(state.error.orEmpty(), "重试") { retry() }
            } }
            state.videos.isNotEmpty() -> items(state.videos, key = { "${it.bvid}:${it.cid}" }) { video ->
                RelatedRow(video, { navigateToVideo(context, video) }, horizontalPadding = 0.dp)
            }
            else -> item {
                Text("暂无使用这首音乐的视频", Modifier.padding(vertical = 24.dp), color = MiuixTheme.colorScheme.onBackgroundVariant)
            }
        }
    }
}
