package com.aritxonly.bdfun.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.bdfun.core.model.video.VideoMusicDetail
import com.aritxonly.teakui.theme.LocalTeakContentColors
import com.aritxonly.teakui.chrome.TeakMotion
import com.aritxonly.bdfun.feature.settings.presentation.LocalSettingsBindings
import kotlin.math.sin
import kotlin.math.cos

/** 深色封面区沿用直播间的小图取色与缓存渐变，底部过渡到当前主题正文。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MusicHero(
    detail: VideoMusicDetail?, title: String, artist: String, cover: String,
    headerChanged: (Boolean) -> Unit, playback: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val seed = rememberRoomSeed(cover)
    val background = LocalTeakContentColors.current.background
    val topInset = rememberStatusBarTop() + com.aritxonly.teakui.chrome.TeakChromeDefaults.TopBarHeight
    val headerEdge = with(androidx.compose.ui.platform.LocalDensity.current) { (topInset + 24.dp).toPx() }
    DisposableEffect(headerChanged) { onDispose { headerChanged(false) } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var active by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ -> active = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val view = LocalView.current
    var visible by remember { mutableStateOf(false) }
    val time = rememberAboutAnimationTime(active && visible && LocalSettingsBindings.current.animationsEnabled && TeakMotion.enabled)
    Box(Modifier.fillMaxWidth().onGloballyPositioned {
        val bounds = it.boundsInWindow()
        headerChanged(bounds.bottom > headerEdge && bounds.top < headerEdge)
        visible = bounds.bottom > 0f && bounds.top < view.height && bounds.right > 0f && bounds.left < view.width
    }.clip(androidx.compose.ui.graphics.RectangleShape).drawWithCache {
        val radius = size.maxDimension.coerceAtLeast(1f) * .72f
        val primary = Brush.radialGradient(listOf(seed.copy(alpha = .28f), Color.Transparent), Offset.Zero, radius)
        val secondaryColor = androidx.compose.ui.graphics.lerp(seed, Color(0xFF7771A5), .38f)
        val secondary = Brush.radialGradient(listOf(secondaryColor.copy(alpha = .28f), Color.Transparent), Offset.Zero, radius)
        val fade = Brush.verticalGradient(0f to Color.Transparent, 1f to background,
            startY = (size.height - 32.dp.toPx()).coerceAtLeast(0f), endY = size.height.coerceAtLeast(1f))
        onDrawBehind {
            drawRect(Color(0xFF101116))
            val motion = time.floatValue * .12f
            translate(size.width * (.18f + .10f * sin(motion)), size.height * (.25f + .08f * cos(motion * .8f))) {
                drawCircle(primary, radius, center = Offset.Zero)
            }
            translate(size.width * (.82f + .10f * cos(motion * .9f)), size.height * (.55f + .10f * sin(motion * .7f))) {
                drawCircle(secondary, radius, center = Offset.Zero)
            }
            translate(size.width * (.25f + .12f * cos(motion * .65f)), size.height * (.8f + .08f * sin(motion * .85f))) {
                drawCircle(primary, radius, center = Offset.Zero)
            }
            drawRect(fade)
        }
    }) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = topInset + 12.dp, bottom = 48.dp)) {
                Text("音乐详情", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 20.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        if (cover.isNotBlank()) {
                            AsyncImage(rememberImageRequest(cover, size = 320), null,
                                Modifier.size(112.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                        } else Box(Modifier.size(112.dp).clip(androidx.compose.foundation.shape.CircleShape)
                            .background(Color.White.copy(alpha = .08f))) {
                            DiscFace(Modifier.fillMaxSize(), showEmptyMarker = true) {}
                            DiscCenterHole()
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(title, Modifier.combinedClickable(onClick = {}, onLongClick = {
                            context.copyToClipboard("音乐", title)
                        }), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (artist.isNotBlank()) Text(artist, Modifier.padding(top = 4.dp),
                            color = Color.White.copy(alpha = .72f), fontSize = 13.sp,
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
}

@Composable
private fun MusicHeroStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.End) {
        Text(value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 23.sp)
        Text(label, color = Color.White.copy(alpha = .65f), fontSize = 11.sp, lineHeight = 14.sp)
    }
}
