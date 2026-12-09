package com.example.cinehub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrototypeTest {
    @Test fun searchesVietnameseWithOrWithoutDiacritics() {
        assertEquals("dem cua nhung xac song", searchKey(" Đêm của những xác sống "))
        assertTrue(MockCatalog.spotlight.matches("thanh pho"))
        assertTrue(MockCatalog.spotlight.matches("METROPOLIS"))
        assertFalse(MockCatalog.spotlight.matches("Băng đảng"))
    }

    @Test fun trailerKeepsThePreviousEpisodeAndPosition() {
        val film = MockCatalog.films.last()
        val state = PrototypeState()
        state.open(film, 4)
        state.seek(65f)
        state.open(film, isTrailer = true)
        state.seek(500f)
        assertEquals(90f, state.active!!.position)
        state.close()
        state.open(film)
        assertEquals(4, state.active!!.episode)
        assertEquals(65f, state.active!!.position)
    }
}

