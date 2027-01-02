package com.aritxonly.bdfun.infra.bili

import android.app.Application
import android.content.Context
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], manifest = Config.NONE)
class BiliCookieJarTest {
    private lateinit var app: Application

    @Before fun setUp() {
        app = RuntimeEnvironment.getApplication()
        prefs().edit().clear().commit()
    }

    @Test fun legacyLoginIsClearedWhileDeviceCookiesAndOtherPreferencesSurvive() {
        prefs().edit()
            .putString(KEY_COOKIES, cookies(
                "SESSDATA" to "legacy-session",
                "bili_jct" to "legacy-csrf",
                "DedeUserID" to "42",
                "access_key" to "legacy-token",
                "refresh_token" to "legacy-refresh",
                "buvid3" to "device-3",
                "buvid4" to "device-4",
                "b_nut" to "device-nut",
            ))
            .putString("keep", "preference")
            .commit()

        val jar = BiliCookieJar(app)

        assertFalse(jar.hasSession)
        assertEquals("", jar.value("access_key"))
        assertEquals("device-3", jar.value("buvid3"))
        assertEquals("device-4", jar.value("buvid4"))
        assertEquals("device-nut", jar.value("b_nut"))
        assertEquals("preference", prefs().getString("keep", null))
        assertEquals("device-3", BiliCookieJar(app).value("buvid3"))
    }

    @Test fun newLoginSurvivesRestartAndCookieRefreshButLegacyOverwriteIsCleared() {
        val jar = BiliCookieJar(app)
        saveLogin(jar, session = "new-session", token = "new-token")

        val restarted = BiliCookieJar(app)
        assertTrue(restarted.hasSession)
        assertEquals("new-session", restarted.value("SESSDATA"))
        assertEquals("new-token", restarted.value("access_key"))

        val refreshed = Cookie.Builder()
            .name("SESSDATA").value("refreshed-session")
            .domain("bilibili.com").path("/").build()
        restarted.saveFromResponse("https://api.bilibili.com".toHttpUrl(), listOf(refreshed))
        assertEquals("refreshed-session", BiliCookieJar(app).value("SESSDATA"))

        prefs().edit().putString(KEY_COOKIES, cookies(
            "SESSDATA" to "old-version-session",
            "bili_jct" to "old-version-csrf",
            "DedeUserID" to "42",
            "access_key" to "old-version-token",
            "buvid3" to "device-3",
        )).commit()

        val upgraded = BiliCookieJar(app)
        assertFalse(upgraded.hasSession)
        assertEquals("", upgraded.value("access_key"))
        assertEquals("device-3", upgraded.value("buvid3"))
    }

    @Test fun partialLoginOrLogoutCannotBeReusedAsAValidSession() {
        val jar = BiliCookieJar(app)
        saveLogin(jar, session = "new-session", token = "new-token")
        jar.beginSessionChange()
        jar.put("SESSDATA", "partial-session")
        assertFalse(BiliCookieJar(app).hasSession)

        jar.clear()
        assertFalse(jar.hasSession)
        prefs().edit().putString(KEY_COOKIES, cookies(
            "SESSDATA" to "old-version-session",
            "access_key" to "old-version-token",
        )).commit()
        assertFalse(BiliCookieJar(app).hasSession)
    }

    private fun saveLogin(jar: BiliCookieJar, session: String, token: String) {
        jar.beginSessionChange()
        jar.put("SESSDATA", session)
        jar.put("bili_jct", "csrf")
        jar.put("DedeUserID", "42")
        jar.put("DedeUserID__ckMd5", "ck")
        jar.put("access_key", token)
        jar.markSessionCurrent()
    }

    private fun cookies(vararg values: Pair<String, String>): String =
        values.joinToString("\n") { (name, value) ->
            listOf(name, value, "bilibili.com", "/", "0").joinToString("\t")
        }

    private fun prefs() = app.getSharedPreferences("bili_session", Context.MODE_PRIVATE)

    private companion object {
        const val KEY_COOKIES = "cookies_v1"
    }
}
