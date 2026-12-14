package com.example.cinehub.stitch

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.cinehub.R
import kotlin.math.roundToInt

internal val CineHeaderHeight = 56.dp
internal const val HeroParallax = .42f
private const val BlurSteps = 12

@Composable
internal fun rememberScrollHeaderProgress(list: LazyListState, collapseDistance: () -> Float): State<Float> {
    val distance by rememberUpdatedState(collapseDistance)
    return remember(list) {
        derivedStateOf {
            if (list.firstVisibleItemIndex > 0) 1f
            else (list.firstVisibleItemScrollOffset / distance().coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
    }
}

internal fun scrollPhase(progress: Float, start: Float, end: Float): Float {
    val t = ((progress - start) / (end - start)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

internal fun Modifier.headerSurface(progress: () -> Float, divider: Color, fill: (Float) -> Color): Modifier = drawBehind {
    val fraction = progress()
    val ink = fill(fraction)
    if (ink.alpha > 0f) drawRect(ink)
    if (fraction > 0f) {
        val y = size.height - .5f
        drawLine(divider.copy(alpha = divider.alpha * fraction), Offset(0f, y), Offset(size.width, y))
    }
}

@Composable
internal fun rememberHeroBlur(enabled: Boolean, sourceScale: Float): List<RenderEffect?> {
    val density = LocalDensity.current.density
    val appearance = LocalAppearance.current
    val strength = appearance.blurStrength.factor
    val supported = enabled && appearance.heroBlur && Build.VERSION.SDK_INT >= 31 && LocalView.current.isHardwareAccelerated
    return remember(density, supported, sourceScale, strength) {
        if (!supported) emptyList() else List(BlurSteps + 1) { step ->
            if (step == 0) null else {
                val radius = 18f * density * sourceScale * strength * step / BlurSteps
                BlurEffect(radius, radius, TileMode.Clamp)
            }
        }
    }
}

internal fun List<RenderEffect?>.heroEffect(progress: Float): RenderEffect? =
    if (isEmpty()) null else this[(scrollPhase(progress, .08f, .88f) * lastIndex).roundToInt()]

@Composable
internal fun HomePinnedHeader(progress: State<Float>, modifier: Modifier = Modifier, onHeight: (Int) -> Unit) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val motion = LocalCineMotion.current
    fun titleAlpha() = if (motion.enabled) scrollPhase(progress.value, .77f, .98f)
        else if (progress.value >= .9f) 1f else 0f
    val titleDominant by remember(progress, motion) { derivedStateOf { titleAlpha() >= .5f } }
    Box(modifier.fillMaxWidth().heightIn(min = CineHeaderHeight).onSizeChanged { onHeight(it.height) }
        .testTag("cine-home-header")
        .headerSurface({ if (motion.enabled) scrollPhase(progress.value, .58f, 1f) else titleAlpha() }, colors.border) {
            colors.background.copy(alpha = it)
        }.padding(horizontal = CineSpace.margin + CineSpace.small)) {
        Row(Modifier.align(Alignment.CenterStart).graphicsLayer {
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = 1f - titleAlpha()
            if (motion.enabled) translationY = -4.dp.toPx() * titleAlpha()
        }.then(if (titleDominant) Modifier.semantics { hideFromAccessibility() } else Modifier),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            Icon(R.drawable.ic_logo, palette.accent, Modifier.size(22.dp))
            Text("CINEHUB", CineType.wordmark, Color.White)
        }
        Heading("Trang chủ", modifier = Modifier.align(Alignment.CenterStart).graphicsLayer {
            alpha = titleAlpha()
            if (motion.enabled) translationY = 8.dp.toPx() * (1f - alpha)
        }.then(if (!titleDominant) Modifier.semantics { hideFromAccessibility() } else Modifier))
        // Only this small icon recomposes as its ink moves from artwork to the semantic palette.
        Box(Modifier.align(Alignment.CenterEnd)) {
            val ink = lerp(Color.White.copy(alpha = .78f), palette.mutedText, titleAlpha())
            IconAction(R.drawable.ic_bell, "Thông báo chưa khả dụng", {}, tint = ink, enabled = false)
        }
    }
}
