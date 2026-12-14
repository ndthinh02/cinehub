package com.example.cinehub

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.Catalog
import com.example.cinehub.stitch.CatalogBrowse
import com.example.cinehub.stitch.CineHubTheme
import com.example.cinehub.stitch.MovieFacet
import com.example.cinehub.stitch.SearchGenresScreen
import com.example.cinehub.stitch.SearchCountriesScreen
import com.example.cinehub.stitch.rememberListReveal
import com.example.cinehub.stitch.rememberSearchBrowseTiles
import com.example.cinehub.stitch.searchCatalogSections
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SearchGenrePickerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun searchShowsSixCountriesAndAllCountriesPreservesTheSelectedSlug() {
        val countries = listOf(MovieFacet("phap", "Pháp"), MovieFacet("viet-nam", "Việt Nam"),
            MovieFacet("han-quoc", "Hàn Quốc"), MovieFacet("trung-quoc", "Trung Quốc"),
            MovieFacet("nhat-ban", "Nhật Bản"), MovieFacet("thai-lan", "Thái Lan"), MovieFacet("an-do", "Ấn Độ"))
        val catalog = Catalog(countriesFromProvider = countries)
        var selected: CatalogBrowse? = null
        val browse: (CatalogBrowse) -> Unit = { selected = it }
        compose.setContent {
            var expanded by remember { mutableStateOf(false) }
            CineHubTheme(Appearance(motion = false)) {
                if (expanded) SearchCountriesScreen(catalog, { expanded = false }, browse)
                else {
                    val grid = rememberLazyGridState()
                    val reveal = rememberListReveal(grid)
                    val tiles = rememberSearchBrowseTiles(catalog, emptyList())
                    LazyVerticalGrid(GridCells.Fixed(2), state = grid) {
                        searchCatalogSections(tiles, reveal, browse, showAllGenres = {}, showAllCountries = { expanded = true })
                    }
                }
            }
        }
        compose.onNodeWithText("Ấn Độ").assertIsDisplayed()
        compose.onNodeWithText("Pháp").assertDoesNotExist()
        compose.onNodeWithText("Xem tất cả").performClick()
        compose.onNodeWithText("Pháp").performClick()
        compose.runOnIdle { assertEquals("phap", selected?.country) }
    }

    @Test fun searchShowsFourGenresAndAllGenresPreservesTheSelectedSlug() {
        val genres = (1..6).map { MovieFacet("genre-$it", "Thể loại $it") }
        val catalog = Catalog(genresFromProvider = genres)
        var selection: CatalogBrowse? = null
        val browse: (CatalogBrowse) -> Unit = { selection = it }
        compose.setContent {
            var expanded by remember { mutableStateOf(false) }
            CineHubTheme(Appearance(motion = false)) {
                if (expanded) {
                    SearchGenresScreen(catalog, { expanded = false }, browse)
                } else {
                    val list = rememberLazyGridState()
                    val reveal = rememberListReveal(list)
                    val tiles = rememberSearchBrowseTiles(catalog, emptyList())
                    LazyVerticalGrid(GridCells.Fixed(2), state = list) {
                        searchCatalogSections(tiles, reveal, browse, showAllGenres = { expanded = true }, showAllCountries = {})
                    }
                }
            }
        }

        compose.onNodeWithText("Thể loại 4").assertIsDisplayed()
        compose.onNodeWithText("Thể loại 5").assertDoesNotExist()
        compose.onNodeWithText("Xem tất cả").performClick()
        compose.onNodeWithText("Thể loại 5").performClick()
        compose.runOnIdle { assertEquals("genre-5", selection?.genre) }
    }
}
