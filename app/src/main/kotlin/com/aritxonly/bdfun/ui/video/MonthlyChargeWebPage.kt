package com.aritxonly.bdfun.ui

import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aritxonly.bdfun.openInAppWebPage
import com.aritxonly.bdfun.core.application.SessionIdentity
import com.aritxonly.teakui.modal.AlertDialog
import com.aritxonly.teakui.modal.TextButton
import androidx.compose.material3.Text
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

private val chargeCookieNames = setOf("SESSDATA", "bili_jct", "DedeUserID", "DedeUserID__ckMd5", "sid")

internal fun chargeCookies(header: String): List<String> = header.split(';').map(String::trim).filter {
    val name = it.substringBefore('=')
    name in chargeCookieNames && '=' in it && it.substringAfter('=').isNotEmpty() &&
        it.none { c -> c == '\r' || c == '\n' }
}

internal fun isChargeWebHost(scheme: String?, host: String?): Boolean {
    val domain = host?.lowercase() ?: return false
    return scheme.equals("https", true) && (domain == "bilibili.com" || domain.endsWith(".bilibili.com"))
}

internal fun canLoadChargeSession(owner: SessionIdentity, current: SessionIdentity, loggedIn: Boolean, mid: Long): Boolean =
    owner == current && owner.mid != null && loggedIn && mid == owner.mid

private suspend fun CookieManager.writeCookie(url: String, value: String) =
    suspendCancellableCoroutine<Boolean> { continuation ->
        setCookie(url, value) { result -> if (continuation.isActive) continuation.resume(result) }
    }

@Composable
internal fun MonthlyChargeWebPage(mid: Long, onClose: () -> Unit) {
    val context = LocalContext.current
    val runtime = LocalVideoPageState.current.dependencies.runtime
    val identity = runtime.session.identity
    val owner = remember { identity }
    var ready by remember { mutableStateOf(false) }
    var externalUrl by remember { mutableStateOf<String?>(null) }
    var activeView by remember { mutableStateOf<WebView?>(null) }
    val manager = remember { CookieManager.getInstance() }
    LaunchedEffect(identity) { if (identity != owner) onClose() }
    LaunchedEffect(owner) {
        webSessionMutex.withLock {
            try {
                val cleared = preparePassportSession({ manager.getCookie(it).orEmpty() }) { url, cookie ->
                    manager.writeCookie(url, cookie)
                }
                val cookies = runtime.chargeCookiesFor(owner)
                if (cleared && cookies.any { it.startsWith("SESSDATA=") }) {
                    val written = cookies.all {
                        val httpOnly = if (it.startsWith("SESSDATA=")) "; HttpOnly" else ""
                        manager.writeCookie("https://member.bilibili.com/", "$it; Domain=bilibili.com; Path=/; Secure$httpOnly")
                    }
                    if (written && runtime.isCurrent(owner)) ready = true
                }
                if (ready) awaitCancellation() else {
                    context.showToast("请先登录，或稍后重试")
                    onClose()
                }
            } finally {
                ready = false
                activeView?.apply { stopLoading(); onPause(); settings.javaScriptEnabled = false }
                withContext(NonCancellable) {
                    preparePassportSession({ manager.getCookie(it).orEmpty() }) { url, cookie -> manager.writeCookie(url, cookie) }
                    manager.flush()
                }
            }
        }
    }
    if (ready && identity == owner) {
        Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            ChargePageFrame { modifier ->
                AndroidView(
                    modifier = modifier,
                    factory = { context -> WebView(context).apply {
                        activeView = this
                        setBackgroundColor(android.graphics.Color.WHITE)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                                if (!request.isForMainFrame || isChargeWebHost(request.url.scheme, request.url.host)) return false
                                if (request.url.scheme.equals("https", true) && !request.url.host.isNullOrBlank() && request.url.userInfo == null) {
                                    externalUrl = request.url.toString()
                                } else context.showToast("无法打开此支付链接")
                                return true
                            }
                        }
                        loadUrl("https://member.bilibili.com/mall/upower-pay?mid=$mid&oid=$mid&type=fullscreen")
                    } },
                    onRelease = { it.stopLoading(); it.destroy(); if (activeView === it) activeView = null },
                )
            }
        }
    }
    externalUrl?.let { url ->
        AlertDialog(show = true, onDismissRequest = { externalUrl = null },
            miuixTitle = "打开外部支付页面？",
            miuixSummary = "将使用浏览器打开 ${android.net.Uri.parse(url).host}，应用登录状态不会传给浏览器。",
            dismissButton = { TextButton(onClick = { externalUrl = null }, miuixText = "取消") { Text("取消") } },
            confirmButton = { TextButton(onClick = {
                externalUrl = null
                runCatching { openInAppWebPage(context, url) }.onFailure { context.showToast("无法打开浏览器") }
            }, miuixText = "打开", primary = true) { Text("打开") } })
    }

}

// 官网两种收银台均按 495 × 658 CSS 像素绝对居中，给 WebView 完整视口后再等比缩放。
internal fun chargePageScale(width: Float, height: Float): Float =
    minOf(1f, width / 496f, height / 660f).coerceAtLeast(0f)

@Composable
private fun ChargePageFrame(content: @Composable (Modifier) -> Unit) {
    BoxWithConstraints {
        val scale = chargePageScale((maxWidth - 24.dp).value, (maxHeight - 24.dp).value)
        Box(
            Modifier.size(496.dp * scale, 660.dp * scale)
                .clip(RoundedCornerShape(15.dp * scale)).background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            content(Modifier.requiredSize(496.dp, 660.dp).graphicsLayer {
                scaleX = scale
                scaleY = scale
            })
        }
    }
}
