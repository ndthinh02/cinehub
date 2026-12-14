package com.example.cinehub

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.AppearanceStore
import com.example.cinehub.stitch.BlurStrength
import com.example.cinehub.stitch.InterfaceFont
import com.example.cinehub.stitch.InterfaceLanguage
import com.example.cinehub.stitch.LibraryStyle
import com.example.cinehub.stitch.MotionSpeed
import com.example.cinehub.stitch.PlayerSettings
import com.example.cinehub.stitch.PlayerStyle
import com.example.cinehub.stitch.PosterCorners
import com.example.cinehub.stitch.PosterDensity
import com.example.cinehub.stitch.TextSize
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsRoundTripTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun profileCardEditsNameAndExposesPhotoPicker() {
        val store = AppearanceStore(compose.activity)
        val previous = runBlocking { store.preferences.first().appearance }
        try {
            runBlocking { store.update { it.copy(localDisplayName = "", language = InterfaceLanguage.Vietnamese) } }
            compose.waitUntil(12_000) { compose.onAllNodesWithText("Cài đặt").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty() }
            if (compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithText("Bỏ qua").performClick()
            compose.onNodeWithText("Cài đặt").performClick()
            compose.onNodeWithTag("settings-list").performScrollToNode(hasText("Hồ sơ và thống kê"))
            compose.onNodeWithText("Hồ sơ và thống kê").performClick()
            val profile = compose.onNodeWithTag("local-profile")
            val card = compose.onNodeWithTag("profile-membership")
            card.performTouchInput { swipeRight(startX = width * .25f, endX = width * .7f) }
            card.assertIsDisplayed().performClick()
            val fullProfile = compose.onNodeWithTag("profile-detail")
            fullProfile.assertIsDisplayed()
            compose.onNodeWithTag("cine-bottom-navigation").assertIsDisplayed()
            compose.onNodeWithText("Chỉnh sửa hồ sơ").performClick()
            compose.onNodeWithTag("cine-bottom-sheet").assertIsDisplayed()
            compose.onNodeWithText("Chọn ảnh").assertIsDisplayed()
            compose.onNode(hasSetTextAction()).performTextReplacement("Điện ảnh Việt")
            compose.onNodeWithText("Lưu hồ sơ").performClick()
            compose.waitUntil(8_000) { runBlocking { store.preferences.first().appearance.localDisplayName } == "Điện ảnh Việt" }
            compose.onNodeWithTag("profile-detail-hero").performTouchInput { swipeDown(durationMillis = 525) }
            profile.assertIsDisplayed()
            card.performClick()
            fullProfile.assertIsDisplayed()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            profile.assertIsDisplayed()
            compose.onNodeWithText("Mở cài đặt").assertDoesNotExist()
        } finally {
            runBlocking { store.update { previous } }
        }
    }

    @Test
    fun profilesAndCustomizationRoundTripWithoutResettingExistingAppearance() {
        val store = AppearanceStore(compose.activity)
        val previous = runBlocking { store.preferences.first() }
        try {
            val expected = previous.appearance.copy(interfaceFont = InterfaceFont.InterCustom,
                posterCorners = PosterCorners.Soft, motionSpeed = MotionSpeed.Quarter,
                blurStrength = BlurStrength.High, heroBlur = false, denseNavigationTint = true,
                localDisplayName = "Điện ảnh Việt", localAvatarUri = "content://com.example.cinehub.test/avatar",
                language = InterfaceLanguage.English, libraryStyle = LibraryStyle.Cinematic)
            runBlocking {
                store.update { expected }
                store.updatePlayer { it.copy(style = PlayerStyle.Minimal) }
                val reloaded = AppearanceStore(compose.activity).preferences.first()
                assertEquals(expected, reloaded.appearance)
                assertEquals(previous.player.copy(style = PlayerStyle.Minimal), reloaded.player)
            }
        } finally {
            runBlocking { store.update { previous.appearance }; store.updatePlayer { previous.player } }
        }
    }

    @Test
    fun languageSelectionUpdatesSettingsAndSearchLabels() {
        val store = AppearanceStore(compose.activity)
        val previous = runBlocking { store.preferences.first().appearance }
        try {
            runBlocking { store.update { it.copy(language = InterfaceLanguage.Vietnamese) } }
            compose.waitUntil(12_000) { compose.onAllNodesWithText("Cài đặt").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty() }
            if (compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithText("Bỏ qua").performClick()
            compose.onNodeWithText("Cài đặt").performClick()
            compose.onNodeWithTag("settings-list").performScrollToNode(hasText("Ngôn ngữ"))
            compose.onNodeWithText("Ngôn ngữ").performSemanticsAction(SemanticsActions.OnClick)
            compose.onNodeWithText("English").performClick()
            compose.waitUntil(8_000) { runBlocking { store.preferences.first().appearance.language } == InterfaceLanguage.English }
            compose.onNodeWithText("App language").assertIsDisplayed()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.onNode(hasSetTextAction()).performTextReplacement("network")
            compose.onNodeWithText("Network and data").assertIsDisplayed()
        } finally {
            runBlocking { store.update { previous } }
        }
    }

    @Test
    fun videoAppearanceAndPrivacySettingsPersistAndReset() {
        val store = AppearanceStore(compose.activity)
        val previous = runBlocking { store.preferences.first() }
        fun click(list: String, label: String) {
            compose.onNodeWithTag(list).performScrollToNode(hasText(label))
            // Route tiles may be visible behind floating chrome while a scroll is settling.
            if (list == "settings-list") compose.onNodeWithText(label).performSemanticsAction(SemanticsActions.OnClick)
            else compose.onNodeWithText(label).performClick()
        }
        fun expectPlayer(expected: PlayerSettings) = compose.waitUntil(8_000) {
            runBlocking { store.preferences.first().player } == expected
        }
        fun back() = compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
        try {
            runBlocking { store.update { Appearance() }; store.updatePlayer { PlayerSettings() } }
            compose.waitUntil(12_000) { compose.onAllNodesWithText("Cài đặt").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty() }
            if (compose.onAllNodesWithText("Bỏ qua").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithText("Bỏ qua").performClick()
            compose.onNodeWithText("Cài đặt").performClick()
            click("settings-list", "Trình phát video")
            val player = "player-settings-list"
            listOf("Điều chỉnh độ sáng", "Điều chỉnh âm lượng", "Vuốt ngang để tua", "Chạm hai lần để tua",
                "Chụm hai ngón tay", "15 giây", "1,5×", "Tự động phát tập tiếp theo",
                "Tự động ẩn điều khiển", "Giảm chuyển động", "Phản hồi xúc giác").forEach { click(player, it) }
            back()
            click("settings-list", "Phụ đề")
            click("caption_settings-list", "Bật phụ đề mặc định")
            compose.onNodeWithText("Giới hạn chất lượng phát").assertDoesNotExist()
            back()
            click("settings-list", "Mạng và dữ liệu")
            click("network_settings-list", "480p")
            compose.onNodeWithText("Bật phụ đề mặc định").assertDoesNotExist()
            back()
            click("settings-list", "Quyền riêng tư")
            click("privacy_settings-list", "Xem riêng tư")
            back()
            expectPlayer(PlayerSettings(brightness = false, volume = false, swipeSeek = false, doubleTap = false,
                pinch = false, seekSeconds = 15, defaultSpeed = 1.5f, maxHeight = 480, autoNext = true, captions = false,
                autoHide = false, reduceMotion = true, haptic = false, privatePlayback = true))
            click("settings-list", "Trình phát video")
            click(player, "Khôi phục cài đặt mặc định")
            expectPlayer(PlayerSettings(captions = false, maxHeight = 480, privatePlayback = true))
            back()
            click("settings-list", "Lưu trữ")
            click("local_data-list", "Xóa cache ảnh và danh mục")
            compose.waitUntil(8_000) { compose.onAllNodesWithText("Đã xóa bộ nhớ đệm.").fetchSemanticsNodes().isNotEmpty() }
            back()
            click("settings-list", "Sao lưu và khôi phục")
            compose.onNodeWithText("Sao lưu thư viện").assertIsDisplayed()
            compose.onNodeWithText("Xem riêng tư").assertDoesNotExist()
            back()
            click("settings-list", "Giao diện và cá nhân hóa")
            val appearance = "appearance-settings-list"
            click(appearance, "Nhỏ")
            click(appearance, "Thu gọn")
            click(appearance, "Tự động chuyển banner")
            click(appearance, "Hiệu ứng chuyển động")
            compose.waitUntil(8_000) { runBlocking { store.preferences.first().appearance } ==
                Appearance(textSize = TextSize.Small, density = PosterDensity.Compact, motion = false, autoBanner = true) }
            click(appearance, "Khôi phục giao diện mặc định")
            compose.waitUntil(8_000) { runBlocking { store.preferences.first().appearance } == Appearance() }
            assertEquals(Appearance(), runBlocking { store.preferences.first().appearance })
        } finally {
            runBlocking { store.update { previous.appearance }; store.updatePlayer { previous.player } }
        }
    }
}
