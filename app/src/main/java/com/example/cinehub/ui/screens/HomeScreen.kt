package com.example.cinehub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

@Composable
internal fun HomeScreen(
    history: List<Viewing>, inset: Dp, detail: OpenFilm, play: StartFilm,
    browse: (String?) -> Unit, notifications: () -> Unit, settings: () -> Unit, unread: Boolean,
) {
    val film = MockCatalog.spotlight
    val openHero = { detail(film, "home-hero") }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = inset + 20.dp)) {
        item {
            CineTopBar {
                Box {
                    CineIconButton(R.drawable.ic_bell, "Thông báo", onClick = notifications)
                    if (unread) Box(Modifier.align(Alignment.TopEnd).offset(x = (-10).dp, y = 9.dp)
                        .size(7.dp).background(LocalCineColors.current.primary, CircleShape))
                }
                CineIconButton(R.drawable.ic_settings, "Cài đặt", onClick = settings)
            }
        }
        item {
            HomeHero(film, openHero) { play(film, null, false) }
        }
        if (history.any { it.progress < 1f }) item {
            CineSectionTitle("Tiếp tục xem")
            LazyRow(contentPadding = PaddingValues(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(history.filter { it.progress < 1f }, key = { it.film.id }) { item ->
                    CineWatchCard(item, Modifier.width(312.dp)) { play(item.film, item.episode, false) }
                }
            }
        }
        item { CineFilmShelf("Phim mới cập nhật", "new", MockCatalog.recent, detail) { browse(null) } }
        item { CineFilmShelf("Phim nổi bật", "featured", MockCatalog.films.take(6), detail) { browse(null) } }
        item { CineFilmShelf("Top 10", "top", MockCatalog.films, detail, ranked = true) }
        listOf("Phim lẻ", "Phim bộ", "Anime & hoạt hình").forEachIndexed { index, category ->
            item {
                CineFilmShelf(category, "kind-$index", MockCatalog.films.filter { it.category == category }, detail) { browse(category) }
            }
        }
    }
}

@Composable
private fun HomeHero(film: Film, detail: () -> Unit, play: () -> Unit) {
    val onImage = Color(0xFFFFF2E6)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Space.edge)) {
        val heroHeight = if (maxWidth > 560.dp) 390.dp else 321.dp
        val title = if (maxWidth < 440.dp && film.id == "metropolis") "Thành phố\ntương lai" else film.title
        Box(Modifier.fillMaxWidth().heightIn(min = heroHeight).artMorph("home-hero").clip(Cuts.frame)) {
            Backdrop(film, Modifier.matchParentSize(), forceDark = true)
            Box(Modifier.matchParentSize().cinePress(detail, shape = Cuts.frame, label = "Chi tiết ${film.title}"))
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CineText(title, style = CineType.displaySmall, color = onImage)
                CineText("${film.year}  ·  ${film.genre}  ·  ${film.minutes} phút", color = Color(0xFFE5D5DD),
                    style = CineType.bodyMedium)
                CompositionLocalProvider(LocalCineInk provides onImage) {
                    Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CineButton("Xem phim", icon = R.drawable.ic_play, onClick = play)
                        CineButton("Chi tiết", variant = CineButtonStyle.Tonal, onImage = true, pressHaptic = false, onClick = detail)
                    }
                }
            }
        }
    }
}
