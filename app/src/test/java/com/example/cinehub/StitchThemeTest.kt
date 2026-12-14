package com.example.cinehub

import androidx.compose.ui.graphics.Color
import com.example.cinehub.stitch.AccentTone
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.ThemeMode
import com.example.cinehub.stitch.contrastRatio
import com.example.cinehub.stitch.paletteFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StitchThemeTest {
    @Test fun darkLuxuryGoldKeepsWarmAccentAcrossComponents() {
        val palette = paletteFor(ThemeMode.Dark, AccentTone.Gold)
        val purple = paletteFor(ThemeMode.Dark, AccentTone.Purple)
        val selectionColors = listOf(palette.accent, palette.accentFill, palette.navSelectionFill,
            palette.navSelectionBorder, palette.navSelectionInk)
        assertTrue(selectionColors.all { it.red > it.blue })
        assertTrue(listOf(purple.accent, purple.accentFill, purple.navSelectionInk).all { it.blue > it.red })
    }

    @Test fun defaultDarkThemeUsesTheMochyNeutralPalette() {
        val defaults = Appearance()
        val palette = paletteFor(defaults.theme, defaults.accent)
        assertEquals(AccentTone.Silver, defaults.accent)
        assertEquals(Color.Black, palette.surfaces.background)
        assertEquals(Color(0xFF1C1C1E), palette.surfaces.surface)
        assertEquals(Color(0xFF333338), palette.surfaces.elevated)
        assertEquals(Color(0xFFE0E0E0), palette.accentFill)
    }

    @Test fun allThemeAndAccentTextPairsMeetAA() {
        for (mode in ThemeMode.entries) for (tone in AccentTone.entries) for (systemDark in listOf(true, false)) {
            val palette = paletteFor(mode, tone, systemDark)
            val surfaces = palette.surfaces
            val backgrounds = listOf(surfaces.background, surfaces.secondary, surfaces.surface, surfaces.elevated)
            val foregrounds = listOf(surfaces.primaryText, surfaces.secondaryText, palette.accent, palette.mutedText)
            for (background in backgrounds) for (foreground in foregrounds) {
                assertTrue("$mode / $tone: $foreground on $background", contrastRatio(foreground, background) >= 4.5f)
            }
            assertTrue("$mode / $tone: button", contrastRatio(palette.onAccent, palette.accentFill) >= 4.5f)
        }
    }

    @Test fun usesSystemLightAndDarkAndKeepsAmoledBlack() {
        assertEquals(ThemeMode.Light, paletteFor(ThemeMode.System, AccentTone.Gold, systemDark = false).mode)
        assertEquals(ThemeMode.Dark, paletteFor(ThemeMode.System, AccentTone.Gold, systemDark = true).mode)
        assertEquals(Color.Black, paletteFor(ThemeMode.Amoled, AccentTone.Gold).surfaces.background)
        assertEquals(Color(0xFF0B1220), paletteFor(ThemeMode.Midnight, AccentTone.Gold).surfaces.background)
    }

    @Test fun selectedBottomTabRemainsReadableOnTheCapsuleAndTheBar() {
        for (mode in ThemeMode.entries) for (tone in AccentTone.entries) for (systemDark in listOf(true, false)) {
            val palette = paletteFor(mode, tone, systemDark)
            val context = "$mode / $tone / systemDark=$systemDark"
            assertTrue("$context: selected label on capsule",
                contrastRatio(palette.navSelectionInk, palette.navSelectionFill) >= 4.5f)
            for (background in listOf(palette.surfaces.secondary, palette.surfaces.elevated)) {
                assertTrue("$context: selected label during motion", contrastRatio(palette.navSelectionInk, background) >= 4.5f)
                assertTrue("$context: capsule border on bar", contrastRatio(palette.navSelectionBorder, background) >= 3f)
            }
        }
    }

    @Test fun bottomTabCapsuleUsesTheThemeAndAccent() {
        for (tone in AccentTone.entries) {
            val fills = ThemeMode.entries.filter { it != ThemeMode.System }
                .map { paletteFor(it, tone).navSelectionFill }
            assertEquals(tone.title, fills.size, fills.toSet().size)
            assertEquals(paletteFor(ThemeMode.Light, tone).navSelectionFill,
                paletteFor(ThemeMode.System, tone, systemDark = false).navSelectionFill)
        }
        val fills = AccentTone.entries.map { paletteFor(ThemeMode.Dark, it).navSelectionFill }
        assertEquals(fills.size, fills.toSet().size)
    }

    @Test fun vietnameseSearchNormalizationKeepsLettersAndSpaces() {
        assertEquals("dem cua nhung xac song", searchKey(" ĐÊM của những xác sống "))
        assertEquals("thanh pho tuong lai", searchKey("Tha\u0300nh phố tương lai"))
    }
}
