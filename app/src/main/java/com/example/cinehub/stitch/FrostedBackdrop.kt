package com.example.cinehub.stitch

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

internal val LocalBottomChromeInset = compositionLocalOf { 0.dp }

internal class FrostedBackdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
internal fun rememberFrostedBackdrop(enabled: Boolean): FrostedBackdrop? {
    if (!enabled || !LocalCineMotion.current.enabled || Build.VERSION.SDK_INT < 31 || !LocalView.current.isHardwareAccelerated) return null
    val layer = rememberGraphicsLayer()
    return remember(layer) { FrostedBackdrop(layer) }
}

internal fun Modifier.recordBackdrop(backdrop: FrostedBackdrop?): Modifier {
    if (backdrop == null) return this
    return onGloballyPositioned { backdrop.origin = it.positionInWindow() }.drawWithContent {
        backdrop.layer.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop.layer)
    }
}

@Composable
internal fun Modifier.frostedSurface(backdrop: FrostedBackdrop?, color: Color,
                                    blurRadius: Dp = 14.dp, tintOpacity: Float = .78f,
                                    downsample: Float = .5f): Modifier {
    if (backdrop == null || !LocalCineMotion.current.enabled) return background(color)
    val strength = LocalAppearance.current.blurStrength.factor
    val sample = rememberGraphicsLayer()
    var origin by remember { mutableStateOf(Offset.Zero) }
    val sourceOffset by remember(backdrop) { derivedStateOf { origin - backdrop.origin } }
    return onGloballyPositioned { origin = it.positionInWindow() }.drawWithCache {
        val radius = blurRadius.toPx() * strength
        val bleed = ceil(radius * 2)
        val sampleSize = IntSize(
            ceil((size.width + bleed * 2) * downsample).toInt().coerceAtLeast(1),
            ceil((size.height + bleed * 2) * downsample).toInt().coerceAtLeast(1),
        )
        sample.renderEffect = BlurEffect(radius * downsample, radius * downsample, TileMode.Clamp)
        onDrawBehind {
            drawRect(color)
            if (backdrop.layer.size != IntSize.Zero) {
                val source = sourceOffset - Offset(bleed, bleed)
                // Record a reduced-resolution patch. Only this patch gets an offscreen blur pass.
                sample.record(size = sampleSize) {
                    clipRect {
                        scale(downsample, downsample, Offset.Zero) {
                            translate(-source.x, -source.y) { drawLayer(backdrop.layer) }
                        }
                    }
                }
                clipRect {
                    translate(-bleed, -bleed) {
                        scale(1 / downsample, 1 / downsample, Offset.Zero) { drawLayer(sample) }
                    }
                }
                drawRect(color.copy(alpha = tintOpacity))
            }
        }
    }
}

@Composable
internal fun Modifier.reducedResolutionBlur(effect: () -> RenderEffect?): Modifier {
    val sample = rememberGraphicsLayer()
    return drawWithCache {
        val sampleSize = IntSize(ceil(size.width / 2).toInt().coerceAtLeast(1),
            ceil(size.height / 2).toInt().coerceAtLeast(1))
        onDrawWithContent {
            val blur = effect()
            if (blur == null) {
                drawContent()
            } else {
                sample.renderEffect = blur
                sample.record(size = sampleSize) {
                    scale(.5f, .5f, Offset.Zero) { this@onDrawWithContent.drawContent() }
                }
                scale(2f, 2f, Offset.Zero) { drawLayer(sample) }
            }
        }
    }
}
