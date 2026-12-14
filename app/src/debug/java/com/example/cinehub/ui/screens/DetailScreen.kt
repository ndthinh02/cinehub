package com.example.cinehub.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DetailScreen(film: Film, source: String?, state: PrototypeState, inset: Dp, detail: OpenFilm,
                          play: StartFilm, back: () -> Unit) {
    val colors = LocalCineColors.current
    val favorite = film.id in state.favorites
    val following = film.id in state.following
    val continueFrom = state.history.firstOrNull { it.film == film }
    val related = MockCatalog.films.filter { it != film }.sortedBy { it.genre != film.genre && it.category != film.category }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = inset + Space.xl)) {
        item {
            Box(Modifier.fillMaxWidth().height(300.dp)) {
                Backdrop(film, Modifier.matchParentSize().artMorph(source), forceDark = true)
                CineTopBar(modifier = Modifier.align(Alignment.TopStart), back = back, onImage = true)
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(70.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, colors.background))))
            }
        }
        item {
            Column(Modifier.padding(horizontal = Space.edge), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CineText(film.title, style = CineType.displaySmall)
                CineText(film.original, color = colors.onSurfaceVariant, style = CineType.titleMedium)
                CineText("${film.year} · ${film.genre} · ${film.country} · ${film.minutes} phút",
                    color = colors.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)) {
                    CineButton(if (continueFrom != null) "Xem tiếp" else "Xem phim", icon = R.drawable.ic_play) { play(film, null, false) }
                    CineButton("Trailer", icon = R.drawable.ic_film, variant = CineButtonStyle.Tonal) { play(film, null, true) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CineChip(if (favorite) "Đã yêu thích" else "Yêu thích", favorite,
                        icon = if (favorite) R.drawable.ic_check else R.drawable.ic_heart) { state.toggleFavorite(film) }
                    CineChip(if (following) "Đang theo dõi" else "Theo dõi", following,
                        icon = if (following) R.drawable.ic_check else R.drawable.ic_follow) { state.toggleFollow(film) }
                }
            }
        }
        item {
            CineSectionTitle("Nội dung")
            CineText(film.synopsis, Modifier.padding(horizontal = Space.edge), color = colors.onSurfaceVariant)
        }
        if (film.cast.isNotEmpty()) item {
            CineSectionTitle("Diễn viên")
            LazyRow(contentPadding = PaddingValues(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(film.cast) { name ->
                    CinePanel(shape = Cuts.control) {
                        CineText(name, Modifier.padding(horizontal = 13.dp, vertical = 10.dp), style = CineType.labelLarge)
                    }
                }
            }
        }
        item {
            CineSectionTitle(if (film.episodes > 1) "Danh sách tập" else "Bản phim")
            LazyRow(contentPadding = PaddingValues(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(film.episodes) { index ->
                    CineButton(if (film.episodes == 1) "Toàn bộ phim" else "Tập ${index + 1}", variant = CineButtonStyle.Outlined) { play(film, index + 1, false) }
                }
            }
        }
        item { CineFilmShelf("Phim liên quan", "related-${film.id}", related, detail) }
    }
}
