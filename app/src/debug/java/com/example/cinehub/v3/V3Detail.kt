package com.example.cinehub.v3

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.Film
import com.example.cinehub.MockCatalog
import com.example.cinehub.PrototypeState
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

internal typealias PlayV3Film = (Film, Int?, Boolean) -> Unit

@Composable
internal fun V3Detail(
    concept: Concept, film: Film, source: String, state: PrototypeState, inset: Dp, open: OpenV3Film,
    play: PlayV3Film, back: () -> Unit,
) {
    val colors = LocalCineColors.current
    val key = posterKey(source, film)
    val related = MockCatalog.films.filter { it != film }.sortedBy { it.genre != film.genre }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = inset + 22.dp)) {
        when (concept) {
            Concept.A -> {
                item {
                    Box(Modifier.fillMaxWidth().height(243.dp)) {
                        V3Still(film, Modifier.matchParentSize().artMorph(key.takeIf { source == "a-frame" }))
                        Box(Modifier.matchParentSize().v3TextShade())
                        V3Back(back = back)
                    }
                }
                item {
                    Column(Modifier.padding(horizontal = Gutter), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            V3Poster(film, key.takeUnless { source == "a-frame" }, Modifier.size(66.dp, 94.dp))
                            FilmHeading(film, V3Type.immersive, Modifier.weight(1f))
                        }
                        PlayActions(film, state, play)
                    }
                }
                synopsis(film)
                item { CollectionActions(film, state, Modifier.padding(horizontal = Gutter, vertical = 12.dp)) }
                extras(film, related, "a-related", play, open)
            }
            Concept.B -> {
                item {
                    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(
                        V3Ink, colors.primary.copy(alpha = .13f), V3Ink
                    )))) {
                        V3Back("Chi tiết phim", back)
                        Row(Modifier.fillMaxWidth().padding(horizontal = Gutter).padding(top = 12.dp, bottom = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            V3Poster(film, key, Modifier.width(135.dp).aspectRatio(.69f))
                            FilmHeading(film, V3Type.glass, Modifier.weight(1f))
                        }
                        Column(Modifier.fillMaxWidth().padding(horizontal = Gutter)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.horizontalGradient(listOf(colors.primary.copy(alpha = .14f), V3Solid)))
                            .padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PlayActions(film, state, play)
                            CollectionActions(film, state)
                        }
                    }
                }
                synopsis(film)
                extras(film, related, "b-related", play, open)
            }
            Concept.C -> {
                item {
                    V3Back(back = back)
                    Column(Modifier.padding(horizontal = Gutter).padding(top = 13.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            FilmHeading(film, V3Type.index, Modifier.weight(1f))
                            V3Poster(film, key, Modifier.width(112.dp).aspectRatio(.69f))
                        }
                        Spacer(Modifier.height(21.dp))
                        Rule()
                        CineText(film.synopsis, Modifier.padding(vertical = 16.dp), color = colors.onSurfaceVariant)
                        Rule()
                        Spacer(Modifier.height(12.dp))
                        PlayActions(film, state, play)
                        CollectionActions(film, state, Modifier.padding(top = 9.dp))
                    }
                }
                extras(film, related, "c-related", play, open, index = true)
            }
        }
    }
}

@Composable
private fun FilmHeading(film: Film, type: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier) {
    val colors = LocalCineColors.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        CineText(film.title, Modifier.semantics { heading() }, style = type)
        if (film.title != film.original) CineText(film.original, style = V3Type.meta, color = colors.primary)
        CineText("${film.year}  ·  ${film.country}", style = V3Type.meta, color = colors.onSurfaceVariant)
        CineText("${film.genre}  ·  ${film.minutes} phút", style = V3Type.meta, color = colors.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayActions(film: Film, state: PrototypeState, play: PlayV3Film) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val hasProgress = state.history.any { it.film == film }
        V3Action(if (hasProgress) "Xem tiếp" else "Xem phim", R.drawable.ic_play, strong = true) { play(film, null, false) }
        V3Action("Trailer", R.drawable.ic_film) { play(film, null, true) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionActions(film: Film, state: PrototypeState, modifier: Modifier = Modifier) {
    val colors = LocalCineColors.current
    val favorite = film.id in state.favorites
    val following = film.id in state.following
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.heightIn(min = 48.dp).v3Press { state.toggleFavorite(film) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CineIcon(if (favorite) R.drawable.ic_check else R.drawable.ic_heart, tint = if (favorite) colors.primary else colors.onSurfaceVariant)
            CineText(if (favorite) "Đã yêu thích" else "Yêu thích", style = V3Type.meta)
        }
        Row(Modifier.heightIn(min = 48.dp).v3Press { state.toggleFollow(film) },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CineIcon(if (following) R.drawable.ic_check else R.drawable.ic_follow, tint = if (following) colors.primary else colors.onSurfaceVariant)
            CineText(if (following) "Đang theo dõi" else "Theo dõi", style = V3Type.meta)
        }
    }
}

private fun LazyListScope.synopsis(film: Film) {
    item {
        Column(Modifier.padding(horizontal = Gutter).padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            CineText("Nội dung", style = V3Type.section)
            CineText(film.synopsis, color = LocalCineColors.current.onSurfaceVariant)
        }
    }
}

private fun LazyListScope.extras(film: Film, related: List<Film>, source: String, play: PlayV3Film, open: OpenV3Film,
                                 index: Boolean = false) {
    if (film.episodes > 1) item {
        CineText("Danh sách tập", Modifier.padding(start = Gutter, top = 12.dp, bottom = 5.dp), style = V3Type.section)
        LazyRow(contentPadding = PaddingValues(horizontal = Gutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(film.episodes) { episode ->
                V3Action("Tập ${episode + 1}") { play(film, episode + 1, false) }
            }
        }
    }
    if (film.cast.isNotEmpty()) item {
        Column(Modifier.padding(horizontal = Gutter).padding(top = 16.dp, bottom = 8.dp)) {
            Rule()
            CineText("Diễn viên", Modifier.padding(top = 12.dp, bottom = 5.dp), style = V3Type.section)
            CineText(film.cast.joinToString("  /  "), color = LocalCineColors.current.onSurfaceVariant)
        }
    }
    if (index) {
        item { CineText("Phim liên quan", Modifier.padding(start = Gutter, top = 15.dp, bottom = 8.dp), style = V3Type.section) }
        items(related, key = { it.id }) { item ->
            Box(Modifier.padding(horizontal = Gutter)) { IndexFilmRow(item, source, open) }
        }
    } else item { Shelf("Phim liên quan", related, source, open) }
}

