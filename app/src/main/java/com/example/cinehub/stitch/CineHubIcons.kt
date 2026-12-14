package com.example.cinehub.stitch

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cinehub.R

internal object CineHubIcons {
    val ExtraSmall = 16.dp
    val Small = 20.dp
    val Default = 24.dp
    val Large = 28.dp
    val ExtraLarge = 32.dp
    val Empty = 56.dp
    val Touch get() = CineSpace.touch

    @DrawableRes
    fun selected(@DrawableRes outline: Int, active: Boolean): Int {
        if (active) return outline
        return when (outline) {
            R.drawable.ic_home -> R.drawable.ic_home_filled
            R.drawable.ic_search -> R.drawable.ic_search_filled
            R.drawable.ic_library -> R.drawable.ic_library_filled
            R.drawable.ic_settings -> R.drawable.ic_settings_filled
            R.drawable.ic_heart -> R.drawable.ic_heart_filled
            R.drawable.ic_follow -> R.drawable.ic_follow_filled
            R.drawable.ic_play -> R.drawable.ic_play_filled
            R.drawable.ic_clock -> R.drawable.ic_clock_filled
            R.drawable.ic_grid -> R.drawable.ic_grid_filled
            R.drawable.ic_list -> R.drawable.ic_list_filled
            else -> outline
        }
    }

    @Composable
    fun SeekGlyph(seconds: Int, forward: Boolean, tint: Color) {
        Box(Modifier.size(Large).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
            Glyph(if (forward) R.drawable.ic_seek_forward else R.drawable.ic_seek_back, tint, size = Large)
            Text(seconds.toString(), CineType.micro.copy(fontSize = 8.sp, lineHeight = 10.sp), tint,
                Modifier.offset(y = 1.dp), lines = 1)
        }
    }

    @Composable
    fun Glyph(
        @DrawableRes resource: Int,
        tint: Color,
        modifier: Modifier = Modifier,
        description: String? = null,
        size: Dp = Default,
    ) {
        val glyphSize = if (resource == R.drawable.ic_close) minOf(size, ExtraSmall) else size
        Image(painterResource(resource), description?.let { localizedUi(it) }, modifier.size(glyphSize), colorFilter = ColorFilter.tint(tint))
    }

    @Composable
    fun AnimatedGlyph(
        @DrawableRes resource: Int,
        tint: Color,
        modifier: Modifier = Modifier,
        size: Dp = Default,
    ) {
        val motion = LocalCineMotion.current
        if (motion.enabled) {
            Crossfade(resource, modifier.size(size), animationSpec = motion.tweenSpec(MotionTime.Fast),
                label = "Chuyển biểu tượng") { image ->
                Glyph(image, tint, size = size)
            }
        } else {
            Glyph(resource, tint, modifier, size = size)
        }
    }
}
