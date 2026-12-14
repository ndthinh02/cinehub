package com.example.cinehub

import android.content.Context
import android.content.res.Configuration
import android.media.AudioManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.swipe
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.media3.common.C
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cinehub.stitch.AppearanceStore
import com.example.cinehub.stitch.PlaybackSession
import com.example.cinehub.stitch.MovieDatabase
import com.example.cinehub.stitch.PlayerModel
import com.example.cinehub.stitch.PlayerSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerInteractionTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun autoNextPlaysTheNextEpisodeAndBackReturnsToDetails() = withTestSettings {
        val store = AppearanceStore(compose.activity)
        val dao = MovieDatabase.get(compose.activity).movies()
        val saved = runBlocking { dao.entry("vampires") }
        runBlocking { store.updatePlayer { it.copy(autoNext = true) }; dao.clearHistory("vampires") }
        try {
            compose.waitUntil(12_000) { compose.onAllNodesWithText("Tìm kiếm").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty() }
            if (compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithText("Bỏ qua").performClick()
            compose.onNodeWithText("Tìm kiếm").performClick()
            compose.onNode(hasSetTextAction()).performTextInput("Băng đảng bóng đêm")
            val result = hasText("Băng đảng bóng đêm") and !hasSetTextAction()
            compose.waitUntil(10_000) { compose.onAllNodes(result).fetchSemanticsNodes().isNotEmpty() }
            compose.onAllNodes(result)[0].performClick()
            compose.onNodeWithText("Phát tập 1").performClick()
            await { model().session != null }
            compose.onNodeWithContentDescription("Phát video thử nghiệm").performClick()
            await { model().session?.status?.seekable == true }
            val first = compose.runOnIdle { requireNotNull(model().session).also { it.seekTo(it.status.duration - 220) } }
            await { model().session?.let { it !== first && it.status.playing } == true }
            compose.onNodeWithText("Les Vampires · Tập 2").assertExists()
            back()
            await { model().session == null }
            compose.onNodeWithText("Băng đảng bóng đêm").assertExists()
        } finally {
            runBlocking { if (saved == null) dao.clearHistory("vampires") else dao.save(saved) }
        }
    }

    @Test
    fun fullscreenBackAndBackgroundKeepOnePlayerAndRestorePortrait() = withTestSettings {
        val player = openPlayingVideo()
        compose.onNodeWithContentDescription("Tạm dừng").performClick()
        compose.runOnIdle {
            player.seekTo(24_000)
            player.setSpeed(1.25f)
            player.chooseTrack(C.TRACK_TYPE_AUDIO, player.tracks(C.TRACK_TYPE_AUDIO).last())
            player.chooseTrack(C.TRACK_TYPE_TEXT, player.tracks(C.TRACK_TYPE_TEXT).first())
        }
        await { player.status.speed == 1.25f && player.tracks(C.TRACK_TYPE_TEXT).first().selected }
        val audioLabel = compose.runOnIdle { player.tracks(C.TRACK_TYPE_AUDIO).single { it.selected }.label }
        val caption = compose.runOnIdle { player.tracks(C.TRACK_TYPE_TEXT).single { it.selected }.label }
        val media = compose.runOnIdle { player.engine?.currentMediaItem }
        val normalBars = compose.runOnIdle { barVisibility() }
        repeat(3) {
            compose.onNodeWithContentDescription("Toàn màn hình").performClick()
            await { landscape() && player.fullscreen }
            compose.runOnIdle {
                assertSame(player, model().session)
                assertEquals(media, player.engine?.currentMediaItem)
                assertEquals(24_000, player.position, 500L)
                assertEquals(1.25f, player.status.speed, .001f)
                assertFalse(player.status.requestedPlay)
                assertEquals(audioLabel, player.tracks(C.TRACK_TYPE_AUDIO).single { it.selected }.label)
                assertEquals(caption, player.tracks(C.TRACK_TYPE_TEXT).single { it.selected }.label)
            }
            if (it == 0) compose.onNodeWithContentDescription("Thoát toàn màn hình").performClick() else back()
            await { !landscape() && !player.fullscreen }
            await { barVisibility() == normalBars }
        }
        compose.onNodeWithContentDescription("Phát").performClick()
        await { player.status.playing }
        val before = compose.runOnIdle { player.position }
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        await { player.status.playing && player.position >= before }
        compose.runOnIdle { assertSame(player, model().session) }
        back()
        await { model().session == null && !landscape() && barVisibility() == normalBars }
        compose.onNodeWithText("Thư viện").performClick()
        await { !landscape() }
        compose.onNodeWithText("Cài đặt").performClick()
        await { !landscape() }
        compose.onNodeWithText("Trang chủ").performClick()
        await { !landscape() }
    }

    @Test
    fun gesturesSeparateAxesAndRespectSliderAndLock() = withTestSettings {
        val audio = compose.activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val stream = AudioManager.STREAM_MUSIC
        val initialVolume = audio.getStreamVolume(stream)
        val initialBrightness = compose.runOnIdle { compose.activity.window.attributes.screenBrightness }
        try {
            val player = openPlayingVideo()
            compose.onNodeWithContentDescription("Tạm dừng").performClick()
            compose.runOnIdle { player.seekTo(10_000) }
            val surface = compose.onNodeWithContentDescription("Ẩn điều khiển")
            surface.performTouchInput { swipe(Offset(center.x * .48f, center.y * 1.35f),
                Offset(center.x * .48f, center.y * .65f), durationMillis = 300) }
            await { compose.activity.window.attributes.screenBrightness > 0f }
            val raisedBrightness = compose.runOnIdle {
                assertEquals(10_000, player.position, 400L)
                compose.activity.window.attributes.screenBrightness
            }
            surface.performTouchInput { swipe(Offset(center.x * .48f, center.y * .65f),
                Offset(center.x * .48f, center.y * 1.35f), durationMillis = 300) }
            await { compose.activity.window.attributes.screenBrightness < raisedBrightness }
            val brightness = compose.runOnIdle { compose.activity.window.attributes.screenBrightness }
            surface.performTouchInput { swipe(Offset(center.x * .46f, center.y * .62f),
                Offset(center.x * 1.15f, center.y * .62f), durationMillis = 300) }
            await { player.position > 24_000 }
            surface.performTouchInput { swipe(Offset(center.x * 1.15f, center.y * .62f),
                Offset(center.x * .46f, center.y * .62f), durationMillis = 300) }
            await { kotlin.math.abs(player.position - 10_000) < 800 }
            compose.runOnIdle {
                assertEquals(brightness, compose.activity.window.attributes.screenBrightness, .01f)
                assertEquals(initialVolume, audio.getStreamVolume(stream))
            }
            surface.performTouchInput {
                val upper = Offset(center.x * 1.55f, center.y * .6f)
                val lower = Offset(center.x * 1.55f, center.y * 1.54f)
                if (initialVolume == 0) swipe(lower, upper, durationMillis = 400)
                else swipe(upper, lower, durationMillis = 400)
            }
            await { audio.getStreamVolume(stream) != initialVolume }
            val changedVolume = audio.getStreamVolume(stream)
            surface.performTouchInput {
                val upper = Offset(center.x * 1.55f, center.y * .6f)
                val lower = Offset(center.x * 1.55f, center.y * 1.54f)
                if (initialVolume == 0) swipe(upper, lower, durationMillis = 400)
                else swipe(lower, upper, durationMillis = 400)
            }
            await { if (initialVolume == 0) audio.getStreamVolume(stream) < changedVolume
                else audio.getStreamVolume(stream) > changedVolume }
            val position = compose.runOnIdle { player.position }
            surface.performTouchInput {
                val right = Offset(center.x * 1.52f, center.y * .52f)
                doubleClick(right)
                advanceEventTime(120)
                doubleClick(right)
            }
            await { player.position >= position + 19_000 }
            surface.performTouchInput {
                val left = Offset(center.x * .45f, center.y * .52f)
                doubleClick(left)
                advanceEventTime(120)
                doubleClick(left)
            }
            await { kotlin.math.abs(player.position - position) < 800 }
            surface.performTouchInput {
                down(0, Offset(center.x * .76f, center.y * .58f))
                down(1, Offset(center.x * 1.24f, center.y * .58f))
                updatePointerTo(0, Offset(center.x * .56f, center.y * .58f))
                updatePointerTo(1, Offset(center.x * 1.44f, center.y * .58f))
                move()
                up(1)
                up(0)
            }
            await { player.fill }
            compose.onNodeWithContentDescription("Thanh tua video").performTouchInput {
                swipe(Offset(center.x * .6f, center.y), Offset(center.x * 1.55f, center.y))
            }
            await { player.position > 45_000 }
            compose.onNodeWithContentDescription("Khóa điều khiển").performClick()
            await { player.locked }
            compose.onNodeWithContentDescription("Ẩn điều khiển").assertDoesNotExist()
            compose.onNodeWithContentDescription("Mở khóa điều khiển").performClick()
            await { !player.locked && player.controls }
            surface.performTouchInput { click(Offset(center.x, center.y * .60f)) }
            await { !player.controls }
            compose.onNodeWithContentDescription("Hiện điều khiển").performTouchInput { click(Offset(center.x, center.y * .60f)) }
            await { player.controls }
            back()
            await { model().session == null && compose.activity.window.attributes.screenBrightness == initialBrightness }
        } finally {
            audio.setStreamVolume(stream, initialVolume, 0)
        }
    }

    private fun openPlayingVideo(): PlaybackSession {
        compose.waitUntil(12_000) {
            compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Phát").fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("Bỏ qua").performClick()
        }
        compose.waitUntil(10_000) { compose.onAllNodesWithText("Phát").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Phát").performClick()
        await { model().session != null }
        compose.onNodeWithContentDescription("Phát video thử nghiệm").performClick()
        await { model().session?.status?.let { it.playing && it.seekable } == true }
        return compose.runOnIdle { requireNotNull(model().session) }
    }

    private fun model(): PlayerModel = ViewModelProvider(compose.activity)[PlayerModel::class.java]
    private fun landscape() = compose.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    private fun barVisibility(): Pair<Boolean, Boolean> {
        val insets = ViewCompat.getRootWindowInsets(compose.activity.window.decorView)
        return (insets?.isVisible(WindowInsetsCompat.Type.statusBars()) == true) to
            (insets?.isVisible(WindowInsetsCompat.Type.navigationBars()) == true)
    }

    private fun await(condition: () -> Boolean) {
        compose.waitUntil(12_000) { compose.runOnUiThread(condition) }
    }

    private fun back() = compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

    private fun withTestSettings(test: () -> Unit) {
        val store = AppearanceStore(compose.activity)
        val previous = runBlocking { store.preferences.first().player }
        try {
            runBlocking { store.updatePlayer { PlayerSettings(autoHide = false, haptic = false) } }
            test()
        } finally {
            runBlocking { store.updatePlayer { previous } }
        }
    }

    private fun assertEquals(expected: Long, actual: Long, tolerance: Long) {
        assertTrue("Expected $expected ± $tolerance ms, got $actual", kotlin.math.abs(expected - actual) <= tolerance)
    }
}
