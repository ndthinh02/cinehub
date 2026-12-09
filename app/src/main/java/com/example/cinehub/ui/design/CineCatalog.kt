package com.example.cinehub.ui.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cinehub.Film
import com.example.cinehub.OpenFilm
import com.example.cinehub.R
import com.example.cinehub.Viewing
import kotlinx.coroutines.delay

@Composable
internal fun CineSectionTitle(title: String, more: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = Space.edge, end = 12.dp, top = Space.xl, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        CineText(title, Modifier.weight(1f), style = CineType.titleLarge)
        if (more != null) CineIconButton(R.drawable.ic_arrow, "Xem thêm $title", LocalCineColors.current.primary, onClick = more)
    }
}

@Composable
internal fun CineFilmShelf(title: String, shelf: String, films: List<Film>, detail: OpenFilm, ranked: Boolean = false,
                       more: (() -> Unit)? = null) {
    CineSectionTitle(title, more)
    LazyRow(contentPadding = PaddingValues(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(Space.md)) {
        items(films, key = { it.id }) { film ->
            val token = "$shelf-${film.id}"
            val index = films.indexOf(film)
            val modifier = if (shelf == "new" && index < 3) Modifier.stagger(index) else Modifier
            CinePoster(film, token, modifier.width(if (ranked) 124.dp else 118.dp), { detail(film, token) },
                rank = if (ranked) index + 1 else null)
        }
    }
}

@Composable
private fun Modifier.stagger(index: Int): Modifier {
    val motion = LocalCineMotion.current
    var entered by rememberSaveable { mutableStateOf(motion.reduced) }
    LaunchedEffect(Unit) {
        if (!entered) delay(motion.ms(38 * index).toLong())
        entered = true
    }
    val amount by animateFloatAsState(if (entered) 1f else 0f, motion.ease(230), label = "Poster xuất hiện")
    return graphicsLayer { alpha = .74f + .26f * amount; translationY = (1f - amount) * 8.dp.toPx() }
}

@Composable
internal fun CineWatchCard(item: Viewing, modifier: Modifier = Modifier, play: () -> Unit) {
    val colors = LocalCineColors.current
    Box(modifier.cinePress(play, shape = Cuts.panel, color = colors.surface)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(width = 88.dp, height = 59.dp).clip(Cuts.poster)) {
                Art(item.film.backdrop, Modifier.matchParentSize())
                Box(Modifier.align(Alignment.Center).size(31.dp).background(Color(0xB514101B), CircleShape),
                    contentAlignment = Alignment.Center) { CineIcon(R.drawable.ic_play, tint = Color.White) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                CineText(item.film.title, style = CineType.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val prefix = if (item.film.episodes > 1) "Tập ${item.episode} · " else ""
                CineText(prefix + "Còn ${((item.duration - item.position) / 60).toInt().coerceAtLeast(1)} phút",
                    color = colors.onSurfaceVariant, style = CineType.labelMedium)
                CineProgress(item.progress, modifier = Modifier.fillMaxWidth().padding(end = 8.dp))
            }
        }
    }
}

