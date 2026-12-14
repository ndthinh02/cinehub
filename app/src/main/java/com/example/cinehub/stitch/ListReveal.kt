package com.example.cinehub.stitch

import android.os.SystemClock
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class VisibleItem(val key: String, val index: Int, val position: Int, val size: Int)
private data class Viewport(val start: Int, val end: Int, val items: List<VisibleItem>)

internal class ListReveal(private val seen: MutableSet<String> = linkedSetOf()) {
    private val starts = mutableStateMapOf<String, Long>()
    private var frame by mutableLongStateOf(0)
    private var nextExpiry = Long.MAX_VALUE
    internal var enabled = true
    internal var slideFromLeft = false
    private val duration get() = if (slideFromLeft) MotionTime.ListEntrance else 340

    fun modifier(key: Any, enabled: Boolean = true, itemDelay: Int = 0): Modifier {
        if (!enabled || !this.enabled) return Modifier
        val itemKey = key.toString()
        return Modifier.graphicsLayer {
            val begin = starts[itemKey]
            val progress = if (begin == null) 1f
                else scrollPhase((frame - begin - itemDelay) / (duration - itemDelay).coerceAtLeast(1).toFloat(), 0f, 1f)
            if (slideFromLeft) {
                alpha = .62f + .38f * progress
                translationX = -12.dp.toPx() * (1f - progress)
            } else {
                alpha = .82f + .18f * progress
                translationY = 9.dp.toPx() * (1f - progress)
                scaleX = .985f + .015f * progress
                scaleY = scaleX
            }
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    }

    internal suspend fun animate(durationScale: Float) {
        snapshotFlow { starts.isNotEmpty() }.collectLatest { active ->
            if (!active) return@collectLatest
            var previousFrame = 0L
            while (starts.isNotEmpty()) {
                withFrameNanos { nanos ->
                    if (previousFrame != 0L) {
                        frame += ((nanos - previousFrame) / (1_000_000 * durationScale)).toLong()
                    }
                    previousFrame = nanos
                    if (frame >= nextExpiry) {
                        nextExpiry = Long.MAX_VALUE
                        val expired = ArrayList<String>()
                        starts.forEach { (key, start) ->
                            val expiry = start + duration
                            if (frame >= expiry) expired.add(key) else nextExpiry = minOf(nextExpiry, expiry)
                        }
                        androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot {
                            expired.forEach { starts.remove(it) }
                        }
                    }
                }
            }
        }
    }

    internal fun clearAnimations() {
        if (starts.isNotEmpty()) starts.clear()
        nextExpiry = Long.MAX_VALUE
    }

    internal fun update(visibleKeys: List<String>, rapid: Boolean, animateNew: Boolean,
                        stagger: Int, replayVisible: Boolean) {
        if (rapid) clearAnimations()
        var slot = 0
        for (key in visibleKeys) {
            val fresh = seen.add(key)
            if ((fresh || replayVisible) && !rapid && animateNew) {
                val start = frame + slot.coerceAtMost(if (slideFromLeft) 6 else 4) * stagger
                starts[key] = start
                nextExpiry = minOf(nextExpiry, start + duration)
                slot++
            }
        }
    }

    companion object {
        val Saver = Saver<ListReveal, ArrayList<String>>(
            save = { ArrayList(it.seen) },
            restore = { ListReveal(it.toMutableSet()) },
        )
    }
}

internal fun LazyListScope.revealItem(reveal: ListReveal, key: String, body: @Composable () -> Unit) {
    item(key) { Column(reveal.modifier(key)) { body() } }
}

@Composable
internal fun rememberListReveal(state: LazyListState, identity: Any? = null, acceptKey: (String) -> Boolean = { true },
                                staggerEntrance: Boolean = false, active: Boolean = true, horizontal: Boolean = false,
                                revealOnScroll: Boolean = true, animateEntrance: Boolean = true): ListReveal =
    observeReveal(state, identity, acceptKey, staggerEntrance, active, animateEntrance,
        slideFromLeft = !horizontal, revealOnScroll = revealOnScroll) {
        val info = state.layoutInfo
        Viewport(info.viewportStartOffset, info.viewportEndOffset, info.visibleItemsInfo.map {
            VisibleItem(it.key.toString(), it.index, it.offset, it.size)
        })
    }

@Composable
internal fun rememberListReveal(state: LazyGridState, identity: Any? = null, staggerEntrance: Boolean = false,
                                active: Boolean = true, animateEntrance: Boolean = true): ListReveal =
    observeReveal(state, identity, { true }, staggerEntrance, active, animateEntrance) {
        val info = state.layoutInfo
        Viewport(info.viewportStartOffset, info.viewportEndOffset, info.visibleItemsInfo.map {
            VisibleItem(it.key.toString(), it.index, it.offset.y, it.size.height)
        })
    }

@Composable
private fun observeReveal(state: Any, identity: Any?, acceptKey: (String) -> Boolean, staggerEntrance: Boolean,
                          active: Boolean = true, animateEntrance: Boolean = true,
                          slideFromLeft: Boolean = false, revealOnScroll: Boolean = true,
                          viewport: () -> Viewport): ListReveal {
    val motion = LocalCineMotion.current
    val settings = LocalAppearance.current.motionOptions
    val animation = rememberSaveable(identity, saver = ListReveal.Saver) { ListReveal() }
    val reveal = revealOnScroll && settings.reveal
    animation.slideFromLeft = slideFromLeft
    animation.enabled = motion.enabled && (settings.listEntrance || reveal)
    // Reset on a new active visit. Changing settings within that visit never replays the entrance.
    val replayPending = remember(animation, active, animateEntrance) { mutableStateOf(staggerEntrance && active && animateEntrance) }
    LaunchedEffect(state, animation, motion, settings, active, animateEntrance, revealOnScroll) {
        animation.clearAnimations()
        if (!active || !motion.enabled || (!settings.listEntrance && !reveal)) return@LaunchedEffect
        var previous: VisibleItem? = null
        var last = 0L
        var entered = false
        val scale = coroutineContext[androidx.compose.ui.MotionDurationScale]?.scaleFactor ?: 1f
        if (scale <= 0f) return@LaunchedEffect
        launch { animation.animate(scale / motion.speed.factor) }
        val viewports = snapshotFlow(viewport)
        val observe = if (revealOnScroll) viewports else viewports.filter { it.items.isNotEmpty() }.take(1)
        observe.collect { info ->
            val anchor = info.items.firstOrNull()
            val now = SystemClock.uptimeMillis()
            val old = previous
            val rapid = if (anchor == null || old == null) false
            else if (old.key != anchor.key) abs(old.index - anchor.index) > 2
            else abs(old.position - anchor.position) * 1000L / (now - last).coerceAtLeast(1) >
                (info.end - info.start) * 2L
            val keys = buildList {
                for (item in info.items) {
                    val pixels = minOf(item.position + item.size, info.end) - maxOf(item.position, info.start)
                    if (pixels > 0 && pixels >= minOf(item.size, info.end - info.start) * .18f && acceptKey(item.key)) add(item.key)
                }
            }
            val animateNew = if (entered) reveal else animateEntrance && settings.listEntrance
            val replayVisible = !entered && replayPending.value && settings.listEntrance
            animation.update(keys, rapid, animateNew,
                if (slideFromLeft) MotionTime.ListStagger else if (settings.preset == MotionPreset.Full) 52 else 38, replayVisible)
            if (keys.isNotEmpty()) replayPending.value = false
            entered = entered || keys.isNotEmpty()
            previous = anchor
            last = now
        }
    }
    return animation
}
