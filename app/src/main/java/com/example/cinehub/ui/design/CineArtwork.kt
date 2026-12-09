package com.example.cinehub.ui.design

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cinehub.Film

@Composable
internal fun Art(@DrawableRes resource: Int, modifier: Modifier = Modifier, description: String? = null,
                 alignment: Alignment = Alignment.Center) {
    Image(painterResource(resource), description, modifier, alignment = alignment, contentScale = ContentScale.Crop)
}

@Composable
internal fun CinePoster(film: Film, token: String, modifier: Modifier = Modifier, onClick: () -> Unit, rank: Int? = null) {
    Column(modifier.cinePress(onClick, shape = Cuts.poster)) {
        Box(Modifier.fillMaxWidth().aspectRatio(.69f).artMorph(token).clip(Cuts.poster).background(Color(film.tint))) {
            Art(film.poster, Modifier.matchParentSize())
            if (rank != null) CinePanel(Modifier.align(Alignment.BottomStart).padding(6.dp), shape = Cuts.control,
                color = Color(0xEE15121C)) {
                CineText(rank.toString().padStart(2, '0'), Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = CineType.labelLarge, color = Color.White)
            }
        }
        Spacer(Modifier.height(6.dp))
        CineText(film.title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = CineType.titleSmall)
        CineText("${film.year} · ${film.genre}", color = LocalCineColors.current.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis, style = CineType.labelMedium)
    }
}

@Composable
internal fun Backdrop(film: Film, modifier: Modifier = Modifier, forceDark: Boolean = false) {
    val colors = LocalCineColors.current
    val look = LocalLook.current
    val shade = if (forceDark) Color(0xFF120F18) else colors.background
    Box(modifier.background(shade)) {
        Art(film.backdrop, Modifier.matchParentSize(), alignment = Alignment.TopCenter)
        if (look.adaptive) Box(Modifier.matchParentSize().background(Color(film.tint).copy(alpha = .13f)))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to shade.copy(alpha = .08f), .34f to shade.copy(alpha = .13f), 1f to shade
        )))
        if (look.blur > 0f && look.adaptive) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(52.dp)
                .blur((look.blur * 16).dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, colors.primary.copy(alpha = .12f), Color.Transparent))))
        }
    }
}

@Composable
internal fun CineProgress(value: Float, modifier: Modifier = Modifier) {
    val colors = LocalCineColors.current
    val progress = value.coerceIn(0f, 1f)
    Canvas(modifier.height(3.dp).semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) }) {
        val corners = CornerRadius(size.height / 2)
        drawRoundRect(colors.outlineVariant, cornerRadius = corners)
        drawRoundRect(colors.primary, size = Size(size.width * progress, size.height), cornerRadius = corners)
    }
}
