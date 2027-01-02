package com.aritxonly.bdfun.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WindowRefreshRateArbiterTest {
    private val smart = Any()
    private val player = Any()

    @Test fun playerOwnsFullscreenWindowAndSmartRefreshYields() {
        val arbiter = WindowRefreshRateArbiter()
        arbiter.registerSmart(smart)
        assertEquals(1f, arbiter.requestSmart(smart, 1f))
        assertEquals(60f, arbiter.requestPlayer(player, 60f))

        assertNull(arbiter.requestSmart(smart, 1f))
        assertEquals(120f, arbiter.requestPlayer(player, 120f))
        assertEquals(60f, arbiter.requestPlayer(player, 60f))
        assertEquals(0f, arbiter.requestPlayer(player, 0f))

        // 暂停全屏时播放器请求 0；退出全屏后应由页面重新取得 1Hz，不能被旧缓存吞掉。
        assertNull(arbiter.releasePlayer(player))
        assertEquals(1f, arbiter.requestSmart(smart, 1f))
    }

    @Test fun bindingHalfScreenPlayerDoesNotClobberSmartRefreshRequest() {
        val arbiter = WindowRefreshRateArbiter()
        arbiter.registerSmart(smart)
        assertEquals(1f, arbiter.requestSmart(smart, 1f))

        // 半屏播放器从未申请全屏租约，销毁或切换都不应该写 0。
        assertNull(arbiter.releasePlayer(player))
        assertNull(arbiter.requestSmart(smart, 1f))
    }

    @Test fun lastSmartOwnerDetachOnlyClearsWhenNoPlayerOwnsWindow() {
        val arbiter = WindowRefreshRateArbiter()
        arbiter.registerSmart(smart)
        assertEquals(1f, arbiter.requestSmart(smart, 1f))
        assertEquals(60f, arbiter.requestPlayer(player, 60f))
        assertNull(arbiter.unregisterSmart(smart))
        assertEquals(0f, arbiter.releasePlayer(player))

        arbiter.registerSmart(smart)
        assertEquals(1f, arbiter.requestSmart(smart, 1f))
        assertEquals(0f, arbiter.unregisterSmart(smart))
        assertNull(arbiter.unregisterSmart(smart))
    }

    @Test fun lastRequesterRestoresSystemDefaultAndRequestsAreDeduplicated() {
        val arbiter = WindowRefreshRateArbiter()
        assertEquals(60f, arbiter.requestPlayer(player, 60f))
        assertEquals(0f, arbiter.requestPlayer(player, 0f))
        assertNull(arbiter.requestPlayer(player, 0f))
        assertEquals(60f, arbiter.requestPlayer(player, 60f))
        assertEquals(0f, arbiter.releasePlayer(player))
        assertNull(arbiter.releasePlayer(player))
    }

    @Test fun multipleSmartOwnersAggregateRequestsAndRecomputeWhenOneLeaves() {
        val arbiter = WindowRefreshRateArbiter()
        val second = Any()
        arbiter.registerSmart(smart)
        arbiter.registerSmart(second)

        assertEquals(1f, arbiter.requestSmart(smart, 1f))
        assertNull(arbiter.requestSmart(second, 1f))
        // 左栏刚触摸、右栏仍静止时不能被右栏的 1Hz 请求覆盖。
        assertEquals(0f, arbiter.requestSmart(smart, 0f))
        assertNull(arbiter.requestSmart(second, 1f))
        assertEquals(1f, arbiter.requestSmart(smart, 1f))
        assertEquals(0f, arbiter.requestSmart(second, 0f))
        // 触摸的栏位退出后，仍在的静止栏位要重新接管为 1Hz。
        assertEquals(1f, arbiter.unregisterSmart(second))
        assertEquals(0f, arbiter.unregisterSmart(smart))
        assertNull(arbiter.unregisterSmart(smart))
    }

    @Test fun unregisteredSmartOwnerCannotOverrideWindow() {
        val arbiter = WindowRefreshRateArbiter()
        assertNull(arbiter.requestSmart(smart, 1f))
        assertEquals(60f, arbiter.requestPlayer(player, 60f))
        assertNull(arbiter.requestSmart(smart, 0f))
        assertEquals(0f, arbiter.releasePlayer(player))
    }

    @Test fun delayedUpdateFromPreviousPlayerWaitsUntilReplacementLeaves() {
        val arbiter = WindowRefreshRateArbiter()
        val replacement = Any()
        assertEquals(120f, arbiter.requestPlayer(player, 120f))
        assertEquals(90f, arbiter.requestPlayer(replacement, 90f))
        assertNull(arbiter.requestPlayer(player, 60f))
        assertEquals(60f, arbiter.releasePlayer(replacement))
        assertEquals(0f, arbiter.releasePlayer(player))
    }

    @Test fun newerFullscreenPlayerTakesOverAndOldReleaseCannotClearIt() {
        val arbiter = WindowRefreshRateArbiter()
        val replacement = Any()
        assertEquals(60f, arbiter.requestPlayer(player, 60f))
        assertEquals(120f, arbiter.requestPlayer(replacement, 120f))

        // 旧页面稍后才完成释放，不能把新页面的租约清掉。
        assertNull(arbiter.releasePlayer(player))
        assertEquals(90f, arbiter.requestPlayer(replacement, 90f))
        assertEquals(0f, arbiter.releasePlayer(replacement))
    }
}
