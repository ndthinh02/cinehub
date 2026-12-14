package com.example.cinehub

import com.example.cinehub.stitch.MovieImage
import com.example.cinehub.stitch.MovieImageKind
import org.junit.Assert.assertEquals
import org.junit.Test

class MovieImageSizingTest {
    private val backdrop = MovieImage("/frame.jpg", MovieImageKind.Backdrop, 1920, 1080, null,
        mapOf(1280 to "w1280", 300 to "w300", 780 to "w780"), "original")

    @Test fun picksSmallestAdequateWidthAndCapsNormalRequests() {
        assertEquals("w300", backdrop.urlFor(220))
        assertEquals("w780", backdrop.urlFor(750))
        assertEquals("w1280", backdrop.urlFor(1080))
        assertEquals("w1280", backdrop.urlFor(3000))
    }

    @Test fun originalsRequireExplicitPermissionAndAUsefulLargerImage() {
        assertEquals("w1280", backdrop.urlFor(1200, allowOriginal = true))
        assertEquals("original", backdrop.urlFor(1800, allowOriginal = true))
        assertEquals("w780", backdrop.copy(width = 650).urlFor(1800, allowOriginal = true))
    }
}
