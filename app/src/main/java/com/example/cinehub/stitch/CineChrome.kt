package com.example.cinehub.stitch

import androidx.compose.animation.core.animate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.cinehub.R
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collectLatest

@Stable
internal class CineScrollBehavior(initial: Float = 0f) : NestedScrollConnection {
    var fraction by mutableFloatStateOf(initial)
        private set
    var travelPx = 1f

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        fraction = (fraction - consumed.y / travelPx).coerceIn(0f, 1f)
        return Offset.Zero
    }

    fun reset() { fraction = 0f }

    companion object {
        val Saver = Saver<CineScrollBehavior, Float>(save = { it.fraction }, restore = { CineScrollBehavior(it) })
    }
}

internal val LocalCineScroll = staticCompositionLocalOf<CineScrollBehavior?> { null }
internal val LocalTabReselect = staticCompositionLocalOf<SharedFlow<Tab>?> { null }

@Composable
internal fun CineScreenScaffold(tab: Tab? = null, content: @Composable () -> Unit) {
    val scroll = rememberSaveable(saver = CineScrollBehavior.Saver) { CineScrollBehavior() }
    scroll.travelPx = with(LocalDensity.current) { 56.dp.toPx() }.coerceAtLeast(1f)
    val insets = Modifier.fillMaxSize().statusBarsPadding().then(if (tab == null) Modifier.navigationBarsPadding() else Modifier)
    Box(if (tab == Tab.Home) insets else insets.nestedScroll(scroll)) {
        CompositionLocalProvider(LocalCineScroll provides scroll, content = content)
    }
}

@Composable
internal fun ScrollTabToStart(tab: Tab, toStart: suspend (Boolean) -> Unit) {
    val events = LocalTabReselect.current ?: return
    val scroll = LocalCineScroll.current
    val motion = LocalCineMotion.current
    val scrollTo by androidx.compose.runtime.rememberUpdatedState(toStart)
    LaunchedEffect(events, tab, motion) {
        events.collectLatest { selected ->
            if (selected == tab) {
                scrollTo(motion.enabled)
                scroll?.reset()
            }
        }
    }
}

@Composable
internal fun HomeRefresh(modifier: Modifier, onRefresh: suspend () -> Unit, content: @Composable () -> Unit) {
    val motion = LocalCineMotion.current
    val palette = LocalCinePalette.current
    val threshold = with(LocalDensity.current) { 78.dp.toPx() }
    val reload by rememberUpdatedState(onRefresh)
    var pull by remember { mutableFloatStateOf(0f) }
    var refreshing by remember { mutableStateOf(false) }
    val gesture = remember(threshold, motion) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || pull == 0f || available.y >= 0f || refreshing) return Offset.Zero
                val consumed = available.y.coerceAtLeast(-pull)
                pull += consumed
                return Offset(0f, consumed)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || refreshing || available.y <= 0f) return Offset.Zero
                val change = available.y.coerceAtMost((threshold * 1.6f - pull).coerceAtLeast(0f))
                pull += change
                return Offset(0f, change)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull == 0f || refreshing) return Velocity.Zero
                val triggered = pull >= threshold
                try {
                    if (triggered) {
                        refreshing = true
                        reload()
                    }
                } finally {
                    refreshing = false
                    animate(pull, 0f, animationSpec = motion.tweenSpec(MotionTime.Fast)) { value, _ -> pull = value }
                }
                return if (triggered) Velocity(0f, available.y) else Velocity.Zero
            }
        }
    }
    val visible by remember { androidx.compose.runtime.derivedStateOf { pull > 0f || refreshing } }
    Box(modifier.nestedScroll(gesture)) {
        content()
        AnimatedVisibility(visible, Modifier.align(Alignment.TopCenter).graphicsLayer {
            if (motion.enabled) translationY = 5.dp.toPx() + 13.dp.toPx() * (pull / threshold).coerceIn(0f, 1f)
        }, enter = if (motion.enabled) fadeIn(motion.tweenSpec(MotionTime.Instant)) else EnterTransition.None,
            exit = if (motion.enabled) fadeOut(motion.tweenSpec(MotionTime.Fast)) else ExitTransition.None) {
            val shape = CineSpace.pill
            Box(Modifier.size(38.dp).background(palette.surfaces.elevated, shape)
                .border(CineSpace.line, palette.surfaces.border, shape).semantics {
                    contentDescription = if (refreshing) "Đang tải lại danh mục" else "Kéo để tải lại danh mục"
                }, contentAlignment = Alignment.Center) {
                if (refreshing) CineSkeleton(Modifier.size(22.dp, 4.dp))
                else Icon(R.drawable.ic_down, palette.accent, Modifier.size(20.dp).graphicsLayer {
                    if (motion.enabled) rotationZ = 180f * (pull / threshold).coerceIn(0f, 1f)
                })
            }
        }
    }
}
