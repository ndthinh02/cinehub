package com.example.cinehub.mochy

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

internal typealias OpenFilm = (Film, String) -> Unit

@Composable
internal fun ReelHome(state: PrototypeState, openProfile: () -> Unit, open: OpenFilm, collection: (String) -> Unit) {
    val colors = LocalCineColors.current
    val featured = listOf("sintel", "metropolis", "general", "night").mapNotNull(MockCatalog::byId)
    val favoredGenres = MockCatalog.films.filter { it.id in state.favorites }.map { it.genre }.toSet()
    val recommended = MockCatalog.films.filter { it.genre in favoredGenres && it.id !in state.favorites }
        .ifEmpty { listOfNotNull(MockCatalog.byId("doa"), MockCatalog.byId("bunny"), MockCatalog.byId("phantom")) }
    ReelTitle("Trang chủ", openProfile)
    CineText("Chào, ${LocalMember.current}", style = ReelType.note, color = colors.onSurfaceVariant)
    Section("Phim nổi bật")
    Shelf(featured, "featured", open, wide = true)
    if (state.history.isNotEmpty()) {
        Section("Đang xem")
        state.history.take(2).forEach { item ->
            val key = "resume-${item.film.id}"
            Column(Modifier.clip(ArtworkShape).background(colors.surface).padding(bottom = 5.dp)) {
                FilmLine(item.film, key, "${if (item.film.episodes > 1) "Tập ${item.episode} · " else ""}${(item.progress * 100).toInt()}% đã xem") {
                    open(item.film, key)
                }
                CineProgress(item.progress, Modifier.fillMaxWidth().padding(horizontal = 8.dp))
            }
        }
    }
    Section("Mới cập nhật")
    Shelf(MockCatalog.recent.take(5), "recent", open)
    Section("Tuyển tập")
    CategoryGrid(listOf(
        Tile("Hoạt hình & phiêu lưu", "sintel", 0xFF294944),
        Tile("Đêm phim kinh điển", "caligari", 0xFF51404C),
    )) { collection(it) }
    Section(if (favoredGenres.isEmpty()) "Gợi ý cho bạn" else "Theo sở thích của bạn")
    Shelf(recommended, "for-you", open)
}

