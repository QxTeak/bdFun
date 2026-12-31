package com.aritxonly.bdfun.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.core.model.video.VideoMusic
import com.aritxonly.teakui.modal.MiuixBottomSheet
import com.aritxonly.teakui.icons.AppGlyph
import com.aritxonly.teakui.icons.AdaptiveTeakUIIcons.Companion.current as teakIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun VideoMusicCapsules(music: List<VideoMusic>, slots: VideoDetailTailSlots) {
    val first = music.firstOrNull() ?: return
    var expanded by remember(music) { mutableStateOf(false) }
    val open = slots.openMusic(first)
    val colors = MiuixTheme.colorScheme
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = videoSectionGap)
            .width(238.dp).clip(RoundedCornerShape(50))
            .background(colors.onBackground.copy(alpha = .06f))
            .clickable { if (music.size > 1) expanded = true else open() }
            .padding(start = 8.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        slots.musicDisc(first, Modifier.size(38.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(first.title, color = colors.onBackground, fontSize = 16.sp, lineHeight = 18.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.basicMarquee())
            if (first.actor.isNotBlank()) {
                Text(first.actor, color = colors.onBackground.copy(alpha = 0.55f), fontSize = 13.sp, lineHeight = 15.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        AppGlyph(teakIcons.ChevronForward, colors.onBackgroundVariant, size = 17.dp)
    }
    if (music.size > 1) {
        MiuixBottomSheet(show = expanded, title = "发现音乐", maxBodyHeight = slots.sheetHeight(),
            onDismissRequest = { expanded = false }) { padding ->
            LazyColumn(Modifier.fillMaxWidth(), contentPadding = padding) {
                items(music) { song ->
                    val onOpen = slots.openMusic(song)
                    Text(if (song.actor.isBlank()) song.title else "${song.title} · ${song.actor}",
                        color = colors.onBackground,
                        modifier = Modifier.fillMaxWidth().clickable {
                            expanded = false
                            onOpen()
                        }.padding(horizontal = 20.dp, vertical = 16.dp))
                }
            }
        }
    }
}
