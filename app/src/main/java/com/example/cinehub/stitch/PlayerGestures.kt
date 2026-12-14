package com.example.cinehub.stitch

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal enum class GestureAxis { Horizontal, Vertical }
internal enum class PlayerGestureKind { Brightness, Volume, Seek, Jump, Zoom }
internal data class PlayerGestureHud(
    val kind: PlayerGestureKind,
    val title: String,
    val detail: String = "",
    val level: Float? = null,
    val previewPosition: Long? = null,
)

internal fun dragAxis(x: Float, y: Float, slop: Float): GestureAxis? {
    val horizontal = abs(x)
    val vertical = abs(y)
    if (maxOf(horizontal, vertical) < slop) return null
    if (horizontal > vertical * 1.16f) return GestureAxis.Horizontal
    if (vertical > horizontal * 1.16f) return GestureAxis.Vertical
    return null
}

internal fun swipeSeekTarget(origin: Long, total: Long, width: Float, delta: Float): Long {
    if (total <= 0 || width <= 0) return origin
    val range = minOf(total, 180_000L)
    return (origin + (delta / width * range).roundToLong()).coerceIn(0L, total)
}

internal fun playerTime(ms: Long): String {
    val value = (ms / 1000).coerceAtLeast(0)
    val minutes = (value / 60 % 60).toString().padStart(2, '0')
    val seconds = (value % 60).toString().padStart(2, '0')
    return if (value >= 3_600) "${value / 3_600}:$minutes:$seconds" else "$minutes:$seconds"
}

private fun seekHud(kind: PlayerGestureKind, from: Long, to: Long): PlayerGestureHud {
    val difference = to - from
    val sign = if (difference < 0) "−" else "+"
    return PlayerGestureHud(kind, playerTime(to), "$sign${abs(difference) / 1000} giây",
        previewPosition = to.takeIf { kind == PlayerGestureKind.Seek })
}

