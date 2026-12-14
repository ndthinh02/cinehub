package com.example.cinehub

import androidx.compose.ui.unit.dp
import com.example.cinehub.stitch.libraryGenres
import com.example.cinehub.stitch.libraryPosterColumns
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryCardsTest {
    @Test fun gridDefaultsToThreeColumnsAndFitsNarrowerOrLargeTextLayouts() {
        assertEquals(3, libraryPosterColumns(360.dp, 1f))
        assertEquals(2, libraryPosterColumns(300.dp, 1f))
        assertEquals(2, libraryPosterColumns(360.dp, 1.4f))
        assertEquals(3, libraryPosterColumns(720.dp, 1.4f))
    }

    @Test fun metadataKeepsTheFirstTwoDistinctGenresInCatalogOrder() {
        assertEquals("Chính kịch, Hài", libraryGenres(" Chính kịch, CHÍNH KỊCH, , Hài, Kinh dị"))
        assertEquals("Hoạt hình", libraryGenres("Hoạt hình"))
        assertEquals("", libraryGenres(""))
    }
}
