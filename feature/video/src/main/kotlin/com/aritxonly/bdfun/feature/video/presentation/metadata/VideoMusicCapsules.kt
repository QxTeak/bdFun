package com.aritxonly.bdfun.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.video.VideoMusic
import com.aritxonly.bdfun.core.model.video.VideoTag
import com.aritxonly.teakui.icons.AppGlyph
import com.aritxonly.teakui.icons.TeakIcons
import com.aritxonly.teakui.icons.lucide.Hash
import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import com.aritxonly.teakui.modal.MiuixBottomSheet
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Music
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun VideoMusicCapsules(
    music: List<VideoMusic>, topics: List<VideoTag>, slots: VideoDetailTailSlots, onTopic: (String) -> Unit,
) {
    var expanded by remember(music) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(top = videoSectionGap)
            .horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        music.firstOrNull()?.let { first ->
            val open = slots.openMusic(first)
            MusicTopicCapsule("发现《${first.title}》", MiuixIcons.Regular.Music) {
                if (music.size > 1) expanded = true else open()
            }
        }
        topics.forEach { topic ->
            val keyword = topic.name.trim()
            MusicTopicCapsule(keyword, TeakIcons.Hash) { onTopic(keyword) }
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
private fun MusicTopicCapsule(label: String, icon: ImageVector, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(Modifier.widthIn(max = 190.dp).height(32.dp).clip(RoundedCornerShape(50))
        .background(colors.surfaceContainerHigh).clickable(onClick = onClick)
        .padding(start = 10.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        AppGlyph(icon, colors.onBackgroundVariant, size = 16.dp)
        Spacer(Modifier.width(5.dp))
        Text(label, Modifier.weight(1f, fill = false).basicMarquee(), color = colors.onBackgroundVariant,
            fontSize = 13.sp, maxLines = 1, softWrap = false)
        Spacer(Modifier.width(3.dp))
        AppGlyph(teakIcons.ChevronForward, colors.onBackgroundVariant, size = 15.dp)
    }
}
