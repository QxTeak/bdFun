package com.aritxonly.bdfun.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.aritxonly.bdfun.AppAccent
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.aritxonly.teakui.material.TeakSlotButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.aritxonly.bdfun.core.domain.DanmakuCloudConfig
import com.aritxonly.bdfun.core.domain.DanmakuCloudRule
import com.aritxonly.teakui.modal.MiuixBottomSheet
import com.aritxonly.bdfun.core.domain.DanmakuRuleKind

@Composable
internal fun DanmakuCloudRulesEntry(onInteract: () -> Unit, maxBodyHeight: androidx.compose.ui.unit.Dp? = null) {
    val page = LocalVideoPageState.current
    val controller = page.danmakuModeration
    var open by remember(controller) { mutableStateOf(false) }
    DmActionRow(title = "云端屏蔽规则", onClick = { onInteract(); open = true })
    MiuixBottomSheet(show = open, title = "云端屏蔽规则", onDismissRequest = { open = false }, maxBodyHeight = maxBodyHeight) { padding ->
        if (controller == null || com.aritxonly.bdfun.AppGraph.session.value == null) {
            DanmakuRulesUnavailable(controller == null, { open = false }, Modifier.padding(padding).padding(16.dp))
        } else {
            val state by controller.state.collectAsState()
            DanmakuRulesPanel(
                state.rules, onBack = { open = false },
                add = controller::addRule, remove = controller::deleteRule,
                sync = { controller.syncConfig(DanmakuCloudConfig.from(page.settings)) },
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            )
        }
    }
}


@Composable
internal fun FullscreenDanmakuCloudRules(onBack: () -> Unit) {
    val page = LocalVideoPageState.current
    val controller = page.danmakuModeration
    val available = controller != null && com.aritxonly.bdfun.AppGraph.session.value != null
    Column(Modifier.fillMaxSize().padding(top = 30.dp, bottom = 18.dp)) {
        PanelHeader("云端屏蔽规则", onBack)
        Spacer(Modifier.height(10.dp))
        if (!available || controller == null) {
            Text(if (controller == null) "云端屏蔽规则暂不可用" else "登录后可使用云端屏蔽规则",
                color = Color.White.copy(alpha = .5f), fontSize = 13.sp, modifier = Modifier.padding(vertical = 18.dp))
        } else {
            val state by controller.state.collectAsState()
            FullscreenRulesContent(state.rules, controller::addRule, controller::deleteRule,
                { controller.syncConfig(DanmakuCloudConfig.from(page.settings)) })
        }
    }
}

@Composable
private fun FullscreenRulesContent(
    rules: List<DanmakuCloudRule>, add: suspend (DanmakuRuleKind, String) -> Boolean,
    remove: suspend (Long) -> Boolean, sync: suspend () -> Boolean,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var kind by remember { mutableStateOf(DanmakuRuleKind.Keyword) }
    var value by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DanmakuRuleKind.entries.forEach { option ->
                    FullscreenRuleButton(option.label(), option == kind, Modifier.weight(1f)) { kind = option }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(value, { value = it }, modifier = Modifier.weight(1f).padding(12.dp), singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp), cursorBrush = SolidColor(AppAccent),
                    decorationBox = { field -> Box {
                        if (value.isBlank()) Text(if (kind == DanmakuRuleKind.Sender) "发送者哈希" else "输入${kind.label()}",
                            color = Color.White.copy(alpha = .5f), fontSize = 15.sp)
                        field()
                    } })
                FullscreenRuleButton("添加", false, enabled = value.isNotBlank() && !busy) {
                    busy = true
                    scope.launch { try { if (add(kind, value)) value = "" else context.showToast("添加屏蔽规则失败") } finally { busy = false } }
                }
            }
        }
        item {
            FullscreenRuleButton("上传当前弹幕设置", false, Modifier.fillMaxWidth(), enabled = !busy) {
                busy = true
                scope.launch { try { context.showToast(if (sync()) "弹幕设置已同步" else "同步失败，请确认已登录") } finally { busy = false } }
            }
        }
        if (rules.isEmpty()) item {
            Text("暂无屏蔽规则", color = Color.White.copy(alpha = .5f), fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 18.dp))
        }
        items(rules, key = { it.id }) { rule ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${rule.kind.label()} · ${rule.value}", color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                FullscreenRuleButton("移除", false) { scope.launch { if (!remove(rule.id)) context.showToast("移除屏蔽规则失败") } }
            }
        }
    }
}

