package com.example.cinehub

import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cinehub.stitch.Episode
import com.example.cinehub.stitch.EpisodeServer
import com.example.cinehub.stitch.PlaybackSession
import com.example.cinehub.stitch.Title
import com.example.cinehub.stitch.castMediaItem
import com.example.cinehub.stitch.kkPhimPlaybackOptions
import com.example.cinehub.stitch.neighboringCastEpisode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CastPlaybackTest {
    @Test fun buildsHlsItemWithEpisodeAndServerMetadata() {
        val title = film().copy(posterUrl = "http://example.invalid/poster.jpg", backdropUrl = "https://example.invalid/backdrop.jpg")
        val source = kkPhimPlaybackOptions(title, title.episodes.first()).first()
        val item = requireNotNull(castMediaItem(title, 1, source))

        assertEquals(title.name, item.mediaMetadata.title)
        assertEquals("Tập 1 · Vietsub", item.mediaMetadata.subtitle)
        assertEquals(title.backdropUrl, item.mediaMetadata.artworkUri.toString())
        assertEquals(source.uri, item.localConfiguration?.uri.toString())
        assertEquals(MimeTypes.APPLICATION_M3U8, item.localConfiguration?.mimeType)
        assertEquals(source.sourceId, item.mediaId)
    }

    @Test fun refusesEmbedInsecureAndMismatchedSources() {
        val title = film()
        val direct = kkPhimPlaybackOptions(title, title.episodes.first()).first()

        assertNull(castMediaItem(title, 1, direct.copy(uri = "https://example.invalid/embed/1")))
        assertNull(castMediaItem(title, 1, direct.copy(uri = "http://example.invalid/1.m3u8")))
        assertNull(castMediaItem(title, 1, direct.copy(sourceId = "approved")))
        assertNull(castMediaItem(title, 2, direct))
        assertTrue(kkPhimPlaybackOptions(title, title.episodes[1]).none { it.serverLabel == "Vietsub" })
    }

    @Test fun skipsEpisodesWithoutHlsOnTheSelectedServer() {
        val title = film()
        assertEquals(3, neighboringCastEpisode(title, 1, "Vietsub", forward = true)?.number)
        assertEquals(1, neighboringCastEpisode(title, 3, "Vietsub", forward = false)?.number)
        assertNull(neighboringCastEpisode(title, 3, "Vietsub", forward = true))
        assertEquals(2, neighboringCastEpisode(title, 1, "Lồng tiếng", forward = true)?.number)
    }

    @Test fun handsPositionAndPausedStateBackToLocalPlayer() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val title = film()
        val source = kkPhimPlaybackOptions(title, title.episodes.first()).first()
        val castItem = requireNotNull(castMediaItem(title, 1, source))

        instrumentation.runOnMainSync {
            val receiver = ExoPlayer.Builder(context).build()
            val playback = PlaybackSession(context, source, startAt = 14_000L, castItem = castItem)
            try {
                assertFalse(playback.castRoutesAvailable)
                assertFalse(playback.showCastAction)
                playback.showCastAction = true
                assertTrue(playback.showCastAction)
                playback.updateForeground(true)
                assertTrue(playback.transferToCast(receiver, "TV thử nghiệm", desiredPlay = false))
                assertSame(receiver, playback.engine)
                assertEquals(castItem, receiver.currentMediaItem)
                assertEquals(14_000L, receiver.currentPosition)
                assertFalse(receiver.playWhenReady)
                receiver.seekTo(25_000L)
                playback.updatePosition()
                playback.resumeLocally()
                assertSame(playback.localEngine, playback.engine)
                assertEquals(25_000L, playback.engine?.currentPosition)
                assertEquals(false, playback.engine?.playWhenReady)
            } finally {
                playback.release()
                receiver.release()
            }
        }
    }

    private fun film() = Title("cast-test", "Phim kiểm thử", "Cast test", 2026, "", "", "", 0,
        emptyList(), 0, 0, episodes = listOf(
            episode(1, EpisodeServer("Vietsub", null, hlsUrl = "https://example.invalid/1.m3u8")),
            episode(2, EpisodeServer("Vietsub", null, hasEmbed = true),
                EpisodeServer("Lồng tiếng", null, hlsUrl = "https://example.invalid/dub-2.m3u8")),
            episode(3, EpisodeServer("Vietsub", null, hlsUrl = "https://example.invalid/3.m3u8")),
        ))

    private fun episode(number: Int, vararg servers: EpisodeServer) =
        Episode(number, "Tập $number", "", "", servers = servers.toList())
}
