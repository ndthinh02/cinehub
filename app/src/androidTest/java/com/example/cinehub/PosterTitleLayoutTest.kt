package com.example.cinehub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.CineHubTheme
import com.example.cinehub.stitch.TextSize
import com.example.cinehub.stitch.ThemeMode
import com.example.cinehub.stitch.Title
import com.example.cinehub.stitch.TitleGrid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PosterTitleLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun longVietnameseTitleWrapsInCompactGridWithLargeText() {
        val name = "Kỳ nghỉ mãi mãi về sau: Điều ước tại Disney World thành hiện thực"
        val genres = "Tình cảm, Hài hước, Khoa học viễn tưởng"
        val title = Title("long-title", name, name, 2026, genres, "", "", 85, emptyList(), 0, 0)
        compose.setContent {
            CineHubTheme(Appearance(theme = ThemeMode.Midnight, textSize = TextSize.Large, motion = false)) {
                Box(Modifier.width(320.dp)) {
                    TitleGrid(listOf(title), 3, open = { _, _ -> })
                }
            }
        }

        for (text in listOf(name, "2026", genres)) {
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(text, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            assertFalse(
                "$text: bounds=${layout.size}, paragraph=${layout.multiParagraph.width}x${layout.multiParagraph.height}",
                layout.hasVisualOverflow,
            )
            assertTrue((0 until layout.lineCount).none(layout::isLineEllipsized))
            if (text == name) assertTrue(layout.lineCount > 2)
            if (text == "2026") {
                assertEquals(1, layout.lineCount)
                assertEquals(text.length, layout.getLineEnd(0, visibleEnd = true))
            }
        }
    }
}
