package com.aritxonly.bdfun.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import com.aritxonly.teakui.TeakDialogActions
import com.aritxonly.teakui.material.TeakSlotButton
import com.aritxonly.teakui.modal.TeakWindowDialog
import com.aritxonly.teakui.motion.TeakParticleBurstLayer
import com.aritxonly.teakui.motion.TeakParticleBurstState
import com.aritxonly.teakui.motion.rememberTeakParticleBurstState
import com.aritxonly.teakui.navigation.TeakChip
import kotlinx.coroutines.launch

internal val LocalCollectionEditor = staticCompositionLocalOf<CollectionEditor?> { null }

internal class CollectionEditor(val group: Boolean, val particles: TeakParticleBurstState) {
    var active by mutableStateOf(false)
        private set
    var checked by mutableStateOf(emptySet<Long>())
        private set
    var busy by mutableStateOf(false)
        private set
    var confirm by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
        private set
    private var eligible = emptySet<Long>()
    private var delete: (suspend (Long) -> Outcome<Unit>)? = null
    private var onDeleted: (suspend (Set<Long>) -> Unit)? = null

    fun bind(ids: Set<Long>, request: suspend (Long) -> Outcome<Unit>, apply: suspend (Set<Long>) -> Unit) {
        if (busy) return
        eligible = ids
        delete = request
        onDeleted = apply
        if (active) checked = checked.intersect(ids)
    }

    fun begin(id: Long?) {
        if (active || eligible.isEmpty()) return
        checked = setOfNotNull(id).intersect(eligible)
        active = true
    }

    fun toggle(id: Long) {
        if (!busy && id in eligible) checked = if (id in checked) checked - id else checked + id
    }

    fun toggleAll() {
        if (!busy) checked = if (checked == eligible) emptySet() else eligible
    }

    fun close() {
        if (busy) return
        checked = emptySet()
        active = false
        confirm = false
        error = null
    }

    suspend fun remove() {
        val request = delete ?: return
        val apply = onDeleted ?: return
        if (busy || checked.isEmpty()) return
        busy = true
        error = null
        try {
            val removed = mutableSetOf<Long>()
            for (id in checked) {
                when (val result = request(id)) {
                    is Outcome.Success -> removed.add(id)
                    is Outcome.Failure -> { error = result.error.messageOr("删除失败"); break }
                }
            }
            removed.forEach(particles::burstRecorded)
            checked = checked - removed
            eligible = eligible - removed
            active = checked.isNotEmpty()
            confirm = active
            if (removed.isNotEmpty()) apply(removed)
        } finally { busy = false }
    }
}

@Composable
internal fun rememberCollectionEditor(group: Boolean): CollectionEditor {
    val particles = rememberTeakParticleBurstState()
    return remember(group, particles) { CollectionEditor(group, particles) }
}

@Composable
internal fun CollectionDeleteConfirmation(editor: CollectionEditor) {
    val scope = rememberCoroutineScope()
    BackHandler(editor.active && !editor.confirm) { editor.close() }
    if (!editor.confirm) return
    val noun = if (editor.group) "分组" else "收藏夹"
    val hint = if (editor.group) "删除分组不会取消关注。" else "其中的收藏记录也会删除，无法恢复。"
    TeakWindowDialog(show = true, title = "删除选中的${editor.checked.size}个${noun}？",
        summary = editor.error ?: hint, onDismissRequest = { if (!editor.busy) editor.confirm = false }) {
        TeakDialogActions(horizontalSpacing = 8.dp, dismiss = { slot ->
            TeakSlotButton(onClick = { editor.confirm = false }, enabled = !editor.busy, modifier = slot) { Text("取消") }
        }, confirm = { slot ->
            TeakSlotButton(enabled = !editor.busy && editor.checked.isNotEmpty(), modifier = slot,
                onClick = { scope.launch { editor.remove() } }) { Text(if (editor.busy) "正在删除…" else "删除") }
        })
    }
}

@Composable
internal fun EditableCollectionChips(
    chips: List<TeakChip>, selectedKey: Any?, eligible: Set<Long>,
    onSelect: (TeakChip) -> Unit, delete: suspend (Long) -> Outcome<Unit>,
    onDeleted: suspend (Set<Long>) -> Unit, group: Boolean = false, inset: Dp = 12.dp,
) {
    val editor = LocalCollectionEditor.current
    if (editor == null || editor.group != group) {
        LibraryChipRow(chips, selectedKey, onSelect, inset)
        return
    }
    val haptics = LocalHapticFeedback.current
    SideEffect { editor.bind(eligible, delete, onDeleted) }
    Box {
        LibraryChipRow(chips, selectedKey, onSelect = { chip ->
            if (!editor.active) onSelect(chip) else (chip.key as? Long)?.let(editor::toggle)
        }, inset = inset, particles = editor.particles, onLongClick = { chip ->
            if (!editor.active && eligible.isNotEmpty()) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                editor.begin(chip.key as? Long)
            }
        }, badge = { chip ->
            val id = chip.key as? Long
            if (editor.active && id != null && id in eligible) PillCheck(id in editor.checked)
        })
        TeakParticleBurstLayer(editor.particles, Modifier.matchParentSize())
    }
}
