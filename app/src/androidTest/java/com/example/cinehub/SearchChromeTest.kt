package com.example.cinehub

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import com.example.cinehub.stitch.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SearchChromeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun settingsSearchPinsOnScrollAndStillFilters() {
        val appearance = Appearance()
        var opened: SettingsDestination? = null
        compose.setContent {
            CineHubTheme(appearance) {
                SettingsScreen(appearance, { opened = it }, appearanceError = false, back = {})
            }
        }
        val title = compose.onNodeWithTag("settings-display-title")
        val search = compose.onNodeWithTag("settings-pinned-search")
        val list = compose.onNodeWithTag("settings-list")
        val expandedTop = search.getUnclippedBoundsInRoot().top
        list.performTouchInput { swipeUp(durationMillis = 650) }
        val collapsedTop = search.getUnclippedBoundsInRoot().top
        assertTrue(collapsedTop < expandedTop)
        assertTrue(title.getUnclippedBoundsInRoot().let { it.bottom - it.top } <= 1.dp)
        list.performTouchInput { swipeUp(durationMillis = 650) }
        assertEquals(collapsedTop, search.getUnclippedBoundsInRoot().top)
        list.performTouchInput { swipeDown(durationMillis = 650) }
        assertEquals(expandedTop, search.getUnclippedBoundsInRoot().top)
        compose.onNode(hasSetTextAction()).performTextReplacement("phụ đề")
        compose.onNodeWithText("Phụ đề").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(SettingsDestination.Captions, opened) }
        compose.onNode(hasSetTextAction()).performTextReplacement("mạng")
        compose.onNodeWithText("Mạng và dữ liệu").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(SettingsDestination.Network, opened) }
    }

    @Test fun searchBarPinsAndProfileJoinsItWhenTitleCollapses() {
        val catalog = Catalog(
            genresFromProvider = listOf(MovieFacet("hai-huoc", "Hài hước"), MovieFacet("kinh-di", "Kinh dị"),
                MovieFacet("hanh-dong", "Hành động"), MovieFacet("tinh-cam", "Tình cảm")),
            countriesFromProvider = (1..30).map { MovieFacet("country-$it", "Quốc gia $it") },
        )
        var profileOpened = false
        compose.setContent {
            CineHubTheme(Appearance(motion = false)) {
                SearchTheme {
                    SearchScreen(catalog, { _, _ -> }, null, remember { CatalogPages() }, emptyList(), emptyList(),
                        null, {}, {}, {}, {}, {}, {}, remember { SearchViewModel(SavedStateHandle()) }, "Minh",
                        { profileOpened = true })
                }
            }
        }
        val title = compose.onNodeWithTag("search-display-title")
        val searchBar = compose.onNodeWithTag("search-pinned-bar")
        val avatar = compose.onNodeWithTag("search-profile")
        val grid = compose.onNodeWithTag("search-suggestions")
        val expandedTop = searchBar.getUnclippedBoundsInRoot().top
        assertTrue(expandedTop > 40.dp)
        grid.performTouchInput { swipeUp(durationMillis = 650) }
        val collapsedTop = searchBar.getUnclippedBoundsInRoot().top
        assertTrue(title.getUnclippedBoundsInRoot().let { it.bottom - it.top } <= 1.dp)
        assertTrue(collapsedTop < expandedTop)
        assertTrue(avatar.getUnclippedBoundsInRoot().top <= collapsedTop + 8.dp)
        grid.performTouchInput { swipeUp(durationMillis = 650) }
        assertTrue(searchBar.getUnclippedBoundsInRoot().top == collapsedTop)
        grid.performTouchInput { swipeDown(durationMillis = 650) }
        assertTrue(searchBar.getUnclippedBoundsInRoot().top > collapsedTop)
        avatar.performClick()
        compose.runOnIdle { assertTrue(profileOpened) }
    }

    @Test fun searchColorsFollowThemeChanges() {
        val appearance = mutableStateOf(Appearance(theme = ThemeMode.Dark, motion = false))
        var checkColors: () -> Unit = {}
        compose.setContent {
            CineHubTheme(appearance.value) {
                SearchTheme {
                    val actual = MaterialTheme.colorScheme
                    val palette = LocalCinePalette.current
                    SideEffect {
                        checkColors = {
                            assertEquals(appearance.value.theme, palette.mode)
                            assertEquals(palette.surfaces.background, actual.background)
                            assertEquals(palette.surfaces.primaryText, actual.onBackground)
                            assertEquals(palette.accent, actual.primary)
                        }
                    }
                }
            }
        }
        compose.runOnIdle { checkColors() }
        for (theme in listOf(ThemeMode.Light, ThemeMode.Amoled, ThemeMode.Midnight)) {
            compose.runOnIdle { appearance.value = appearance.value.copy(theme = theme, accent = AccentTone.Purple) }
            compose.runOnIdle { checkColors() }
        }
    }
}
