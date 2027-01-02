package com.aritxonly.bdfun.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class MineTopBoundaryTest {
    @Test fun missingProfileDistinguishesGuestFromPendingOrFailedRestore() {
        val request = MineScreenRequest(null, false)
        assertEquals(null, request.accountPlaceholder)
        val saved = request.copy(loggedIn = true)
        assertEquals("正在加载账号资料…", saved.copy(sessionLoading = true).accountPlaceholder)
        assertEquals("账号资料暂不可用", saved.accountPlaceholder)
    }

    @Test fun dragPassesBottomRemainderToSpringAndBlocksOnlyTop() {
        val input = NestedScrollSource.UserInput
        for (distance in listOf(0f, 30f)) {
            assertEquals(Offset.Zero, MineTopBoundary.onPostScroll(Offset(0f, -distance), Offset(3f, -8f), input))
            assertEquals(Offset(0f, 8f), MineTopBoundary.onPostScroll(Offset(0f, distance), Offset(3f, 8f), input))
        }
    }

    @Test fun flingPassesBottomVelocityAndPreservesHorizontalMotion() = runBlocking {
        assertEquals(Velocity.Zero, MineTopBoundary.onPostFling(Velocity(0f, -500f), Velocity(80f, -200f)))
        assertEquals(Velocity(0f, 200f), MineTopBoundary.onPostFling(Velocity(0f, 500f), Velocity(80f, 200f)))
    }
}
