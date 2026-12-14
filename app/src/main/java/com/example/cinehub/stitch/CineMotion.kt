package com.example.cinehub.stitch

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.navigation.NavBackStackEntry
import kotlin.math.roundToInt

internal object MotionTime {
    const val Instant = 105
    const val Fast = 200
    const val Tab = 230
    const val Normal = 280
    const val Sheet = 320
    const val BottomSheet = 420
    const val ListEntrance = 290
    const val ListStagger = 56
    const val ProfileShared = 400
    const val ProfileEnter = 220
    const val ProfileExit = 120
    const val ProfileReveal = 350
    const val ProfileStagger = 60
    const val Slow = 350
    const val Shared = 350
    const val Stagger = 34
    const val Favorite = 1050
}

internal data class CineMotion(val enabled: Boolean, val speed: MotionSpeed = MotionSpeed.Calm) {
    fun scaledDuration(millis: Int): Int = (millis / speed.factor).roundToInt()

    fun <T> tweenSpec(duration: Int = MotionTime.Normal, delay: Int = 0): FiniteAnimationSpec<T> =
        if (enabled) tween(scaledDuration(duration), delayMillis = scaledDuration(delay), easing = FastOutSlowInEasing) else snap()

    fun <T> settle(): FiniteAnimationSpec<T> = if (enabled) {
        spring(dampingRatio = .92f, stiffness = Spring.StiffnessMedium * speed.factor * speed.factor)
    } else snap()

    fun indicatorSpring(leadingEdge: Boolean = false): FiniteAnimationSpec<Float> = if (enabled) {
        val base = if (leadingEdge) Spring.StiffnessMedium else Spring.StiffnessMediumLow
        spring(dampingRatio = .92f, stiffness = base * speed.factor * speed.factor,
            visibilityThreshold = .016f)
    } else snap()

    fun profileSpring(): FiniteAnimationSpec<Offset> =
        if (enabled) spring(dampingRatio = .82f, stiffness = 380f * speed.factor * speed.factor,
            visibilityThreshold = Offset(.002f, .002f)) else snap()

    fun favoriteBurst(): FiniteAnimationSpec<Float> =
        if (enabled) tween(scaledDuration(MotionTime.Favorite), easing = LinearEasing) else snap()

}

internal fun <T> profileTween(duration: Int, delay: Int = 0): FiniteAnimationSpec<T> =
    tween(duration, delayMillis = delay, easing = FastOutSlowInEasing)

private fun profileCrossfade() =
    fadeIn(profileTween(MotionTime.ProfileEnter)) togetherWith fadeOut(profileTween(MotionTime.ProfileExit))

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.cineEnter(motion: CineMotion, back: Boolean): EnterTransition {
    if (!motion.enabled) return EnterTransition.None
    val from = initialState.destination.route
    val to = targetState.destination.route
    if (from.profileTransition(to)) return profileCrossfade().targetContentEnter
    if (from.tabRoute() && to.tabRoute()) return fadeIn(motion.tweenSpec(MotionTime.Tab - 45, delay = 45))
    if (from?.startsWith("preview/") == true || to?.startsWith("preview/") == true) {
        return fadeIn(motion.tweenSpec(MotionTime.Fast))
    }
    if (from.settingsRoute() && to.settingsRoute()) {
        val direction = if (back) -1 else 1
        return slideInHorizontally(motion.tweenSpec()) { it / 4 * direction } + fadeIn(motion.tweenSpec())
    }
    return fadeIn(motion.tweenSpec()) + slideInHorizontally(motion.tweenSpec()) { it / 13 * if (back) -1 else 1 }
}

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.cineExit(motion: CineMotion, back: Boolean): ExitTransition {
    if (!motion.enabled) return ExitTransition.None
    val from = initialState.destination.route
    val to = targetState.destination.route
    if (from.profileTransition(to)) return profileCrossfade().initialContentExit
    if (from.tabRoute() && to.tabRoute()) return fadeOut(motion.tweenSpec(MotionTime.Instant))
    if (from?.startsWith("preview/") == true || to?.startsWith("preview/") == true) {
        return fadeOut(motion.tweenSpec(MotionTime.Fast))
    }
    if (from.settingsRoute() && to.settingsRoute()) {
        val direction = if (back) 1 else -1
        return slideOutHorizontally(motion.tweenSpec()) { it / 4 * direction } + fadeOut(motion.tweenSpec())
    }
    return fadeOut(motion.tweenSpec(MotionTime.Tab)) +
        slideOutHorizontally(motion.tweenSpec()) { it / 13 * if (back) 1 else -1 }
}

