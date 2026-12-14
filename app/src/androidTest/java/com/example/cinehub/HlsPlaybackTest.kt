package com.example.cinehub

import android.net.Uri
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cinehub.stitch.PlaybackSession
import com.example.cinehub.stitch.PlaybackSource
import java.io.File
import kotlin.io.path.createTempDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HlsPlaybackTest {
    @Test
    fun opensLocalHlsAndSwitchesBetweenItsActualQualityTracks() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val playlist = createTempDirectory(context.cacheDir.toPath(), "cinehub-hls-").toFile()
        var session: PlaybackSession? = null
        try {
            val assets = instrumentation.context.assets
            requireNotNull(assets.list("cinehub-hls")).forEach { name ->
                assets.open("cinehub-hls/$name").use { input -> File(playlist, name).outputStream().use { input.copyTo(it) } }
            }
            instrumentation.runOnMainSync {
                val source = PlaybackSource(Uri.fromFile(File(playlist, "master.m3u8")).toString(),
                    testMedia = true, mimeType = MimeTypes.APPLICATION_M3U8)
                session = PlaybackSession(context, source).apply { updateForeground(true); togglePlay() }
            }
            val player = requireNotNull(session)
            fun await(condition: () -> Boolean) {
                val end = SystemClock.elapsedRealtime() + 12_000
                do {
                    var satisfied = false
                    instrumentation.runOnMainSync { satisfied = condition() }
                    if (satisfied) return
                    SystemClock.sleep(60)
                } while (SystemClock.elapsedRealtime() < end)
                error("Trình phát chưa đạt trạng thái mong đợi")
            }
            await { player.status.playing && player.status.seekable }
            instrumentation.runOnMainSync {
                player.togglePlay()
                assertTrue(player.status.duration >= 4_500)
                assertEquals(setOf("144p", "240p"), player.tracks(C.TRACK_TYPE_VIDEO).map { it.label }.toSet())
                player.selectVideo(player.tracks(C.TRACK_TYPE_VIDEO).first { it.label == "144p" })
            }
            await { player.tracks(C.TRACK_TYPE_VIDEO).singleOrNull { it.selected }?.label == "144p" }
            instrumentation.runOnMainSync {
                player.selectVideo(player.tracks(C.TRACK_TYPE_VIDEO).first { it.label == "240p" })
                player.seekTo(2_000)
            }
            await { player.tracks(C.TRACK_TYPE_VIDEO).singleOrNull { it.selected }?.label == "240p" && player.position >= 2_000 }
        } finally {
            instrumentation.runOnMainSync { session?.release() }
            playlist.deleteRecursively()
        }
    }
}
