package com.example.cinehub

import com.example.cinehub.stitch.ActiveViewingTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ActiveViewingTimeTest {
    @Test
    fun onlyCountsActiveIntervalsAndDrainsEachCheckpointOnce() {
        val time = ActiveViewingTime()
        time.update(true, 100L)
        time.update(true, 200L)
        time.update(false, 350L)
        assertEquals(250L, time.checkpoint(950L))
        assertEquals(0L, time.checkpoint(1000L))

        time.update(true, 1200L)
        assertEquals(300L, time.checkpoint(1500L))
        time.update(false, 1600L)
        assertEquals(100L, time.checkpoint(1700L))
    }
}
