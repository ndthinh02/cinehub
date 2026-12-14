package com.example.cinehub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

private val collections = listOf("Tiếp tục xem", "Yêu thích", "Đang theo dõi", "Lịch sử xem")

@Composable
internal fun LibraryScreen(state: PrototypeState, inset: Dp, detail: OpenFilm, play: StartFilm, settings: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var managing by rememberSaveable { mutableStateOf(false) }
    val filmList = when (selected) {
        1 -> state.favorites.mapNotNull(MockCatalog::byId)
        2 -> state.following.mapNotNull(MockCatalog::byId)
        else -> emptyList()
    }
    val history = if (selected == 0) state.history.filter { it.progress < 1f } else state.history
    fun remove(film: Film) {
        when (selected) {
            1 -> state.toggleFavorite(film)
            2 -> state.toggleFollow(film)
            else -> state.removeHistory(film)
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = inset + Space.xl)) {
        item {
            CineTopBar("Thư viện", subtitle = "Tuyển tập của bạn", trailing = {
                CineIconButton(R.drawable.ic_settings, "Cài đặt", onClick = settings)
            })
            LazyRow(Modifier.selectableGroup(), contentPadding = PaddingValues(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(collections.size) { index ->
                    CineChip(collections[index], index == selected, role = Role.Tab) { selected = index }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = Space.edge, end = 12.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CineText(collections[selected], Modifier.weight(1f), style = CineType.titleLarge)
                CineButton(if (managing) "Xong" else "Quản lý", variant = CineButtonStyle.Tonal, pressHaptic = false) {
                    managing = !managing
                }
            }
        }
        if (selected == 0 || selected == 3) {
            if (history.isEmpty()) item {
                CineEmpty(R.drawable.ic_clock, "Chưa có phim đã xem", "Phim mở trong trình phát mô phỏng sẽ xuất hiện tại đây.")
            }
            items(history, key = { it.film.id }) { viewing ->
                Row(Modifier.padding(horizontal = Space.edge, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    CineWatchCard(viewing, Modifier.weight(1f)) { play(viewing.film, viewing.episode, false) }
                    if (managing) CineIconButton(R.drawable.ic_close, "Xóa ${viewing.film.title}") { remove(viewing.film) }
                }
            }
        } else {
            if (filmList.isEmpty()) item {
                CineEmpty(if (selected == 1) R.drawable.ic_heart else R.drawable.ic_follow, "Danh sách đang trống",
                    if (selected == 1) "Chạm Yêu thích trong trang chi tiết để lưu phim." else "Chạm Theo dõi trong trang chi tiết để thêm phim.")
            }
            items(filmList, key = { it.id }) { film ->
                val token = "library-$selected-${film.id}"
                Row(Modifier.fillMaxWidth().padding(horizontal = Space.edge, vertical = 5.dp).heightIn(min = 76.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).cinePress({ detail(film, token) }, shape = Cuts.poster),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Art(film.poster, Modifier.size(52.dp, 72.dp).artMorph(token).clip(Cuts.poster))
                        Column {
                            CineText(film.title, style = CineType.titleMedium)
                            CineText("${film.year} · ${film.genre}", color = LocalCineColors.current.onSurfaceVariant)
                        }
                    }
                    if (managing) CineIconButton(R.drawable.ic_close, "Xóa ${film.title}") { remove(film) }
                }
            }
        }
    }
}
