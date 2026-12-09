package com.example.cinehub.ui.screens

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*
import kotlinx.coroutines.delay

private val categories = listOf("Tất cả", "Phim lẻ", "Phim bộ", "Anime & hoạt hình")
private val filterLabels = listOf("Thể loại", "Quốc gia", "Năm", "Ngôn ngữ", "Sắp xếp")
private val filterOptions = listOf(
    MockCatalog.films.map { it.genre }.distinct().sorted(),
    MockCatalog.films.map { it.country }.distinct().sorted(),
    MockCatalog.films.map { it.year }.distinct().sortedDescending().map(Int::toString),
    MockCatalog.films.map { it.language }.distinct().sorted(),
    listOf("Năm mới nhất", "Năm cũ nhất", "Tên A–Z"),
)

@Composable
internal fun ExploreScreen(inset: Dp, initial: String?, request: Int, detail: OpenFilm) {
    var category by rememberSaveable { mutableStateOf(initial ?: categories.first()) }
    var values by rememberSaveable { mutableStateOf(ArrayList(List(filterLabels.size) { "" })) }
    var filter by rememberSaveable { mutableIntStateOf(-1) }
    val inspecting = androidx.compose.ui.platform.LocalInspectionMode.current
    var ready by rememberSaveable { mutableStateOf(inspecting) }
    val motion = LocalCineMotion.current
    LaunchedEffect(request) { if (request > 0) category = initial ?: categories.first() }
    LaunchedEffect(Unit) {
        if (!ready) delay(motion.ms(110).toLong())
        ready = true
    }
    val titles = remember(category, values) {
        val filtered = MockCatalog.films.filter {
            (category == categories.first() || it.category == category) &&
                (values[0].isEmpty() || it.genre == values[0]) && (values[1].isEmpty() || it.country == values[1]) &&
                (values[2].isEmpty() || it.year.toString() == values[2]) && (values[3].isEmpty() || it.language == values[3])
        }
        when (values[4]) {
            "Năm cũ nhất" -> filtered.sortedBy { it.year }
            "Tên A–Z" -> filtered.sortedBy { searchKey(it.title) }
            else -> filtered.sortedByDescending { it.year }
        }
    }
    FilmGrid(inset) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                CineTopBar("Khám phá", subtitle = "Duyệt tuyển tập theo sở thích")
                LazyRow(contentPadding = PaddingValues(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { name -> CineChip(name, category == name) { category = name } }
                }
                LazyRow(Modifier.padding(top = Space.sm), contentPadding = PaddingValues(horizontal = Space.edge),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm)) {
                    items(filterLabels.size) { index ->
                        CineChip(values[index].ifEmpty { filterLabels[index] }, values[index].isNotEmpty(),
                            trailingIcon = R.drawable.ic_down) { filter = index }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = Space.edge), verticalAlignment = Alignment.CenterVertically) {
                    CineText(if (ready) "${titles.size} phim" else "Đang chuẩn bị tuyển tập", Modifier.weight(1f),
                        style = CineType.labelLarge, color = LocalCineColors.current.onSurfaceVariant)
                    if (values.any { it.isNotEmpty() }) CineButton("Xóa bộ lọc", variant = CineButtonStyle.Plain) {
                        values = ArrayList(List(filterLabels.size) { "" })
                    }
                }
            }
        }
        if (!ready) items(6) {
            Box(Modifier.padding(horizontal = 6.dp).fillMaxWidth().aspectRatio(.69f).clip(Cuts.poster)
                .background(LocalCineColors.current.surfaceVariant))
        } else if (titles.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            CineEmpty(R.drawable.ic_filter, "Chưa có phim phù hợp", "Thử bỏ một bộ lọc hoặc xem tất cả danh mục.")
        } else items(titles, key = { it.id }) { film ->
            val token = "explore-${film.id}"
            CinePoster(film, token, Modifier.padding(horizontal = 6.dp), { detail(film, token) })
        }
    }
    if (filter in filterLabels.indices) CineSheet(filterLabels[filter], { filter = -1 }) {
        val index = filter
        LazyColumn(Modifier.heightIn(max = 380.dp)) {
            items(listOf("") + filterOptions[index]) { value ->
                CineChoiceRow(value.ifEmpty { if (index == 4) "Mặc định" else "Tất cả" }, values[index] == value) {
                    values = ArrayList(values).apply { this[index] = value }
                    filter = -1
                }
            }
        }
    }
}

@Composable
private fun FilmGrid(bottom: Dp, content: androidx.compose.foundation.lazy.grid.LazyGridScope.() -> Unit) {
    LazyVerticalGrid(GridCells.Adaptive(110.dp), Modifier.fillMaxSize().padding(horizontal = 8.dp),
        contentPadding = PaddingValues(bottom = bottom + 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
internal fun SearchScreen(state: PrototypeState, inset: Dp, detail: OpenFilm) {
    var query by rememberSaveable { mutableStateOf("") }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val matches = remember(query) { if (query.isBlank()) emptyList() else MockCatalog.films.filter { it.matches(query) } }
    fun submit(term: String) {
        query = term
        submitted = term.isNotBlank()
        state.record(term)
        focus.clearFocus()
    }
    FilmGrid(inset) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                CineTopBar("Tìm kiếm")
                CineSearchField(
                    value = query, onChange = { query = it; submitted = false }, onSearch = { submit(query) },
                    modifier = Modifier.padding(horizontal = Space.edge),
                )
                if (query.isBlank()) {
                    if (state.searches.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(start = Space.edge, end = 12.dp, top = 16.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            CineText("Tìm gần đây", Modifier.weight(1f), style = CineType.titleLarge)
                            CineButton("Xóa lịch sử", variant = CineButtonStyle.Plain, onClick = state::clearSearches)
                        }
                        state.searches.take(4).forEach { term ->
                            CineSettingRow(R.drawable.ic_clock, term, null) { submit(term) }
                        }
                    }
                    CineSectionTitle("Đang được tìm")
                    LazyRow(contentPadding = PaddingValues(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Metropolis", "Kinh dị", "Les Vampires", "Hoạt hình")) { word ->
                            CineChip(word, selected = false, role = Role.Button) { submit(word) }
                        }
                    }
                } else {
                    if (!submitted && matches.isNotEmpty()) {
                        LazyRow(contentPadding = PaddingValues(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(matches.take(4), key = { it.id }) { movie ->
                                CineChip(movie.original, selected = false, role = Role.Button) { submit(movie.original) }
                            }
                        }
                    }
                    if (matches.isNotEmpty()) CineSectionTitle("Kết quả tìm kiếm")
                }
            }
        }
        if (query.isNotBlank() && matches.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            CineEmpty(R.drawable.ic_search, "Chưa tìm thấy phim", "Thử một từ khóa ngắn hơn hoặc tìm theo tên gốc.")
        }
        items(matches, key = { it.id }) { film ->
            val token = "search-${film.id}"
            CinePoster(film, token, Modifier.padding(horizontal = 6.dp), {
                state.record(query)
                focus.clearFocus()
                detail(film, token)
            })
        }
    }
}
