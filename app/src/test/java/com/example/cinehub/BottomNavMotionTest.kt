package com.example.cinehub

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import com.example.cinehub.stitch.CineMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomNavMotionTest {
    @Test
    fun leadingEdgeMovesAheadInBothDirectionsAndSettlesAtTheSelectedTab() {
        val motion = CineMotion(enabled = true)
        for ((start, end) in listOf(0f to 1f, 3f to 0f)) {
            val leading = animation(motion, start, end, leading = true)
            val trailing = animation(motion, start, end, leading = false)
            val direction = if (end > start) 1f else -1f
            val difference = leading.getValueFromNanos(90_000_000) - trailing.getValueFromNanos(90_000_000)
            assertTrue("The leading edge should stretch the capsule in the direction of travel", difference * direction > 0f)
            assertEquals(end, leading.getValueFromNanos(1_000_000_000), .01f)
            assertEquals(end, trailing.getValueFromNanos(1_000_000_000), .01f)
        }
    }

    @Test
    fun reducedMotionPlacesBothEdgesAtTheSelectedTabImmediately() {
        val motion = CineMotion(enabled = false)
        assertEquals(3f, animation(motion, 0f, 3f, leading = true).getValueFromNanos(16_000_000), 0f)
        assertEquals(3f, animation(motion, 0f, 3f, leading = false).getValueFromNanos(16_000_000), 0f)
    }

    private fun animation(motion: CineMotion, start: Float, end: Float, leading: Boolean) =
        TargetBasedAnimation(motion.indicatorSpring(leadingEdge = leading), Float.VectorConverter, start, end)
}
