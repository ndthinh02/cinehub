package com.example.cinehub.v3

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.MockCatalog
import com.example.cinehub.R
import com.example.cinehub.matches
import com.example.cinehub.searchKey
import com.example.cinehub.ui.design.*

private val offered = MockCatalog.films
private val quickGenres = listOf("Tất cả", "Viễn tưởng", "Kinh dị", "Trinh thám", "Hoạt hình", "Hài")

private enum class Facet(val label: String, val choices: List<String>) {
    Genre("Thể loại", offered.map { it.genre }.distinct().sorted()),
    Country("Quốc gia", offered.map { it.country }.distinct().sorted()),
    Year("Năm phát hành", offered.map { it.year }.distinct().sortedDescending().map(Int::toString)),
    Language("Ngôn ngữ", offered.map { it.language }.distinct().sorted()),
    Collection("Danh mục", offered.map { it.category }.distinct().sorted()),
    Sort("Sắp xếp", listOf("Năm mới nhất", "Năm cũ nhất", "Tên A–Z")),
}

@Composable
internal fun Discover(concept: Concept, inset: Dp, open: OpenV3Film, navigate: (String) -> Unit, choose: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var values by rememberSaveable { mutableStateOf(ArrayList(List(Facet.entries.size) { "" })) }
    var filters by rememberSaveable { mutableStateOf(false) }
    var inner by rememberSaveable { mutableStateOf<Facet?>(null) }
    val focus = LocalFocusManager.current
    val colors = LocalCineColors.current

    fun set(facet: Facet, value: String) {
        values = ArrayList(values).apply { this[facet.ordinal] = value }
    }
    fun showFilters() {
        focus.clearFocus()
        filters = true
    }
    val films = remember(values, query, concept) {
        fun matches(facet: Facet, field: String) = values[facet.ordinal].let { it.isEmpty() || it == field }
        val found = offered.filter {
            it.matches(query) && matches(Facet.Genre, it.genre) && matches(Facet.Country, it.country) &&
                matches(Facet.Year, it.year.toString()) && matches(Facet.Language, it.language) &&
                matches(Facet.Collection, it.category)
        }
        when (values[Facet.Sort.ordinal]) {
            "Năm cũ nhất" -> found.sortedBy { it.year }
            "Tên A–Z" -> found.sortedBy { searchKey(it.title) }
            "Năm mới nhất" -> found.sortedByDescending { it.year }
            else -> if (concept == Concept.B) found.sortedBy { it != Concept.B.feature } else found
        }
    }
    val active = values.count { it.isNotEmpty() }
    val filterTitle = if (active > 0) "Bộ lọc ($active)" else "Bộ lọc"

    Column(Modifier.fillMaxSize().then(if (concept == Concept.C) Modifier else Modifier.statusBarsPadding())) {
        if (concept == Concept.C) IndexNav("explore", navigate, choose)
        if (concept == Concept.A) V3Header("Khám phá", end = { V3Icon(R.drawable.ic_shelf, "Đổi concept", choose) })
        if (concept == Concept.B) {
            BrandBar(switch = choose)
            V3Header("Khám phá", "Tìm phim theo thể loại và ngôn ngữ")
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = Gutter, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { CineSearchField(query, { query = it }, { focus.clearFocus() }) }
            V3Icon(R.drawable.ic_filter, filterTitle, ::showFilters)
        }

        if (concept == Concept.A) {
            LazyRow(contentPadding = PaddingValues(horizontal = Gutter),
                horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                items(quickGenres) { genre ->
                    val selected = values[Facet.Genre.ordinal] == if (genre == "Tất cả") "" else genre
                    Box(Modifier.height(46.dp).v3Press { set(Facet.Genre, if (genre == "Tất cả") "" else genre) }) {
                        CineText(genre, Modifier.align(Alignment.Center), style = V3Type.emphasis,
                            color = if (selected) colors.primary else colors.onSurfaceVariant)
                        if (selected) Box(Modifier.align(Alignment.BottomStart).width(18.dp).height(2.dp).background(colors.primary))
                    }
                }
            }
        }
        CineText("${films.size} phim", Modifier.padding(horizontal = Gutter, vertical = 9.dp),
            style = V3Type.meta, color = colors.onSurfaceVariant)

        if (films.isEmpty()) {
            CineEmpty(R.drawable.ic_search, "Không có phim phù hợp", "Đổi từ khóa hoặc bỏ bớt bộ lọc.")
        } else if (concept == Concept.C) {
            LazyColumn(contentPadding = PaddingValues(start = Gutter, end = Gutter, bottom = inset)) {
                items(films, key = { it.id }) { film -> IndexFilmRow(film, "c-find", open) }
            }
        } else {
            val cols = if (concept == Concept.A) 3 else 2
            LazyVerticalGrid(GridCells.Fixed(cols),
                contentPadding = PaddingValues(start = Gutter, end = Gutter, bottom = inset),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                if (concept == Concept.B) {
                    val lead = films.first()
                    val source = "b-discover-lead"
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.fillMaxWidth().v3Press(V3PosterShape, lead.title) { open(lead, source) }
                            .background(Brush.horizontalGradient(listOf(V3Solid, colors.primary.copy(alpha = .15f))))
                            .padding(12.dp), horizontalArrangement = Arrangement.spacedBy(15.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            V3Poster(lead, posterKey(source, lead), Modifier.size(84.dp, 116.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CineText(lead.title, style = V3Type.glass)
                                CineText(lead.shortMeta(), style = V3Type.meta, color = colors.onSurfaceVariant)
                                CineIcon(R.drawable.ic_arrow, tint = colors.primary)
                            }
                        }
                    }
                }
                items(if (concept == Concept.B) films.drop(1) else films, key = { it.id }) { film ->
                    val source = if (concept == Concept.A) "a-find" else "b-find"
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        V3Poster(film, posterKey(source, film), Modifier.fillMaxWidth().aspectRatio(if (cols == 3) .69f else .78f)) {
                            open(film, source)
                        }
                        FilmLabel(film)
                    }
                }
            }
        }
    }

    if (filters) {
        CineSheet("Bộ lọc phim", { filters = false; inner = null }) {
            Facet.entries.forEach { facet ->
                val value = values[facet.ordinal]
                CineChoiceRow(if (value.isEmpty()) facet.label else "${facet.label} · $value", value.isNotEmpty()) {
                    inner = facet
                }
            }
            Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (active > 0) V3Action("Xóa bộ lọc") { values = ArrayList(List(Facet.entries.size) { "" }) }
                V3Action("Xong", strong = true) { filters = false; inner = null }
            }
        }
        val facet = inner
        if (facet != null) CineSheet(facet.label, { inner = null }) {
            LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(listOf("") + facet.choices) { value ->
                    CineChoiceRow(value.ifEmpty { if (facet == Facet.Sort) "Mặc định" else "Tất cả" },
                        values[facet.ordinal] == value) {
                        set(facet, value)
                        inner = null
                    }
                }
            }
        }
    }
}

