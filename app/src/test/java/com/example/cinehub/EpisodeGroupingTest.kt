package com.example.cinehub

import com.example.cinehub.stitch.Episode
import com.example.cinehub.stitch.Title
import com.example.cinehub.stitch.detailTitle
import com.example.cinehub.stitch.episodeGroupIndex
import com.example.cinehub.stitch.listTitle
import com.example.cinehub.stitch.groupEpisodes
import com.example.cinehub.stitch.releaseProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EpisodeGroupingTest {
    @Test fun episodeListTitlesDoNotRepeatTheNumber() {
        val episode = Episode(62, "Tập 62", "", "", "tap-62")
        assertEquals("Tập 62", episode.listTitle)
        assertEquals("Tập 62", episode.copy(title = "").listTitle)
        assertEquals("Tập 62: Gặp lại", episode.copy(title = "Gặp lại").listTitle)
        assertEquals("Tập 62: Gặp lại", episode.copy(title = "Tập 62: Gặp lại").listTitle)
    }

    @Test fun selectsCurrentOrLastAvailableNumberedGroup() {
        val episodes = (1..252).map { Episode(it, "Tập $it", "", "") }
        val groups = groupEpisodes(episodes)
        val current = episodeGroupIndex(groups, 120)
        val latest = episodeGroupIndex(groups, null)
        assertEquals("Tập 101–150", groups[current].label(current))
        assertEquals("Tập 251–252", groups[latest].label(latest))
        assertEquals(0, episodeGroupIndex(emptyList(), null))
    }

    @Test
    fun detailUsesVietnameseNameAndFormatsPublishedCounts() {
        val title = Title("test", "Tên tiếng Việt", "Original title", 2026, "", "", "", 0, emptyList(), 0, 0,
            kind = "series", episodeCurrent = "Tập 252 (Vietsub)", episodeTotal = "280 tập")
        assertEquals("Tên tiếng Việt", title.detailTitle)
        assertEquals("Original title", title.copy(name = "").detailTitle)
        assertEquals("252/280 tập", title.releaseProgress())
        assertEquals("500/500 tập", title.copy(episodeCurrent = "Hoàn Tất (500/500)").releaseProgress())
        assertEquals("252 tập", title.copy(episodeTotal = null).releaseProgress())
        assertEquals("280 tập", title.copy(episodeCurrent = "Trailer").releaseProgress())
        assertNull(title.copy(kind = "single").releaseProgress())
    }
    @Test
    fun groupSizesFollowTheConfiguredBoundaries() {
        val cases = mapOf(
            10 to listOf(10), 11 to listOf(10, 1), 50 to List(5) { 10 },
            51 to listOf(25, 25, 1), 100 to List(4) { 25 }, 101 to listOf(50, 50, 1),
            225 to listOf(50, 50, 50, 50, 25),
        )
        cases.forEach { (count, sizes) ->
            val titles = (count downTo 1).map { Episode(count - it + 1, "Tập $it", "", "", "tap-$it") }
            val result = groupEpisodes(titles)
            assertEquals(sizes, result.map { it.episodes.size })
            assertEquals(titles.reversed(), result.flatMap { it.episodes })
            if (count == 225) assertEquals("Tập 201–225", result.last().label(result.lastIndex))
        }
    }

    @Test
    fun specialEpisodesKeepTheOriginalPlaybackIndex() {
        val special = Episode(1, "Ngoại truyện", "", "", "special-1")
        val tenth = Episode(2, "Tập 10", "", "", "tap-10")
        val second = Episode(3, "Tập 2", "", "", "tap-2")
        val episodes = listOf(special, tenth, second)
        assertEquals(listOf(3, 2, 1), groupEpisodes(episodes).single().episodes.map(Episode::number))
    }
}
