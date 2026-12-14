package com.example.cinehub

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.CineHubTheme
import com.example.cinehub.stitch.OnboardingScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun pagingAndStartReachTheGuestEntry() {
        var completions = 0
        compose.setContent {
            CineHubTheme(Appearance(motion = false)) {
                OnboardingScreen(null) { completions++ }
            }
        }

        compose.onNodeWithText("Điện ảnh, Tinh tế.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Trang 2").performClick().assertIsSelected()
        compose.onNodeWithText("Tuyển chọn cho người sành phim.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Trang 3").performClick().assertIsSelected()
        compose.onNodeWithText("Giao diện theo sở thích.").assertIsDisplayed()
        compose.onNodeWithText("Bắt đầu xem").performClick()
        compose.runOnIdle { assertEquals(1, completions) }
    }

    @Test
    fun skipIsAvailableOnTheFirstPage() {
        var completions = 0
        compose.setContent {
            CineHubTheme(Appearance()) {
                OnboardingScreen(null) { completions++ }
            }
        }

        compose.onNodeWithText("Bỏ qua").performClick()
        compose.runOnIdle { assertEquals(1, completions) }
    }
}
