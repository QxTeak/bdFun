package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.feature.video.application.VideoAiTarget
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.video.VideoMusic
import com.aritxonly.bdfun.core.model.video.VideoTag
import com.aritxonly.teakui.icons.AppGlyph
import top.yukonga.miuix.kmp.icon.glass.AiWriting
import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.modal.MiuixBottomSheet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Music
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun VideoMusicCapsules(
    music: List<VideoMusic>, topics: List<VideoTag>, slots: VideoDetailTailSlots, onTopic: (String) -> Unit,
    aiTarget: VideoAiTarget?, aiLoginRequired: Boolean,
) {
    var expanded by remember(music) { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = videoSectionGap).padding(horizontal = 16.dp)) {
        val pair = music.isNotEmpty() && topics.isNotEmpty()
        val aiWidth = (if (aiLoginRequired) 156.dp else 108.dp).coerceAtMost(maxWidth)
        val remaining = if (aiTarget == null) maxWidth else maxWidth - aiWidth - 8.dp
        val available = if (remaining < (if (pair) 192.dp else 92.dp)) maxWidth else remaining
        val width = if (pair) ((available - 8.dp) / 2).coerceAtLeast(0.dp) else available
        val capsuleWidth = width.coerceAtMost(240.dp)
        FlowRow(
            Modifier.fillMaxWidth(), maxItemsInEachRow = 3,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            music.firstOrNull()?.let { first ->
                val open = slots.openMusic(first)
                MusicTopicCapsule(first.title, MiuixIcons.Regular.Music, capsuleWidth, artist = first.actor) {
                    if (music.size > 1) expanded = true else open()
                }
            }
            topics.firstOrNull()?.let { topic ->
                val keyword = topic.name.trim()
                if (keyword.isNotEmpty()) MusicTopicCapsule(keyword, null, capsuleWidth) { onTopic(keyword) }
            }
            if (aiTarget != null) {
                MusicTopicCapsule(if (aiLoginRequired) "登录后可查看" else "AI 总结",
                    MiuixIcons.Glass.Regular.AiWriting, aiWidth,
                    onClick = slots.openAiSummary(aiTarget, aiLoginRequired))
            }
            for (index in 1 until topics.size) {
                val keyword = topics[index].name.trim()
                if (keyword.isNotEmpty()) MusicTopicCapsule(keyword, null, capsuleWidth) { onTopic(keyword) }
            }
        }
    }
    if (music.size > 1) {
        MiuixBottomSheet(show = expanded, title = "发现音乐", maxBodyHeight = slots.sheetHeight(),
            onDismissRequest = { expanded = false }) { padding ->
            LazyColumn(Modifier.fillMaxWidth(), contentPadding = padding) {
                items(music) { song ->
                    val onOpen = slots.openMusic(song)
                    Text(if (song.actor.isBlank()) song.title else "${song.title} · ${song.actor}",
                        color = MiuixTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth().clickable {
                            expanded = false
                            onOpen()
                        }.padding(horizontal = 20.dp, vertical = 16.dp))
                }
            }
        }
    }
}

@Composable
private fun MusicTopicCapsule(
    label: String, icon: ImageVector?, width: androidx.compose.ui.unit.Dp, artist: String? = null, onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val iconColor = if (colors.background.luminance() >= .5f) Color.Black else Color.White
    Row(Modifier.width(width).heightIn(min = 32.dp).clip(RoundedCornerShape(50))
        .background(colors.onBackground.copy(alpha = .055f)).clickable(onClick = onClick)
        .padding(start = 6.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).background(colors.onBackground.copy(alpha = .06f),
            androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
            if (icon != null) AppGlyph(icon, iconColor, size = 15.dp)
            else AppGlyph(com.aritxonly.bdfun.feature.video.R.drawable.miuix_annotation,
                iconColor, size = 15.dp)
        }
        Spacer(Modifier.width(6.dp))
        val titleColor = if (artist != null && colors.background.luminance() >= .5f) Color.Black else colors.onBackground
        val text = buildAnnotatedString {
            withStyle(SpanStyle(color = titleColor, fontWeight = FontWeight.SemiBold)) { append(label) }
            if (!artist.isNullOrBlank()) {
                withStyle(SpanStyle(color = colors.onSurfaceVariantSummary, fontWeight = FontWeight.Normal)) {
                    append(" · ")
                    append(artist)
                }
            }
        }
        Text(text, Modifier.weight(1f).fadingMarquee(), fontSize = if (artist != null) 12.sp else 13.sp,
            maxLines = 1, softWrap = false)
        Spacer(Modifier.width(3.dp))
        AppGlyph(teakIcons.ChevronForward, colors.onSurfaceVariantSummary, size = 15.dp)
    }
}

/** 遮罩位于跑马灯视口，短文本不应用透明边缘。 */
@Composable
internal fun Modifier.fadingMarquee(marquee: Modifier = Modifier.basicMarquee()): Modifier {
    var viewport by remember { mutableIntStateOf(0) }
    var content by remember { mutableIntStateOf(0) }
    val mask = if (viewport > 0 && content > viewport) {
        Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val edge = (12.dp.toPx() / size.width.coerceAtLeast(1f)).coerceAtMost(.45f)
                val gradient = Brush.horizontalGradient(
                    0f to Color.Transparent, edge to Color.Black,
                    1f - edge to Color.Black, 1f to Color.Transparent,
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(gradient, blendMode = BlendMode.DstIn)
                }
            }
    } else Modifier
    return onSizeChanged { viewport = it.width }.then(mask).then(marquee)
        .onSizeChanged { content = it.width }
}
