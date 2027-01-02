package com.aritxonly.bdfun.infra.bili

import android.content.Context
import android.content.SharedPreferences
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class BiliCookieJar(context: Context) : CookieJar {
    private val prefs: SharedPreferences = context.getSharedPreferences("bili_session", Context.MODE_PRIVATE)
    private val cookies = ConcurrentHashMap<String, Cookie>()

    init {
        prefs.getString(KEY_COOKIES, null)?.lineSequence()?.forEach { line ->
            val parts = line.split('\t')
            if (parts.size >= 5) {
                runCatching {
                    val builder = Cookie.Builder()
                        .name(parts[0])
                        .value(parts[1])
                        .domain(parts[2].removePrefix("."))
                        .path(parts[3])
                    if (parts[4].toLongOrNull()?.let { it > 0 } == true) {
                        builder.expiresAt(parts[4].toLong())
                    }
                    val cookie = builder.build()
                    cookies[cookie.name] = cookie
                }
            }
        }
        reconcileSession()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (!url.host.endsWith("bilibili.com")) return emptyList()
        val now = System.currentTimeMillis()
        return cookies.values.filter { cookie ->
            (cookie.expiresAt == Long.MAX_VALUE || cookie.expiresAt > now) && cookie.matches(url)
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        var changed = false
        cookies.forEach {
            if (it.name.isNotBlank()) {
                // B 站几乎每个响应都下发 Cookie；值没变就别再整份序列化写盘。
                val previous = this.cookies[it.name]
                if (previous == null || previous.value != it.value || previous.expiresAt != it.expiresAt) {
                    this.cookies[it.name] = it
                    changed = true
                }
            }
        }
        if (changed) {
            persist()
            refreshSessionFingerprintIfMarked()
        }
    }

    fun put(name: String, value: String, domain: String = "bilibili.com") {
        if (name.isBlank()) return
        if (value.isNotBlank() && cookies[name]?.value == value) return
        cookies[name] = Cookie.Builder()
            .name(name)
            .value(value)
            .domain(domain)
            .path("/")
            .build()
        persist()
    }

    internal fun replaceWebSession(values: Map<String, String>, verifiedMid: Long) {
        beginSessionChange()
        val replacement = (values + ("DedeUserID" to verifiedMid.toString())).mapValues { (name, value) ->
            Cookie.Builder().name(name).value(value).domain("bilibili.com").path("/").build()
        }
        val appAccess = cookies["access_key"]?.takeIf { mid == verifiedMid }
        cookies.clear()
        cookies.putAll(replacement)
        if (appAccess != null) cookies[appAccess.name] = appAccess
        persist()
        markSessionCurrent()
    }

    fun value(name: String): String = cookies[name]?.value.orEmpty()

    /** 拼成 Cookie 请求头；播放器直接拉流时也要带，否则部分 CDN 会 403。 */
    fun header(): String = cookies.values.joinToString("; ") { "${it.name}=${it.value}" }

    val csrf: String get() = value("bili_jct")

    val hasSession: Boolean get() = value("SESSDATA").isNotBlank()

    val mid: Long get() = value("DedeUserID").toLongOrNull() ?: 0L

    fun clear() {
        cookies.clear()
        prefs.edit().remove(KEY_COOKIES).remove(KEY_SESSION_FORMAT).remove(KEY_SESSION_FINGERPRINT).apply()
    }

    private fun persist() {
        prefs.edit().putString(KEY_COOKIES, serializeCookies()).apply()
    }

    private fun serializeCookies(): String = cookies.values.joinToString("\n") {
        listOf(
            it.name,
            it.value,
            it.domain,
            it.path,
            if (it.expiresAt == Long.MAX_VALUE) "0" else it.expiresAt.toString(),
        ).joinToString("\t")
    }

    /** 登录写入前让旧指纹失效，避免进程在写入一半时被当成完整的新登录。 */
    internal fun beginSessionChange() = clearSessionMarker()

    /** 新扫码或网页登录完整写入后调用；启动时用它区分新版登录和旧版遗留/回滚覆盖。 */
    internal fun markSessionCurrent() {
        if (!hasSessionMaterial()) {
            clearSessionMarker()
            return
        }
        prefs.edit()
            .putInt(KEY_SESSION_FORMAT, SESSION_FORMAT_VERSION)
            .putString(KEY_SESSION_FINGERPRINT, sessionFingerprint())
            .apply()
    }

    private fun reconcileSession() {
        if (!hasSessionMaterial()) {
            clearSessionMarker()
            return
        }
        val format = prefs.getInt(KEY_SESSION_FORMAT, 0)
        val saved = prefs.getString(KEY_SESSION_FINGERPRINT, null)
        if (format == SESSION_FORMAT_VERSION && saved == sessionFingerprint()) return
        cookies.keys.removeAll(legacyAccountCookieNames)
        persist()
        clearSessionMarker()
    }

    private fun refreshSessionFingerprintIfMarked() {
        if (prefs.getInt(KEY_SESSION_FORMAT, 0) != SESSION_FORMAT_VERSION) return
        prefs.edit().putString(KEY_SESSION_FINGERPRINT, sessionFingerprint()).apply()
    }

    private fun clearSessionMarker() {
        prefs.edit().remove(KEY_SESSION_FORMAT).remove(KEY_SESSION_FINGERPRINT).apply()
    }

    private fun hasSessionMaterial(): Boolean = legacyAccountCookieNames.any {
        cookies[it]?.value?.isNotBlank() == true
    }

    /** 只对登录相关 Cookie 取值，普通响应刷新不改身份；旧版本写入时无法更新此指纹。 */
    private fun sessionFingerprint(): String {
        val material = legacyAccountCookieNames.sorted().mapNotNull { name ->
            cookies[name]?.value?.takeIf { it.isNotBlank() }?.let { "$name=$it" }
        }.joinToString("\u0000")
        return MessageDigest.getInstance("SHA-256")
            .digest(material.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val KEY_COOKIES = "cookies_v1"
        const val KEY_SESSION_FORMAT = "session_format_v2"
        const val KEY_SESSION_FINGERPRINT = "session_fingerprint_v2"
        const val SESSION_FORMAT_VERSION = 2
    }
}

internal val legacyAccountCookieNames = setOf(
    "SESSDATA", "bili_jct", "DedeUserID", "DedeUserID__ckMd5", "sid", "access_key", "refresh_token",
)
