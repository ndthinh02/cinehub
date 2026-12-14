package com.example.cinehub.v3

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.Film
import com.example.cinehub.MockCatalog
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

@Composable
internal fun ImmersiveHome(inset: Dp, open: OpenV3Film, navigate: (String) -> Unit, choose: () -> Unit) {
    val film = Concept.A.feature
    val colors = LocalCineColors.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = inset)) {
        item {
            Box(Modifier.fillMaxWidth().heightIn(min = 490.dp)) {
                V3Still(film, Modifier.matchParentSize().artMorph(posterKey("a-frame", film)))
                Box(Modifier.matchParentSize().v3TextShade())
                BrandBar(Modifier.statusBarsPadding(), choose, explore = { navigate("explore") })
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = Gutter, vertical = 21.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CineText(film.title, Modifier.semantics { heading() }, style = V3Type.immersive)
                    CineText("${film.original}  ·  ${film.year}  ·  ${film.minutes} phút", style = V3Type.meta, color = colors.onSurfaceVariant)
                    CineText("Một đầu máy bị đánh cướp. Một chàng lái tàu quyết đuổi theo.", Modifier.widthIn(max = 330.dp),
                        color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(3.dp))
                    V3Action("Xem chi tiết", R.drawable.ic_arrow, strong = true) { open(film, "a-frame") }
                }
            }
        }
        item {
            Shelf("Điện ảnh kinh điển", MockCatalog.films.filter { it.year < 1930 && it != film }, "a-shelf", open)
        }
    }
}

@Composable
internal fun GlassHome(inset: Dp, open: OpenV3Film, choose: () -> Unit, onFeatured: (Film) -> Unit) {
    val films = listOf(Concept.B.feature, requireNotNull(MockCatalog.byId("vampires")), Concept.A.feature)
    val pager = rememberPagerState { films.size }
    val selected = films[pager.currentPage]
    val colors = LocalCineColors.current
    LaunchedEffect(selected.id) { onFeatured(selected) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = inset),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { BrandBar(switch = choose) }
        item {
            Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(
                V3Ink, colors.primary.copy(alpha = .13f), V3Ink
            )))) {
                HorizontalPager(state = pager, contentPadding = PaddingValues(horizontal = 53.dp), pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth().height(355.dp), beyondViewportPageCount = 1) { page ->
                    val film = films[page]
                    val source = "b-feature-${film.id}"
                    V3Poster(film, posterKey(source, film), Modifier.fillMaxSize()) { open(film, source) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.Center) {
                films.forEachIndexed { index, _ ->
                    val active = pager.currentPage == index
                    Box(Modifier.padding(horizontal = 3.dp).size(width = if (active) 15.dp else 4.dp, height = 4.dp)
                        .background(if (active) colors.primary else V3Line, CircleShape))
                }
            }
        }
        item {
            val source = "b-feature-${selected.id}"
            Column(Modifier.fillMaxWidth().padding(horizontal = Gutter)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.horizontalGradient(listOf(colors.primary.copy(alpha = .15f), V3Solid)))
                .padding(horizontal = 15.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                CineText(selected.title, style = V3Type.glass)
                CineText("${selected.year}  ·  ${selected.genre}  ·  ${selected.minutes} phút",
                    style = V3Type.meta, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                V3Action("Xem chi tiết", R.drawable.ic_arrow) { open(selected, source) }
            }
        }
        item { Shelf("Xem thêm phim", MockCatalog.recent.filterNot { it == selected }, "b-shelf", open) }
    }
}

@Composable
internal fun IndexHome(inset: Dp, open: OpenV3Film, navigate: (String) -> Unit, choose: () -> Unit) {
    val feature = Concept.C.feature
    val colors = LocalCineColors.current
    Column(Modifier.fillMaxSize()) {
        IndexNav("home", navigate, choose)
        LazyColumn(contentPadding = PaddingValues(start = Gutter, end = Gutter, top = 22.dp, bottom = inset)) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CineText(feature.title, Modifier.semantics { heading() }, style = V3Type.index)
                        CineText(feature.original, color = colors.primary, style = V3Type.emphasis)
                        CineText("${feature.year}  /  ${feature.genre}", color = colors.onSurfaceVariant, style = V3Type.meta)
                        Spacer(Modifier.height(3.dp))
                        V3Action("Xem chi tiết", R.drawable.ic_arrow) { open(feature, "c-feature") }
                    }
                    V3Poster(feature, posterKey("c-feature", feature), Modifier.width(108.dp).aspectRatio(.69f)) {
                        open(feature, "c-feature")
                    }
                }
                Spacer(Modifier.height(28.dp))
                CineText("Trong tuyển tập", style = V3Type.section)
                Spacer(Modifier.height(7.dp))
            }
            items(MockCatalog.films.filter { it != feature }, key = { it.id }) { film ->
                IndexFilmRow(film, "c-home", open)
            }
        }
    }
}

@Composable
internal fun IndexFilmRow(film: Film, source: String, open: OpenV3Film) {
    val colors = LocalCineColors.current
    Column {
        Rule()
        Row(Modifier.fillMaxWidth().v3Press(label = film.title) { open(film, source) }.padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            V3Poster(film, posterKey(source, film), Modifier.size(42.dp, 60.dp))
            Column(Modifier.weight(1f)) {
                CineText(film.title, style = V3Type.emphasis, maxLines = 2, overflow = TextOverflow.Ellipsis)
                CineText(film.genre, style = V3Type.meta, color = colors.onSurfaceVariant)
            }
            CineText(film.year.toString(), style = V3Type.meta, color = colors.onSurfaceVariant)
            CineIcon(R.drawable.ic_arrow, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun Shelf(title: String, films: List<Film>, source: String, open: OpenV3Film) {
    CineText(title, Modifier.padding(start = Gutter, top = 10.dp, bottom = 10.dp), style = V3Type.section)
    LazyRow(contentPadding = PaddingValues(horizontal = Gutter), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        items(films, key = { it.id }) { film ->
            Column(Modifier.width(112.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                V3Poster(film, posterKey(source, film), Modifier.fillMaxWidth().aspectRatio(.69f)) { open(film, source) }
                FilmLabel(film)
            }
        }
    }
}

