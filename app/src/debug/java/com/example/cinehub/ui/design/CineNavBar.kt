package com.example.cinehub.ui.design

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

internal data class CineNavItem(val route: String, val label: String, @param:DrawableRes val icon: Int)

internal class CineGlassBackdrop(private val layer: GraphicsLayer) {
    private var origin by mutableStateOf(Offset.Zero)

    // Reuse the screen layer and blur only the portion behind the navigation bar.
    fun Modifier.capture() = onGloballyPositioned { origin = it.positionInRoot() }.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
        drawLayer(layer)
    }

    fun Modifier.sample(position: () -> Offset) = drawBehind {
        val offset = origin - position()
        translate(offset.x, offset.y) { drawLayer(layer) }
    }
}

@Composable
internal fun rememberCineGlassBackdrop(enabled: Boolean): CineGlassBackdrop? {
    val view = LocalView.current
    if (!enabled || Build.VERSION.SDK_INT < 31 || !view.isHardwareAccelerated) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { CineGlassBackdrop(layer) }
}

@Composable
internal fun Modifier.cineChromeBackground(): Modifier {
    val colors = LocalCineColors.current
    return drawWithCache {
        val base = colors.surfaceContainer.copy(alpha = .92f)
        val scrim = Brush.verticalGradient(
            .35f to Color.Transparent,
            1f to colors.background.copy(alpha = .72f),
            endY = size.height,
        )
        onDrawBehind {
            drawRect(base)
            drawRect(scrim)
        }
    }
}

@Composable
internal fun CineNavBar(
    items: List<CineNavItem>, route: String, backdrop: CineGlassBackdrop? = null, select: (String) -> Unit,
) {
    val colors = LocalCineColors.current
    val look = LocalLook.current
    val motion = LocalCineMotion.current
    val haptics = LocalHapticFeedback.current
    var position by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxWidth().clip(Cuts.panel).border(1.dp, colors.outlineVariant, Cuts.panel)
        .onGloballyPositioned { position = it.positionInRoot() }) {
        if (backdrop != null) {
            Box(with(backdrop) { Modifier.matchParentSize().blur((6f + 18f * look.blur).dp).sample { position } })
        }
        Row(Modifier.fillMaxWidth().cineChromeBackground()
            .selectableGroup().padding(horizontal = Space.xs, vertical = Space.xs)) {
            items.forEach { item ->
                val selected = item.route == route
                val tint = if (selected) colors.primary else colors.onSurfaceVariant
                val marker by animateFloatAsState(if (selected) 1f else 0f, motion.ease(190), label = "Mục đang mở")
                Column(
                    Modifier.weight(1f).heightIn(min = 52.dp).semantics { this.selected = selected }
                        .cinePress(
                            contentColor = tint, role = Role.Tab,
                            onClick = {
                                if (!selected && look.haptic) haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                                select(item.route)
                            },
                        ).padding(vertical = Space.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.width(14.dp).height(2.dp).background(colors.primary.copy(alpha = marker), Cuts.control))
                    Spacer(Modifier.height(Space.xs))
                    CineIcon(item.icon, tint = tint)
                    CineText(item.label, color = tint, style = CineType.labelSmall, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