@Composable
internal fun Modifier.playerGestures(
    session: PlaybackSession,
    window: PlaybackWindow,
    settings: PlayerSettings,
    enabled: Boolean,
    leftEdge: Int,
    rightEdge: Int,
    onTap: () -> Unit,
    onInteraction: () -> Unit,
    onHud: (PlayerGestureHud?) -> Unit,
    onHaptic: () -> Unit,
): Modifier {
    val tap by rememberUpdatedState(onTap)
    val interaction by rememberUpdatedState(onInteraction)
    val hud by rememberUpdatedState(onHud)
    val feedback by rememberUpdatedState(onHaptic)
    if (!enabled) return this
    return pointerInput(session, window, settings, leftEdge, rightEdge) {
        val jobs = CoroutineScope(coroutineContext)
        val slop = viewConfiguration.touchSlop
        val doubleTimeout = viewConfiguration.doubleTapTimeoutMillis
        val minimumDouble = viewConfiguration.doubleTapMinTimeMillis
        var previousTapAt = Long.MIN_VALUE
        var previousPoint = Offset.Zero
        var pendingSingle: Job? = null
        try {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (down.position.x < leftEdge || down.position.x > size.width - rightEdge) return@awaitEachGesture
                val isLeft = down.position.x < size.width / 2f
                val initialPosition = session.position
                var displacement = Offset.Zero
                var lockedAxis: GestureAxis? = null
                var target: Long? = null
                var verticalStart: Float? = null
                var multi = false
                var zoom = 1f
                var zoomed = false
                var finishedNormally = false
                var upAt = down.uptimeMillis

                while (true) {
                    val event = awaitPointerEvent()
                    if (event.changes.any { it.isConsumed }) break
                    val contact = event.changes.firstOrNull { it.id == down.id } ?: break
                    val pressed = event.changes.count { it.pressed }
                    if (pressed == 0) {
                        finishedNormally = true
                        upAt = contact.uptimeMillis
                        break
                    }
                    if (pressed > 1) {
                        if (!multi) {
                            pendingSingle?.cancel()
                            previousTapAt = Long.MIN_VALUE
                            multi = true
                            target = null
                            interaction()
                        }
                        if (settings.pinch && session.source != null && lockedAxis == null) {
                            zoom *= event.calculateZoom()
                            val mode = when {
                                zoom > 1.13f && !session.fill -> true
                                zoom < .88f && session.fill -> false
                                else -> null
                            }
                            if (!zoomed && mode != null) {
                                session.fill = mode
                                zoomed = true
                                hud(PlayerGestureHud(PlayerGestureKind.Zoom, if (mode) "Lấp đầy · Fill" else "Vừa khung · Fit"))
                                feedback()
                            }
                            event.changes.forEach { it.consume() }
                        }
                        continue
                    }
                    if (multi || !contact.pressed) continue
                    displacement = contact.position - down.position
                    if (lockedAxis == null) {
                        lockedAxis = dragAxis(displacement.x, displacement.y, slop)
                        if (lockedAxis != null) {
                            pendingSingle?.cancel()
                            previousTapAt = Long.MIN_VALUE
                            interaction()
                        }
                    }
                    when (lockedAxis) {
                        GestureAxis.Horizontal -> if (settings.swipeSeek && session.status.seekable) {
                            target = swipeSeekTarget(initialPosition, session.status.duration, size.width.toFloat(), displacement.x)
                            hud(seekHud(PlayerGestureKind.Seek, initialPosition, target))
                            contact.consume()
                        }
                        GestureAxis.Vertical -> if ((isLeft && settings.brightness) || (!isLeft && settings.volume)) {
                            val baseline = verticalStart ?: (if (isLeft) window.brightness() else window.volume()).also {
                                verticalStart = it
                            }
                            val requested = baseline - displacement.y / (size.height.coerceAtLeast(1) * .70f)
                            val level = if (isLeft) window.setBrightness(requested) else window.setVolume(requested)
                            val kind = if (isLeft) PlayerGestureKind.Brightness else PlayerGestureKind.Volume
                            val label = if (isLeft) "Độ sáng" else if (level <= 0f) "Đã tắt tiếng" else "Âm lượng"
                            hud(PlayerGestureHud(kind, label, "${(level * 100).roundToInt()}%", level))
                            contact.consume()
                        }
                        null -> Unit
                    }
                }

                if (finishedNormally && target != null) {
                    session.seekTo(target)
                } else if (!finishedNormally && target != null) {
                    hud(null)
                }
                val tapGesture = finishedNormally && !multi && lockedAxis == null &&
                    displacement.getDistance() < slop && upAt - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis
                if (!tapGesture) return@awaitEachGesture
                if (!settings.doubleTap || !session.status.seekable) {
                    tap()
                    return@awaitEachGesture
                }
                val elapsed = if (previousTapAt == Long.MIN_VALUE) Long.MAX_VALUE else down.uptimeMillis - previousTapAt
                val previousLeft = previousPoint.x < size.width / 2f
                if (elapsed in minimumDouble..doubleTimeout && previousLeft == isLeft &&
                    (previousPoint - down.position).getDistance() < 96.dp.toPx()) {
                    pendingSingle?.cancel()
                    previousTapAt = Long.MIN_VALUE
                    val from = session.position
                    val delta = settings.seekSeconds * if (isLeft) -1000L else 1000L
                    val destination = (from + delta).coerceIn(0L, session.status.duration)
                    session.seekTo(destination)
                    hud(seekHud(PlayerGestureKind.Jump, from, destination))
                    interaction()
                    feedback()
                } else {
                    previousTapAt = upAt
                    previousPoint = down.position
                    pendingSingle?.cancel()
                    pendingSingle = jobs.launch {
                        delay(doubleTimeout)
                        previousTapAt = Long.MIN_VALUE
                        tap()
                    }
                }
            }
        } finally {
            pendingSingle?.cancel()
        }
    }
}