private fun String?.tabRoute() = Tab.entries.any { it.path == this }

private fun String?.profileTransition(to: String?) =
    (this == "local_profile" && to == FullProfileRoute) || (this == FullProfileRoute && to == "local_profile")

internal fun String?.settingsRoute() = when (this) {
    Tab.Settings.path, "local_profile", FullProfileRoute, "themes", "accents" -> true
    else -> SettingsDestination.entries.any { it.route == this }
}

internal val LocalCineMotion = staticCompositionLocalOf { CineMotion(true) }
internal val LocalCineHaptic = staticCompositionLocalOf { true }

@OptIn(ExperimentalSharedTransitionApi::class)
internal val LocalCineSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
internal val LocalCineVisibility = compositionLocalOf<AnimatedVisibilityScope?> { null }
internal val LocalPosterTransitions = staticCompositionLocalOf { true }
internal val LocalPosterArea = staticCompositionLocalOf { "" }
internal typealias OpenTitle = (Title, String?) -> Unit

@Composable
internal fun rememberSystemMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    val setting = Settings.Global.ANIMATOR_DURATION_SCALE
    fun enabled() = Settings.Global.getFloat(resolver, setting, 1f) > 0f
    var value by remember(resolver) { mutableStateOf(enabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { value = enabled() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(setting), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return value
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.posterContinuity(key: String?): Modifier {
    val motion = LocalCineMotion.current
    val visibility = LocalCineVisibility.current ?: return this
    val shared = LocalCineSharedScope.current ?: return this
    if (key.isNullOrEmpty() || !motion.enabled || !LocalPosterTransitions.current) return this
    val shape = posterCorners()
    return with(shared) {
        sharedBounds(
            rememberSharedContentState(key),
            visibility,
            boundsTransform = BoundsTransform { _, _ -> motion.tweenSpec<Rect>(MotionTime.Shared) },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

@Composable
internal fun motionColor(value: Color, label: String, duration: Int = MotionTime.Fast): Color =
    motionColorState(value, label, duration).value

@Composable
internal fun motionColorState(value: Color, label: String, duration: Int = MotionTime.Fast): androidx.compose.runtime.State<Color> {
    val motion = LocalCineMotion.current
    return if (motion.enabled) animateColorAsState(value, motion.tweenSpec(duration), label = label)
    else rememberUpdatedState(value)
}

@Composable
internal fun rememberCineFeedback(type: HapticFeedbackType = HapticFeedbackType.Confirm): () -> Unit {
    val enabled = LocalCineHaptic.current
    val service = LocalHapticFeedback.current
    return remember(enabled, service, type) { { if (enabled) service.performHapticFeedback(type) } }
}

@Composable
internal fun Modifier.pressMotion(pressed: Boolean, minimum: Float = .975f): Modifier {
    val motion = LocalCineMotion.current
    if (!motion.enabled) return this
    val scale = animateFloatAsState(
        if (motion.enabled && pressed) minimum else 1f,
        if (pressed) motion.tweenSpec(MotionTime.Instant) else motion.settle(), label = "Nhấn poster",
    )
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

@Composable
internal fun CineSkeleton(modifier: Modifier = Modifier) {
    val colors = LocalCinePalette.current.surfaces
    val motion = LocalCineMotion.current
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(motion) {
        if (!motion.enabled) {
            sweep.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            sweep.animateTo(1f, motion.favoriteBurst())
            sweep.snapTo(0f)
        }
    }
    Box(modifier.clip(CineSpace.pill).background(colors.surface)) {
        if (motion.enabled) Box(Modifier.matchParentSize().drawWithCache {
            val brush = Brush.linearGradient(
                listOf(Color.Transparent, colors.elevated, Color.Transparent),
                start = Offset.Zero, end = Offset(size.width * .42f, 0f),
            )
            onDrawBehind {
                val stripe = size.width * .42f
                translate(left = (size.width + stripe) * sweep.value - stripe) {
                    drawRect(brush, size = androidx.compose.ui.geometry.Size(stripe, size.height))
                }
            }
        })
    }
}