@Composable
private fun FullscreenRuleButton(label: String, selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(12.dp))
        .background(if (selected) AppAccent.copy(alpha = .18f) else Color.White.copy(alpha = .055f))
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 12.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center) {
        Text(label, color = if (!enabled) Color.White.copy(alpha = .35f) else if (selected) AppAccent else Color.White, fontSize = 15.sp, maxLines = 1)
    }
}

@Composable
private fun DanmakuRulesUnavailable(unavailable: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        TeakSlotButton(onClick = onBack, colors = danmakuModalButtonColors()) { Text("返回") }
        Text(if (unavailable) "云端屏蔽规则暂不可用" else "登录后可使用云端屏蔽规则",
            color = MiuixTheme.colorScheme.onBackground, modifier = Modifier.padding(vertical = 16.dp))
    }
}

@Composable
internal fun DanmakuRulesPanel(
    rules: List<DanmakuCloudRule>, onBack: () -> Unit,
    add: suspend (DanmakuRuleKind, String) -> Boolean, remove: suspend (Long) -> Boolean,
    sync: suspend () -> Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val buttonColors = danmakuModalButtonColors()
    var kind by remember { mutableStateOf(DanmakuRuleKind.Keyword) }
    var value by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    LazyColumn(modifier, contentPadding = contentPadding) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TeakSlotButton(onClick = onBack, colors = buttonColors, modifier = Modifier.weight(1f), insideMargin = PaddingValues(4.dp)) { Text("返回", maxLines = 1) }
                DanmakuRuleKind.entries.forEach { option ->
                    TeakSlotButton(onClick = { kind = option }, colors = buttonColors, modifier = Modifier.weight(1f), insideMargin = PaddingValues(4.dp)) {
                        Text(if (option == kind) "✓ ${option.label()}" else option.label(), maxLines = 1)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(value, { value = it }, modifier = Modifier.weight(1f).padding(8.dp), singleLine = true,
                    textStyle = TextStyle(color = colors.onBackground), cursorBrush = SolidColor(colors.primary),
                    decorationBox = { field ->
                        Box {
                            if (value.isBlank()) Text(if (kind == DanmakuRuleKind.Sender) "发送者哈希" else "输入${kind.label()}",
                                color = colors.onSurfaceVariantSummary)
                            field()
                        }
                    })
                TeakSlotButton(enabled = value.isNotBlank() && !busy, colors = buttonColors, onClick = {
                    busy = true
                    scope.launch {
                        try { if (add(kind, value)) value = "" else context.showToast("添加屏蔽规则失败") }
                        finally { busy = false }
                    }
                }) { Text("添加") }
            }
        }
        item {
            TeakSlotButton(enabled = !busy, colors = buttonColors, onClick = {
                busy = true
                scope.launch {
                    try { context.showToast(if (sync()) "弹幕设置已同步" else "同步失败，请确认已登录") }
                    finally { busy = false }
                }
            }) { Text("上传当前弹幕设置") }
        }
        items(rules, key = { it.id }) { rule ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${rule.kind.label()} · ${rule.value}", color = colors.onBackground, modifier = Modifier.weight(1f))
                TeakSlotButton(colors = buttonColors, onClick = { scope.launch { if (!remove(rule.id)) context.showToast("移除屏蔽规则失败") } }) { Text("移除") }
            }
        }
    }
}

private fun DanmakuRuleKind.label() = when (this) {
    DanmakuRuleKind.Keyword -> "关键词"
    DanmakuRuleKind.Pattern -> "正则"
    DanmakuRuleKind.Sender -> "作者"
}
