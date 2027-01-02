package com.aritxonly.bdfun.ui

import com.aritxonly.bdfun.core.application.SessionIdentity
import org.junit.Assert.*
import org.junit.Test

class MonthlyChargeWebPageTest {
    @Test fun cashierFitsPortraitLandscapeAndTabletWithoutCropping() {
        for ((w, h) in listOf(336f to 760f, 760f to 336f, 900f to 1024f)) {
            val scale = chargePageScale(w, h)
            assertTrue(scale > 0 && scale <= 1f)
            assertTrue(496f * scale <= w + .001f && 660f * scale <= h + .001f)
            assertTrue(scale == 1f || 496f * scale >= w - .001f || 660f * scale >= h - .001f)
        }
    }

    @Test fun `only HTTPS Bilibili hosts are trusted`() {
        assertTrue(isChargeWebHost("https", "member.bilibili.com"))
        assertTrue(isChargeWebHost("https", "bilibili.com"))
        assertFalse(isChargeWebHost("http", "member.bilibili.com"))
        assertFalse(isChargeWebHost("https", "bilibili.com.example.org"))
        assertFalse(isChargeWebHost("https", "evilbilibili.com"))
        assertFalse(isChargeWebHost("file", null))
    }
    @Test fun `only well formed account cookies are copied`() {
        assertEquals(listOf("SESSDATA=test", "bili_jct=csrf"),
            chargeCookies("SESSDATA=test; unrelated=device; bili_jct=csrf; sid=; DedeUserID=bad\r\nvalue"))
    }
    @Test fun `logout switch and return to same account invalidate prior session`() {
        val owner = SessionIdentity(42L, 7L)
        assertTrue(canLoadChargeSession(owner, owner, true, 42L))
        assertFalse(canLoadChargeSession(owner, SessionIdentity(null, 8L), false, 0L))
        assertFalse(canLoadChargeSession(owner, SessionIdentity(43L, 8L), true, 43L))
        assertFalse(canLoadChargeSession(owner, SessionIdentity(42L, 9L), true, 42L))
        assertFalse(canLoadChargeSession(owner, owner, false, 42L))
    }

}
