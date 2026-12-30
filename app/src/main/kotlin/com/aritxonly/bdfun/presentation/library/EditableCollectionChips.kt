package com.aritxonly.bdfun.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aritxonly.bdfun.core.common.Outcome
import com.aritxonly.bdfun.core.common.messageOr
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.aritxonly.teakui.material.TeakSlotButton
import com.aritxonly.teakui.modal.AlertDialog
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
        confirm = false
        error = null
        try {
            val removed = mutableSetOf<Long>()
            for (id in checked) {
                when (val result = request(id)) {
                    is Outcome.Success -> removed.add(id)
                    is Outcome.Failure -> { error = result.error.messageOr("删除失败"); break }
                }
            }
            // 弹窗先退场，再用删除前登记的窗口坐标播放，避免列表重排覆盖锚点。
            removed.forEach(particles::burstRecorded)
            checked = checked - removed
            eligible = eligible - removed
            active = checked.isNotEmpty()
            if (removed.isNotEmpty()) apply(removed)
            // 部分失败时先让成功项的粒子可见，再提示剩余项的错误。
            if (active && removed.isNotEmpty()) kotlinx.coroutines.delay(450L)
            confirm = active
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
    // 宿主与页面同寿命，不能放在会随删除一起重排、裁剪的懒列表行内。
    TeakParticleBurstLayer(editor.particles)
    val colors = MiuixTheme.colorScheme
    val noun = if (editor.group) "分组" else "收藏夹"
    val hint = if (editor.group) "删除分组不会取消关注。" else "其中的收藏记录也会删除，无法恢复。"
    AlertDialog(
        show = editor.confirm,
        miuixTitle = "删除选中的${editor.checked.size}个${noun}？",
        miuixSummary = editor.error ?: hint,
        onDismissRequest = { if (!editor.busy) editor.confirm = false },
        dismissButton = {
            TeakSlotButton(
                onClick = { editor.confirm = false }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = Color.White, contentColor = Color.Black),
            ) { Text("取消", color = Color.Black) }
        },
        confirmButton = {
            TeakSlotButton(
                onClick = { if (editor.confirm && !editor.busy) scope.launch { editor.remove() } },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(color = colors.primary, contentColor = Color.White),
            ) { Text("删除", color = Color.White) }
        },
    )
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
}
