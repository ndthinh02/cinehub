package com.example.cinehub

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cinehub.stitch.AppearanceStore
import com.example.cinehub.stitch.AccentTone
import com.example.cinehub.stitch.ThemeMode
import com.example.cinehub.stitch.paletteFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlobalMotionTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeChromeFollowsDragAndTabReselectionReturnsToStart() {
        val store = AppearanceStore(compose.activity)
        val previous = runBlocking { store.preferences.first().appearance }
        try {
            runBlocking { store.update { it.copy(theme = ThemeMode.Dark, motion = true, autoBanner = false) } }
            compose.waitUntil(12_000) { present("Bỏ qua") || present("Thành phố tương lai") }
            if (present("Bỏ qua")) compose.onNodeWithText("Bỏ qua").performClick()
            compose.waitUntil(12_000) { present("Thành phố tương lai") }
            val header = compose.onNodeWithTag("cine-home-header")
            val banner = compose.onNodeWithTag("cine-home-hero")
            val hero = compose.onNodeWithText("Thành phố tương lai")
            val atRest = header.getUnclippedBoundsInRoot().top
            val bannerAtRest = banner.getUnclippedBoundsInRoot().top
            val heroAtRest = hero.getUnclippedBoundsInRoot().top
            val screen = compose.onRoot()
            val expandedInk = headerInk()

            screen.performTouchInput {
                down(Offset(center.x, center.y * .52f))
                moveBy(Offset(0f, -140.dp.toPx()), delayMillis = 300)
            }
            try {
                val partialTop = banner.getUnclippedBoundsInRoot().top
                val partialInk = headerInk()
                assertTrue(partialTop < bannerAtRest - 48.dp)
                assertNotEquals(expandedInk, partialInk)
                assertEquals(atRest, header.getUnclippedBoundsInRoot().top)
                compose.mainClock.advanceTimeBy(650)
                assertEquals(partialTop, banner.getUnclippedBoundsInRoot().top)
                assertEquals(partialInk, headerInk())
                screen.performTouchInput { moveBy(Offset(0f, 85.dp.toPx()), delayMillis = 300) }
                assertTrue(banner.getUnclippedBoundsInRoot().top > partialTop + 48.dp)
            } finally {
                screen.performTouchInput { up() }
            }
            screen.performTouchInput {
                swipe(Offset(center.x, center.y * 1.71f), Offset(center.x, center.y * .27f), durationMillis = 700)
                swipe(Offset(center.x, center.y * 1.35f), Offset(center.x, center.y * .64f), durationMillis = 520)
            }
            assertEquals(atRest, header.getUnclippedBoundsInRoot().top)
            val darkBackground = paletteFor(ThemeMode.Dark, previous.accent).surfaces.background
            assertEquals(darkBackground, headerInk())
            compose.onNode(hasText("Tìm kiếm") and hasAnyAncestor(hasTestTag("cine-bottom-navigation"))).performClick()
            val homeTab = compose.onNode(hasText("Trang chủ") and hasAnyAncestor(hasTestTag("cine-bottom-navigation")))
            homeTab.performClick()
            assertEquals(darkBackground, headerInk())
            homeTab.performClick()
            header.assertIsDisplayed()
            hero.assertIsDisplayed()
            assertTrue(kotlin.math.abs((hero.getUnclippedBoundsInRoot().top - heroAtRest).value) < 3f)

            runBlocking { store.update { it.copy(motion = false) } }
            screen.performTouchInput {
                swipe(Offset(center.x, center.y * 1.51f), Offset(center.x, center.y * .62f), durationMillis = 450)
            }
            header.assertIsDisplayed()
        } finally {
            runBlocking { store.update { previous } }
        }
    }

    private fun headerInk(): Color {
        val image = compose.onNodeWithTag("cine-home-header").captureToImage().toPixelMap()
        return image[image.width / 2, image.height / 2]
    }

    @Test
    fun homeHeroKeepsItsSizeWhenThemeChanges() {
        val store = AppearanceStore(compose.activity)
        val previous = runBlocking { store.preferences.first().appearance }
        try {
            runBlocking { store.update { it.copy(theme = ThemeMode.Dark, autoBanner = false) } }
            compose.waitUntil(12_000) { present("Bỏ qua") || present("Thành phố tương lai") }
            if (present("Bỏ qua")) compose.onNodeWithText("Bỏ qua").performClick()
            val hero = compose.onNodeWithTag("cine-home-hero")
            compose.waitUntil(12_000) { present("Thành phố tương lai") }
            val darkBounds = hero.getUnclippedBoundsInRoot()
            val header = compose.onNodeWithTag("cine-home-header").getUnclippedBoundsInRoot()
            val navigation = compose.onNodeWithTag("cine-bottom-navigation").getUnclippedBoundsInRoot()
            assertEquals(header.left, darkBounds.left)
            assertEquals(header.right, darkBounds.right)
            assertEquals(header.top, darkBounds.top)
            val heroFraction = (darkBounds.bottom - darkBounds.top).value / (navigation.top - darkBounds.top).value
            assertTrue("Hero fraction: $heroFraction", heroFraction in .64f..0.76f)
            val playButton = compose.onNodeWithText("Phát")
            playButton.assertIsDisplayed()
            assertTrue(playButton.getUnclippedBoundsInRoot().bottom < navigation.top)
            for (theme in listOf(ThemeMode.Light, ThemeMode.Midnight)) {
                runBlocking { store.update { it.copy(theme = theme) } }
                val expected = paletteFor(theme, previous.accent).surfaces.secondary
                compose.waitUntil(12_000) {
                    val bar = compose.onNodeWithTag("cine-bottom-navigation").captureToImage().toPixelMap()
                    bar[1, bar.height - 1] == expected
                }
                assertEquals(theme.title, darkBounds, hero.getUnclippedBoundsInRoot())
            }
        } finally {
            runBlocking { store.update { previous } }
        }
    }

    @Test
    fun bottomIndicatorRendersBetweenTabCenters() {
        val store = AppearanceStore(compose.activity)
        val previous = runBlocking { store.preferences.first().appearance }
        try {
            runBlocking { store.update { it.copy(theme = ThemeMode.Dark, accent = AccentTone.Gold, motion = true, autoBanner = false) } }
            compose.waitUntil(12_000) { present("Bỏ qua") || present("Thành phố tương lai") }
            if (present("Bỏ qua")) compose.onNodeWithText("Bỏ qua").performClick()
            compose.waitUntil(12_000) { present("Thành phố tương lai") }
            compose.waitUntil(12_000) { !indicatorCenter().isNaN() }
            val home = indicatorCenter()
            compose.mainClock.autoAdvance = false
            compose.onNode(hasText("Tìm kiếm") and hasAnyAncestor(hasTestTag("cine-bottom-navigation"))).performClick()
            val during = listOf(64L, 80L, 96L).map { elapsed ->
                compose.mainClock.advanceTimeBy(elapsed)
                indicatorCenter()
            }
            compose.mainClock.advanceTimeBy(600)
            val search = indicatorCenter()
            assertTrue("Indicator positions $home → $during → $search", during.any { it > home + 5 && it < search - 5 })
        } finally {
            compose.mainClock.autoAdvance = true
            runBlocking { store.update { previous } }
        }
    }

    private fun indicatorCenter(): Double {
        val image = compose.onNodeWithTag("cine-bottom-navigation").captureToImage().toPixelMap()
        // Sample through the plate body. Its top edge includes an antialiased stroke.
        val y = image.height / 2
        val fill = paletteFor(ThemeMode.Dark, AccentTone.Gold).navSelectionFill
        val pixels = (0 until image.width).filter { x ->
            val pixel = image[x, y]
            kotlin.math.abs(pixel.red - fill.red) <= 2 / 255f &&
                kotlin.math.abs(pixel.green - fill.green) <= 2 / 255f &&
                kotlin.math.abs(pixel.blue - fill.blue) <= 2 / 255f
        }
        return pixels.average()
    }

    private fun present(text: String) = compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
}
