package com.example.cinehub.ui.design

import android.provider.Settings
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cinehub.Look
import com.example.cinehub.Mode
import com.example.cinehub.R

internal object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val edge = 20.dp
    val xl = 24.dp
    val section = 32.dp
    val touch = 48.dp
}

internal object Cuts {
    val control = RoundedCornerShape(10.dp)
    val poster = RoundedCornerShape(14.dp)
    val panel = RoundedCornerShape(18.dp)
    val frame = RoundedCornerShape(26.dp)
}

internal data class CineColors(
    val primary: Color, val onPrimary: Color, val primaryContainer: Color, val onPrimaryContainer: Color,
    val background: Color, val onBackground: Color, val surface: Color, val onSurface: Color,
    val surfaceVariant: Color, val onSurfaceVariant: Color, val outline: Color, val outlineVariant: Color,
    val surfaceContainer: Color, val surfaceContainerHigh: Color,
)

private val darkColors = CineColors(
    primary = Color(0xFFF0B583), onPrimary = Color(0xFF26160E), primaryContainer = Color(0xFF3D2C32),
    onPrimaryContainer = Color(0xFFFFDBC2), background = Color(0xFF100F16), onBackground = Color(0xFFF8F0E7),
    surface = Color(0xFF1C1A25), onSurface = Color(0xFFF8F0E7), surfaceVariant = Color(0xFF262332),
    onSurfaceVariant = Color(0xFFC2BACB), outline = Color(0xFF797183), outlineVariant = Color(0xFF3A3444),
    surfaceContainer = Color(0xFF211E2B), surfaceContainerHigh = Color(0xFF2B2737),
)
private val lightColors = CineColors(
    primary = Color(0xFF84471D), onPrimary = Color.White, primaryContainer = Color(0xFFF6DECC),
    onPrimaryContainer = Color(0xFF402113), background = Color(0xFFFBF5EA), onBackground = Color(0xFF231E26),
    surface = Color(0xFFF0E8DC), onSurface = Color(0xFF231E26), surfaceVariant = Color(0xFFE9DFD8),
    onSurfaceVariant = Color(0xFF5F5563), outline = Color(0xFF857783), outlineVariant = Color(0xFFD2C3C5),
    surfaceContainer = Color(0xFFEFE6DA), surfaceContainerHigh = Color(0xFFE9DBD1),
)

private val bodyFont = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
)
internal object CineType {
    val displaySmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 38.sp, lineHeight = 42.sp, letterSpacing = (-.6).sp)
    val headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 32.sp, lineHeight = 38.sp)
    val titleLarge = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp)
    val titleMedium = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp)
    val titleSmall = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp)
    val bodyMedium = TextStyle(fontFamily = bodyFont, fontSize = 14.sp, lineHeight = 22.sp)
    val labelLarge = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp)
    val labelMedium = TextStyle(fontFamily = bodyFont, fontSize = 11.sp, lineHeight = 16.sp)
    val labelSmall = TextStyle(fontFamily = bodyFont, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, lineHeight = 14.sp)
}

internal data class Motion(val speed: Float, val reduced: Boolean) {
    fun ms(base: Int) = if (reduced) 0 else (base / speed).toInt()
    fun <T> ease(base: Int = 240): FiniteAnimationSpec<T> = tween(ms(base))
    fun <T> settle(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(.82f, Spring.StiffnessMediumLow * speed * speed)
}

internal val LocalCineColors = staticCompositionLocalOf { darkColors }
internal val LocalCineInk = compositionLocalOf { darkColors.onBackground }
internal val LocalCineMotion = staticCompositionLocalOf { Motion(1f, false) }
internal val LocalLook = staticCompositionLocalOf { Look() }

@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalShared = compositionLocalOf<SharedTransitionScope?> { null }
internal val LocalTransition = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.artMorph(key: String?): Modifier {
    val shared = LocalShared.current ?: return this
    val target = LocalTransition.current ?: return this
    val motion = LocalCineMotion.current
    if (key == null || motion.reduced) return this
    return with(shared) {
        sharedBounds(
            rememberSharedContentState(key), target,
            boundsTransform = BoundsTransform { _, _ -> motion.settle<Rect>() },
            enter = androidx.compose.animation.fadeIn(motion.ease()),
            exit = androidx.compose.animation.fadeOut(motion.ease()),
            clipInOverlayDuringTransition = OverlayClip(Cuts.poster),
        )
    }
}

@Composable
internal fun CineTheme(look: Look, accent: Long? = null, content: @Composable () -> Unit) {
    val dark = when (look.mode) {
        Mode.Dark -> true
        Mode.Light -> false
        Mode.System -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    val systemMotion = if (view.isInEditMode) 1f else Settings.Global.getFloat(
        view.context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
    )
    val motion = Motion(look.motion.coerceIn(.5f, 1.5f), look.reduced || systemMotion == 0f)
    val artwork = accent?.takeIf { look.adaptive }?.let { Color(it) }
    val primary by animateColorAsState(
        if (artwork == null) Color(if (dark) look.accent.dark else look.accent.light)
        else if (dark) artwork else lerp(artwork, Color(0xFF231820), .6f),
        motion.ease(380), label = "Màu nhận diện",
    )
    val colors = (if (dark) darkColors else lightColors).copy(primary = primary)
    CompositionLocalProvider(
        LocalCineColors provides colors,
        LocalCineInk provides colors.onBackground,
        LocalCineMotion provides motion,
        LocalLook provides look,
        content = content,
    )
}

