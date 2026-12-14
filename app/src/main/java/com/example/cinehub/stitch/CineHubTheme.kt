package com.example.cinehub.stitch

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cinehub.R

@Immutable
internal data class ThemeSurfaces(
    val background: Color,
    val secondary: Color,
    val surface: Color,
    val elevated: Color,
    val border: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
)

private val dark = ThemeSurfaces(
    Color.Black, Color(0xFF0F0F0F), Color(0xFF1C1C1E), Color(0xFF333338),
    Color(0xFF3A3A3E), Color.White, Color(0xFFB0B0B0), Color(0xFF8E8E8E),
)
private val light = ThemeSurfaces(
    Color.White, Color(0xFFE0E0E0), Color.White, Color(0xFFF0F0F0),
    Color(0xFFCCCCCC), Color.Black, Color(0xFF333333), Color(0xFF666666),
)
private val amoled = dark.copy(
    background = Color.Black, secondary = Color(0xFF050505), surface = Color(0xFF101010),
    elevated = Color(0xFF181818), border = Color(0xFF222222),
)
private val midnight = dark.copy(
    background = Color(0xFF0B1220), secondary = Color(0xFF111A2E), surface = Color(0xFF192438),
    elevated = Color(0xFF212F47), border = Color(0xFF2C3D5A),
)

@Immutable
internal data class CinePalette(
    val mode: ThemeMode,
    val surfaces: ThemeSurfaces,
    val swatch: Color,
    val accent: Color,
    val accentFill: Color,
    val onAccent: Color,
    val mutedText: Color,
    val light: Boolean,
    val navSelectionFill: Color,
    val navSelectionBorder: Color,
    val navSelectionInk: Color,
)

internal fun resolveTheme(mode: ThemeMode, systemDark: Boolean): ThemeMode =
    if (mode == ThemeMode.System) {
        if (systemDark) ThemeMode.Dark else ThemeMode.Light
    } else mode

internal fun paletteFor(mode: ThemeMode, tone: AccentTone, systemDark: Boolean = true): CinePalette {
    val resolved = resolveTheme(mode, systemDark)
    val surfaces = when (resolved) {
        ThemeMode.Light -> light
        ThemeMode.Amoled -> amoled
        ThemeMode.Midnight -> midnight
        else -> dark
    }
    val isLight = resolved == ThemeMode.Light
    val raw = Color(if (isLight) tone.light else tone.dark)
    val onAccent = if (isLight) Color.White else dark.background
    // The least forgiving tonal surface gives one readable accent for text across all layers.
    val textBackground = if (isLight) surfaces.secondary else surfaces.elevated
    val contrastEnd = if (isLight) Color.Black else Color.White
    val accent = ensureContrast(raw, textBackground, contrastEnd)
    val accentFill = ensureContrast(raw, onAccent, contrastEnd)
    val navSelectionFill = lerp(surfaces.elevated, accentFill, if (isLight) .16f else .24f)
    return CinePalette(
        resolved, surfaces, raw,
        accent, accentFill, onAccent,
        ensureContrast(surfaces.tertiaryText, textBackground, contrastEnd),
        isLight,
        navSelectionFill,
        ensureContrast(lerp(navSelectionFill, accentFill, .65f), textBackground, contrastEnd, minimum = 3f),
        ensureContrast(accent, navSelectionFill, contrastEnd),
    )
}

internal fun contrastRatio(first: Color, second: Color): Float {
    val firstLum = first.luminance()
    val secondLum = second.luminance()
    return (maxOf(firstLum, secondLum) + .05f) / (minOf(firstLum, secondLum) + .05f)
}

private fun ensureContrast(color: Color, background: Color, end: Color, minimum: Float = 4.5f): Color {
    for (step in 0..20) {
        val candidate = lerp(color, end, step / 20f)
        if (contrastRatio(candidate, background) >= minimum) return candidate
    }
    return end
}

internal object CineSpace {
    val xs = 4.dp
    val small = 8.dp
    val gutter = 12.dp
    val margin = 16.dp
    val large = 24.dp
    val section = 32.dp
    val touch = 48.dp
    val line = 1.dp
    val card = RoundedCornerShape(12.dp)
    val hero = RoundedCornerShape(16.dp)
    val tab = RoundedCornerShape(8.dp)
    val pill = RoundedCornerShape(percent = 50)
}

