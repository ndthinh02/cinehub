package com.example.cinehub

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.cinehub.stitch.AccentTone
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.Catalog
import com.example.cinehub.stitch.CineHubTheme
import com.example.cinehub.stitch.Episode
import com.example.cinehub.stitch.EpisodeLayout
import com.example.cinehub.stitch.EpisodesScreen
import com.example.cinehub.stitch.Title
import com.example.cinehub.stitch.WatchSample
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EpisodeUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun opensAtCurrentRangeAndShowsOneTitleWithProgressInList() {
        val episodes = (1..252).map { Episode(it, "Tập $it", "", "") }
        val title = Title("episode-test", "Phim kiểm thử", "", 2026, "", "", "", 0, emptyList(), 0, 0,
            episodes = episodes, episodeCurrent = "252/280", kind = "series")
        val catalog = Catalog(resume = listOf(WatchSample(title, .4f, "", episode = 120)))
        compose.setContent {
            var mode by remember { mutableStateOf(EpisodeLayout.Grid) }
            CineHubTheme(Appearance(accent = AccentTone.Gold, motion = false)) {
                EpisodesScreen(title, catalog, back = {}, layout = mode, changeLayout = { mode = it },
                    initialGroup = null, play = {})
            }
        }
        compose.onNodeWithText("Tập 101–150").assertIsDisplayed().assertIsSelected()
        val back = compose.onNodeWithContentDescription("Quay lại").getUnclippedBoundsInRoot()
        val selector = compose.onNodeWithText("Lưới").getUnclippedBoundsInRoot()
        assertTrue(back.bottom <= selector.top)

        compose.onNodeWithText("Danh sách").performClick()
        compose.onNodeWithTag("episode-list").performScrollToNode(hasText("Tập 120"))
        compose.onAllNodesWithText("Tập 120").assertCountEquals(1)
        compose.onNodeWithTag("episode-progress", useUnmergedTree = true).assertExists()
    }
}
