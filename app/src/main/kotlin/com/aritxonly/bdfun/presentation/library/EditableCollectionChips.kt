package com.aritxonly.bdfun.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.teakui.material.TeakSlotButton
import com.aritxonly.teakui.motion.TeakParticleBurstLayer
import com.aritxonly.teakui.motion.rememberTeakParticleBurstState
import com.aritxonly.teakui.navigation.TeakChip
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun EditableCollectionChips(
    chips: List<TeakChip>, selectedKey: Any?, eligible: Set<Long>,
    onSelect: (TeakChip) -> Unit, delete: suspend (Long) -> Outcome<Unit>,
    onDeleted: suspend (Set<Long>) -> Unit, group: Boolean = false, inset: Dp = 12.dp,
) {
    val particles = rememberTeakParticleBurstState()
    val scope = rememberCoroutineScope()
    var selection by remember { mutableStateOf<Set<Long>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val editing = selection != null
    val checked = selection.orEmpty().intersect(eligible)
    fun change(value: Set<Long>?) {
        if (busy) return
        selection = value
        confirm = false
        error = null
    }
    BackHandler(editing) { change(null) }
    Column {
        Box {
            val labels = if (!editing) chips else chips.map { chip ->
                val id = chip.key as? Long
                if (id == null || id !in eligible) chip
                else chip.copy(label = (if (id in checked) "✓  " else "○  ") + chip.label)
            }
            LibraryChipRow(labels, selectedKey, onSelect = { chip ->
                val id = chip.key as? Long
                if (!editing) onSelect(chip)
                else if (id != null && id in eligible) change(if (id in checked) checked - id else checked + id)
            }, inset = inset, particles = particles, onLongClick = { chip ->
                val id = chip.key as? Long
                if (!editing && eligible.isNotEmpty()) change(setOfNotNull(id).intersect(eligible))
            })
            TeakParticleBurstLayer(particles, Modifier.matchParentSize())
        }
        if (!editing) return@Column
        val colors = MiuixTheme.colorScheme
        if (confirm) Text(if (group) "删除分组不会取消关注。" else "所选收藏夹和其中的收藏记录将被删除，无法恢复。",
            color = colors.onSurfaceVariantSummary)
        error?.let { Text(it, color = colors.error) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            TeakSlotButton(onClick = { change(null) }, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text("取消", color = colors.onSurface)
            }
            TeakSlotButton(enabled = !busy && checked.isNotEmpty(), modifier = Modifier.weight(1f), onClick = {
                if (!confirm) { confirm = true; return@TeakSlotButton }
                if (busy) return@TeakSlotButton
                busy = true
                scope.launch {
                    try {
                        val removed = mutableSetOf<Long>()
                        error = null
                        for (id in checked) {
                            when (val result = delete(id)) {
                                is Outcome.Success -> removed.add(id)
                                is Outcome.Failure -> { error = result.error.messageOr("删除失败"); break }
                            }
                        }
                        removed.forEach(particles::burstRecorded)
                        selection = (checked - removed).takeIf { it.isNotEmpty() }
                        confirm = false
                        if (removed.isNotEmpty()) onDeleted(removed)
                    } finally { busy = false }
                }
            }) {
                Text(if (busy) "正在删除…" else if (confirm) "确认删除" else "删除（${checked.size}）", color = colors.error)
            }
        }
    }
}
