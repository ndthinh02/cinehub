package com.example.cinehub

import com.example.cinehub.stitch.GestureAxis
import com.example.cinehub.stitch.dragAxis
import com.example.cinehub.stitch.playerTime
import com.example.cinehub.stitch.swipeSeekTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerGestureMathTest {
    @Test
    fun touchSlopAndDiagonalWaitForClearDirection() {
        assertNull(dragAxis(4f, -2f, 8f))
        assertNull(dragAxis(32f, 30f, 8f))
        assertEquals(GestureAxis.Horizontal, dragAxis(-32f, 12f, 8f))
        assertEquals(GestureAxis.Vertical, dragAxis(12f, -32f, 8f))
    }

    @Test
    fun seekIsClampedInBothDirections() {
        assertEquals(0L, swipeSeekTarget(3000, 70_000, 400f, -300f))
        assertEquals(70_000L, swipeSeekTarget(68_000, 70_000, 400f, 300f))
        assertEquals(27_500L, swipeSeekTarget(10_000, 70_000, 400f, 100f))
        assertEquals(10_000L, swipeSeekTarget(10_000, 0, 400f, 100f))
    }

    @Test
    fun timeFormattingSupportsLongVideosAndUnknownDuration() {
        assertEquals("00:00", playerTime(-1))
        assertEquals("01:10", playerTime(70_000))
        assertEquals("1:02:03", playerTime(3_723_000))
    }
}
