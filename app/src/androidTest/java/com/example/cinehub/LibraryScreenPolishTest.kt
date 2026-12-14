package com.example.cinehub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.Catalog
import com.example.cinehub.stitch.CineHubTheme
import com.example.cinehub.stitch.LibraryScreen
import com.example.cinehub.stitch.LibrarySection
import com.example.cinehub.stitch.MotionSpeed
import com.example.cinehub.stitch.Title
import com.example.cinehub.stitch.WatchSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryScreenPolishTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun swipingSelectsTheNextTabAndHistoryKeepsItsConfirmation() {
        val film = film("one", "Phim kiểm thử", 2024)
        val watch = WatchSample(film, .5f, "Còn 20 phút")
        var deleteCalls = 0
        showLibrary(Catalog(titles = listOf(film), resume = listOf(watch))) { deleteCalls++ }

        compose.onNodeWithText("Danh sách").assertIsSelected()
        compose.onRoot().performTouchInput { swipeLeft(startX = width * .8f, endX = width * .17f) }
        compose.onNodeWithText("Yêu thích").assertIsSelected()
        compose.onNodeWithText("Lịch sử").performClick().assertIsSelected()
        compose.onNodeWithText("Gần đây").assertIsDisplayed()
        compose.onNodeWithContentDescription("Tùy chọn lịch sử").performClick()
        compose.onNodeWithText("Xóa tất cả").performClick()
        compose.onNodeWithText("Xóa lịch sử xem").assertIsDisplayed()
        assertEquals(0, deleteCalls)
    }

    @Test fun gridAlignsReleaseYearsForTitlesOfDifferentLengths() {
        val short = film("short", "Gió", 2025)
        val long = film("long", "Kỳ nghỉ mãi mãi về sau và một điều ước thành hiện thực", 2026)
        showLibrary(Catalog(titles = listOf(short, long), watchlist = listOf(short.id, long.id)))

        val first = compose.onNodeWithText("2025", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText("2026", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(first.top.value, second.top.value, 1f)
    }

    @Test fun aTapSelectsTheDestinationBeforeThePagerFinishes() {
        val film = film("one", "Phim kiểm thử", 2024)
        showLibrary(Catalog(titles = listOf(film)), appearance = Appearance(motionSpeed = MotionSpeed.Quarter))
        compose.onNodeWithText("Danh sách").assertIsSelected()
        compose.mainClock.autoAdvance = false
        try {
            compose.onNodeWithText("Lịch sử").performClick()
            compose.mainClock.advanceTimeBy(32)
            compose.onNodeWithText("Lịch sử").assertIsSelected()

            compose.onNodeWithText("Yêu thích").performClick()
            compose.mainClock.advanceTimeBy(32)
            compose.onNodeWithText("Yêu thích").assertIsSelected()
        } finally {
            compose.mainClock.autoAdvance = true
        }
        compose.onNodeWithText("Phim yêu thích").assertIsDisplayed()
    }

    @Test fun favoritesCanSwitchToListAndRemoveTheSelectedTitle() {
        val film = film("favorite", "Phim yêu thích kiểm thử", 2026)
        var removed: String? = null
        showLibrary(Catalog(titles = listOf(film)), favorites = listOf(film.id), remove = { removed = it.id })

        compose.onNodeWithText("Yêu thích").performClick()
        compose.onNodeWithContentDescription("Hiển thị dạng lưới").assertIsSelected()
        compose.onNodeWithContentDescription("Bỏ yêu thích ${film.name}").assertDoesNotExist()
        compose.onNodeWithContentDescription("Hiển thị dạng danh sách").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Bỏ yêu thích ${film.name}").performClick()
        compose.runOnIdle { assertEquals(film.id, removed) }
    }

    @Test fun historyShowsExactlyTwoCardsPerRow() {
        val films = listOf(film("first", "Phim A", 2024), film("second", "Phim B", 2025), film("third", "Phim C", 2026))
        showLibrary(Catalog(titles = films, history = films.map { WatchSample(it, .5f, "Còn 20 phút") }))
        compose.onNodeWithText("Lịch sử").performClick().assertIsSelected()

        val first = compose.onNodeWithText("Phim A", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText("Phim B", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val third = compose.onNodeWithText("Phim C", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(first.top.value, second.top.value, 1f)
        assertTrue(second.left > first.left)
        assertEquals(first.left.value, third.left.value, 1f)
        assertTrue(third.top > first.top)
    }

    @Test fun resumeUsesTwoColumnsAndOpensTheStoredEpisode() {
        val films = listOf(film("first", "Phim A", 2024), film("second", "Phim B", 2025), film("third", "Phim C", 2026))
        val watches = films.mapIndexed { index, title ->
            WatchSample(title, .5f, "Còn 20 phút", episode = index + 3, positionMs = 22_000, durationMs = 44_000)
        }
        var played: Pair<String, Int?>? = null
        showLibrary(Catalog(titles = films, resume = watches), player = { title, episode -> played = title.id to episode })
        compose.onNodeWithText("Xem tiếp").performClick().assertIsSelected()

        val first = compose.onNodeWithText("Phim A", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val second = compose.onNodeWithText("Phim B", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val third = compose.onNodeWithText("Phim C", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(first.top.value, second.top.value, 1f)
        assertTrue(second.left > first.left)
        assertEquals(first.left.value, third.left.value, 1f)
        assertTrue(third.top > first.top)
        compose.onNodeWithText("Phim B").performClick()
        compose.runOnIdle { assertEquals("second" to 4, played) }
    }

    private fun showLibrary(catalog: Catalog, favorites: List<String> = emptyList(),
                            remove: (Title) -> Unit = {}, player: (Title, Int?) -> Unit = { _, _ -> },
                            appearance: Appearance = Appearance(motion = false),
                            clear: (String?) -> Unit = {}) {
        compose.setContent {
            var section by remember { mutableStateOf(LibrarySection.Saved) }
            CineHubTheme(appearance) {
                Box(Modifier.width(320.dp)) {
                    LibraryScreen(catalog, favorites, section, { section = it }, open = { _, _ -> },
                        player = player, clearHistory = clear, removeFavorite = remove, discover = {})
                }
            }
        }
    }

    private fun film(id: String, name: String, year: Int) =
        Title(id, name, name, year, "Chính kịch", "", "", 60, emptyList(), 0, 0)
}