@Composable
private fun Shelf(films: List<Film>, group: String, open: OpenFilm, wide: Boolean = false) {
    val colors = LocalCineColors.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        items(films, key = { it.id }) { film ->
            val key = "$group-${film.id}"
            val width = if (wide) 116.dp else 96.dp
            Column(Modifier.width(width).reelPress(film.title) { open(film, key) },
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Poster(film, key, Modifier.fillMaxWidth().height(if (wide) 144.dp else 118.dp))
                CineText(film.title, style = ReelType.cell, maxLines = 1, overflow = TextOverflow.Ellipsis)
                CineText("${film.genre} · ${film.year}", style = ReelType.fine, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun Section(title: String) {
    CineText(title, Modifier.padding(top = 8.dp, bottom = 2.dp), style = ReelType.section)
}

internal data class Tile(val name: String, val art: String, val color: Long)
private val moods = listOf(
    Tile("Thư giãn", "bunny", 0xFF354A52), Tile("Phiêu lưu", "general", 0xFF544A30),
    Tile("Hồi hộp", "night", 0xFF4F3748), Tile("Hoài niệm", "metropolis", 0xFF414354),
    Tile("Bí ẩn", "doa", 0xFF3D475B), Tile("Giả tưởng", "sintel", 0xFF324B3F),
)
private val genres = listOf(
    Tile("Hoạt hình", "sintel", 0xFF39534A), Tile("Kinh dị", "caligari", 0xFF574048),
    Tile("Viễn tưởng", "metropolis", 0xFF3E4B59), Tile("Hài", "general", 0xFF535339),
    Tile("Trinh thám", "vampires", 0xFF52414E),
)
private val countries = listOf(
    Tile("Đức", "metropolis", 0xFF444C50), Tile("Hoa Kỳ", "doa", 0xFF4F4341),
    Tile("Hà Lan", "sintel", 0xFF405348), Tile("Nhật Bản", "namakura", 0xFF554742),
    Tile("Pháp", "vampires", 0xFF4B4256),
)

internal fun categoryFilms(label: String): List<Film> = MockCatalog.films.filter { film ->
    when (label) {
        "Thư giãn" -> film.id in setOf("bunny", "namakura", "general")
        "Phiêu lưu" -> film.id in setOf("sintel", "general", "vampires")
        "Hồi hộp" -> film.genre in setOf("Kinh dị", "Trinh thám")
        "Hoài niệm", "Đêm phim kinh điển" -> film.year < 1950
        "Bí ẩn" -> film.genre == "Trinh thám" || film.id == "caligari"
        "Giả tưởng" -> film.id in setOf("metropolis", "sintel")
        "Hoạt hình & phiêu lưu" -> film.genre == "Hoạt hình" || film.id == "general"
        else -> film.genre == label || film.country == label
    }
}

@Composable
private fun CategoryGrid(tiles: List<Tile>, select: (String) -> Unit) {
    tiles.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            row.forEach { tile ->
                val fill = Color(tile.color)
                Box(Modifier.weight(1f).height(63.dp).reelPress(tile.name) { select(tile.name) }.clip(ArtworkShape)
                    .background(Brush.horizontalGradient(listOf(fill, fill.copy(alpha = .68f))))) {
                    MockCatalog.byId(tile.art)?.let { film ->
                        Box(Modifier.align(Alignment.CenterEnd).offset(x = (-13).dp, y = 7.dp)
                            .size(39.dp, 55.dp).graphicsLayer { rotationZ = -12f }
                            .clip(RoundedTile).background(Color(0xFF151515))) {
                            Art(movieArt(film), Modifier.fillMaxSize().graphicsLayer { alpha = .48f })
                        }
                        Art(movieArt(film), Modifier.align(Alignment.CenterEnd).offset(x = 1.dp, y = 6.dp)
                            .size(42.dp, 58.dp).graphicsLayer { rotationZ = 14f }.clip(RoundedTile))
                    }
                    Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(.72f)
                        .background(Brush.horizontalGradient(listOf(fill, fill.copy(alpha = .88f), Color.Transparent))),
                        contentAlignment = Alignment.CenterStart) {
                        CineText(tile.name, Modifier.padding(start = 10.dp, end = 12.dp),
                            style = ReelType.cell, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

private val RoundedTile = androidx.compose.foundation.shape.RoundedCornerShape(5.dp)

@Composable
internal fun ReelSearch(state: PrototypeState, onProfile: () -> Unit, open: OpenFilm) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    ReelTitle("Tìm kiếm", onProfile)
    ReelField(query, { query = it; category = "" }, "Tìm phim, thể loại, quốc gia") {
        state.record(query)
        focus.clearFocus()
    }
    if (query.isBlank() && category.isEmpty()) {
        Section("Tâm trạng & khoảnh khắc")
        CategoryGrid(moods) { category = it }
        Section("Thể loại")
        CategoryGrid(genres) { category = it }
        Section("Quốc gia")
        CategoryGrid(countries) { category = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CineText("Tìm kiếm gần đây", Modifier.weight(1f), style = ReelType.section)
            if (state.searches.isNotEmpty()) ReelAction("Xóa") { state.clearSearches() }
        }
        if (state.searches.isEmpty()) Muted("Các từ khóa đã tìm sẽ xuất hiện ở đây.")
        state.searches.forEach { term ->
            ReelRow(term, icon = R.drawable.ic_clock) { query = term; state.record(term) }
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CineText(category.ifEmpty { "Kết quả" }, Modifier.weight(1f), style = ReelType.section)
            if (category.isNotEmpty()) ReelAction("Bỏ lọc") { category = "" }
        }
        val films = if (category.isEmpty()) MockCatalog.films.filter { it.matches(query) } else categoryFilms(category)
        if (films.isEmpty()) Muted("Không tìm thấy phim phù hợp.")
        films.forEach { film ->
            val key = "search-${film.id}"
            FilmLine(film, key) { state.record(query); focus.clearFocus(); open(film, key) }
        }
    }
}

@Composable
internal fun ReelLibrary(state: PrototypeState, data: ReelData, profile: () -> Unit, open: OpenFilm, manage: () -> Unit, collection: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("Tất cả") }
    val colors = LocalCineColors.current
    ReelTitle("Thư viện", profile)
    ReelField(query, { query = it }, "Tìm trong thư viện")
    val tabs = listOf("Tất cả", "Yêu thích", "Đang xem", "Theo dõi", "Lịch sử")
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        tabs.forEach { label ->
            val selected = filter == label
            Box(Modifier.heightIn(min = 42.dp).reelPress(label, role = androidx.compose.ui.semantics.Role.Tab) { filter = label },
                contentAlignment = Alignment.Center) {
                CineText(label, Modifier.clip(CircleShape)
                    .background(if (selected) colors.surfaceContainerHigh else colors.surface)
                    .padding(horizontal = 10.dp, vertical = 6.dp), style = ReelType.fine,
                    color = if (selected) colors.primary else colors.onSurfaceVariant)
            }
        }
    }
    if (filter == "Tất cả" && query.isBlank()) {
        Section("Bộ sưu tập cá nhân")
        ReelRow("Bộ sưu tập của tôi", "${data.collection.size} phim · Lưu trên thiết bị", R.drawable.ic_shelf) {
            collection("Bộ sưu tập của tôi")
        }
        ReelRow("Quản lý dữ liệu", "Lịch sử xem và tìm kiếm", R.drawable.ic_storage, manage)
    }
    val history = state.history.associateBy { it.film.id }
    val ids = when (filter) {
        "Yêu thích" -> state.favorites
        "Đang xem" -> state.history.filter { it.progress in .0001f..<.99f }.map { it.film.id }
        "Theo dõi" -> state.following
        "Lịch sử" -> history.keys.toList()
        else -> (history.keys + state.favorites + state.following + data.collection).toList()
    }
    val films = ids.mapNotNull(MockCatalog::byId).filter { it.matches(query) }
    Section(if (filter == "Tất cả") "Phim đã lưu" else filter)
    if (films.isEmpty()) Muted("Chưa có phim phù hợp trong mục này.")
    films.forEach { film ->
        val key = "library-${film.id}"
        val item = history[film.id]
        val subtitle = if (item == null) film.genre else "${if (film.episodes > 1) "Tập ${item.episode} · " else ""}${(item.progress * 100).toInt()}% đã xem"
        FilmLine(film, key, subtitle) { open(film, key) }
    }
}

@Composable
internal fun Muted(text: String) {
    CineText(text, style = ReelType.note, color = LocalCineColors.current.onSurfaceVariant)
}
