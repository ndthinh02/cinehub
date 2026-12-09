package com.example.cinehub.ui.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

@Composable
internal fun CineSlider(
    label: String, value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    range: ClosedFloatingPointRange<Float> = 0f..1f, enabled: Boolean = true,
) {
    require(range.start < range.endInclusive)
    val update by rememberUpdatedState(onValueChange)
    val current by rememberUpdatedState(value)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val colors = LocalCineColors.current
    val span = range.endInclusive - range.start
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
    fun change(x: Float, width: Int) {
        val position = (x / width.coerceAtLeast(1)).coerceIn(0f, 1f)
        update(range.start + span * if (rtl) 1f - position else position)
    }

    val input = if (enabled) Modifier
        .pointerInput(range, rtl) { detectTapGestures { change(it.x, size.width) } }
        .pointerInput(range, rtl) {
            detectHorizontalDragGestures { event, _ ->
                event.consume()
                change(event.position.x, size.width)
            }
        }
        .onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
            val direction = when (event.key) {
                Key.DirectionLeft -> if (rtl) 1 else -1
                Key.DirectionRight -> if (rtl) -1 else 1
                else -> return@onKeyEvent false
            }
            update((current + span * .05f * direction).coerceIn(range))
            true
        }.focusable()
    else Modifier

    Canvas(modifier.fillMaxWidth().heightIn(min = Space.touch).then(input).semantics {
        contentDescription = label
        progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(range), range)
        if (enabled) setProgress {
            update(it.coerceIn(range))
            true
        }
    }) {
        val trackHeight = 5.dp.toPx()
        val thumbWidth = 5.dp.toPx()
        val thumbHeight = 26.dp.toPx()
        val inset = thumbWidth / 2
        val width = (size.width - 2 * inset).coerceAtLeast(0f)
        val filled = width * fraction
        val thumb = inset + if (rtl) width - filled else filled
        val y = center.y - trackHeight / 2
        val corners = CornerRadius(trackHeight / 2)
        val accent = if (enabled) colors.primary else colors.onSurfaceVariant.copy(alpha = .45f)
        drawRoundRect(colors.outlineVariant, Offset(inset, y), Size(width, trackHeight), corners)
        drawRoundRect(accent, Offset(if (rtl) thumb else inset, y), Size(filled, trackHeight), corners)
        drawRoundRect(accent, Offset(thumb - thumbWidth / 2, center.y - thumbHeight / 2),
            Size(thumbWidth, thumbHeight), CornerRadius(thumbWidth / 2))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CineConfirmDialog(
    title: String, message: String, confirmLabel: String, dismiss: () -> Unit, confirm: () -> Unit,
) {
    val colors = LocalCineColors.current
    Dialog(onDismissRequest = dismiss) {
        CinePanel(modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp), color = colors.surfaceContainer) {
            Column(Modifier.padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.md)) {
                CineText(title, style = CineType.titleLarge)
                CineText(message, color = colors.onSurfaceVariant)
                FlowRow(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(Space.sm),
                ) {
                    CineButton("Hủy", variant = CineButtonStyle.Outlined, onClick = dismiss)
                    CineButton(confirmLabel, onClick = confirm)
                }
            }
        }
    }
}

@Composable
internal fun CineSheet(title: String, dismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val colors = LocalCineColors.current
    val motion = LocalCineMotion.current
    val onDismiss by rememberUpdatedState(dismiss)
    var entered by remember { mutableStateOf(motion.reduced) }
    var closing by remember { mutableStateOf(false) }
    var travel by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val offset by animateFloatAsState(travel, if (dragging) snap() else motion.ease(155), label = "Kéo bảng tùy chọn")
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    LaunchedEffect(Unit) { entered = true }
    LaunchedEffect(closing) {
        if (closing) {
            delay(motion.ms(210).toLong())
            onDismiss()
        }
    }
    Dialog(onDismissRequest = { closing = true },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .56f))
                .clickable(interactionSource = null, indication = null, onClickLabel = "Đóng tùy chọn") { closing = true })
            AnimatedVisibility(entered && !closing, Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(motion.ease(245)) { it } + fadeIn(motion.ease(175)),
                exit = slideOutVertically(motion.ease(210)) { it } + fadeOut(motion.ease(155))) {
                Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(max = maxHeight * .9f)
                    .graphicsLayer { translationY = offset }
                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    .background(colors.surfaceContainer).navigationBarsPadding()
                    .pointerInput(Unit) { detectTapGestures {} }
                    .padding(horizontal = Space.edge).padding(bottom = Space.lg)) {
                    Box(Modifier.fillMaxWidth().height(Space.touch).draggable(
                        state = rememberDraggableState { delta -> travel = (travel + delta).coerceAtLeast(0f) },
                        orientation = Orientation.Vertical,
                        onDragStarted = { dragging = true },
                        onDragStopped = {
                            dragging = false
                            if (travel >= threshold) closing = true
                            else travel = 0f
                        },
                    ), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(width = 22.dp, height = 2.dp).background(colors.onSurface.copy(alpha = .26f), Cuts.control))
                    }
                    CineText(title, Modifier.padding(bottom = Space.md), style = CineType.titleLarge)
                    content()
                }
            }
        }
    }
}