internal object CineType {
    private val roboto = FontFamily(
        Font(R.font.roboto_400, FontWeight.Normal),
        Font(R.font.roboto_500, FontWeight.Medium),
        Font(R.font.roboto_700, FontWeight.Bold),
    )
    val inter = FontFamily(
        Font(R.font.inter_400, FontWeight.Normal),
        Font(R.font.inter_500, FontWeight.Medium),
        Font(R.font.inter_600, FontWeight.SemiBold),
    )

    val display = type(28, 34, FontWeight.SemiBold, -.02f)
    val headline = type(24, 30, FontWeight.SemiBold, -.015f)
    val section = type(20, 26, FontWeight.Medium, -.01f)
    val title = type(17, 22, FontWeight.Medium)
    val bodyLarge = type(16, 24)
    val body = type(14, 20)
    val bodySmall = type(13, 18)
    val label = type(14, 20, FontWeight.Medium, .01f)
    val labelSmall = type(12, 16, FontWeight.Medium, .02f)
    val micro = type(11, 14, FontWeight.Medium, .03f)
    val wordmark = type(17, 22, FontWeight.SemiBold, .045f)

    private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) =
        TextStyle(fontFamily = roboto, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight,
            letterSpacing = (size * tracking).sp)
}

internal val LocalCinePalette = compositionLocalOf { paletteFor(ThemeMode.Dark, AccentTone.Default) }
internal val LocalAppearance = staticCompositionLocalOf { Appearance() }

@Composable
internal fun posterCorners(): RoundedCornerShape {
    val corners = LocalAppearance.current.posterCorners
    return remember(corners) { RoundedCornerShape(corners.radius.dp) }
}

@Composable
internal fun TextStyle.withInterfaceFont(): TextStyle =
    if (LocalAppearance.current.interfaceFont == InterfaceFont.InterCustom) copy(fontFamily = CineType.inter) else this

@Composable
internal fun CineHubTheme(appearance: Appearance, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val enabled = rememberSystemMotion() && appearance.motion && !appearance.motionOptions.reduced
    val motion = remember(enabled, appearance.motionSpeed) { CineMotion(enabled, appearance.motionSpeed) }
    val target = remember(appearance.theme, appearance.accent, systemDark) {
        paletteFor(appearance.theme, appearance.accent, systemDark)
    }
    val scaledDensity = androidx.compose.runtime.remember(density, appearance.textSize) {
        Density(density.density, density.fontScale * appearance.textSize.factor)
    }
    CompositionLocalProvider(LocalCineMotion provides motion, LocalCineHaptic provides appearance.motionOptions.haptic) {
        val colors = target.surfaces
        // Blend the theme's tonal surfaces in place so no navigation or UI state is recreated.
        val animated = target.copy(
            surfaces = colors.copy(
                background = motionColor(colors.background, "Nền", MotionTime.Slow),
                secondary = motionColor(colors.secondary, "Thanh điều hướng", MotionTime.Slow),
                surface = motionColor(colors.surface, "Bề mặt", MotionTime.Slow),
                elevated = motionColor(colors.elevated, "Bề mặt nổi", MotionTime.Slow),
                border = motionColor(colors.border, "Viền", MotionTime.Normal),
                primaryText = motionColor(colors.primaryText, "Chữ chính", MotionTime.Normal),
                secondaryText = motionColor(colors.secondaryText, "Chữ phụ", MotionTime.Normal),
            ),
            accent = motionColor(target.accent, "Màu nhấn", MotionTime.Normal),
            accentFill = motionColor(target.accentFill, "Nền màu nhấn", MotionTime.Normal),
            onAccent = motionColor(target.onAccent, "Chữ trên màu nhấn", MotionTime.Normal),
            navSelectionFill = motionColor(target.navSelectionFill, "Nền tab đã chọn", MotionTime.Normal),
            navSelectionBorder = motionColor(target.navSelectionBorder, "Viền tab đã chọn", MotionTime.Normal),
            navSelectionInk = motionColor(target.navSelectionInk, "Icon và nhãn tab đã chọn", MotionTime.Normal),
        )
        CompositionLocalProvider(
            LocalCinePalette provides animated,
            LocalAppearance provides appearance,
            LocalDensity provides scaledDensity,
            content = content,
        )
    }
}
