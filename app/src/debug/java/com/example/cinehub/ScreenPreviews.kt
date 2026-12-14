package com.example.cinehub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cinehub.ui.design.CineTheme
import com.example.cinehub.ui.design.CineWordmark
import com.example.cinehub.ui.design.LocalCineColors
import com.example.cinehub.ui.screens.*

@Composable
private fun PreviewFrame(content: @Composable (PrototypeState) -> Unit) {
    val state = remember { PrototypeState() }
    CineTheme(state.look) {
        Box(Modifier.fillMaxSize().background(LocalCineColors.current.background)) { content(state) }
    }
}

private val openFilm: OpenFilm = { _, _ -> }
private val startFilm: StartFilm = { _, _, _ -> }

@Preview(name = "01 Splash", widthDp = 393, heightDp = 852)
@Composable private fun SplashPreview() = PreviewFrame {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CineWordmark() }
}

@Preview(name = "02 Trang chủ", widthDp = 393, heightDp = 852)
@Composable private fun HomePreview() = PreviewFrame {
    HomeScreen(it.history, 0.dp, openFilm, startFilm, {}, {}, {}, true)
}

@Preview(name = "03 Khám phá", widthDp = 393, heightDp = 852)
@Composable private fun ExplorePreview() = PreviewFrame { ExploreScreen(0.dp, null, 0, openFilm) }

@Preview(name = "04 Chi tiết phim", widthDp = 393, heightDp = 852)
@Composable private fun DetailPreview() = PreviewFrame {
    DetailScreen(MockCatalog.spotlight, null, it, 0.dp, openFilm, startFilm) {}
}

@Preview(name = "05 Tìm kiếm", widthDp = 393, heightDp = 852)
@Composable private fun SearchPreview() = PreviewFrame { SearchScreen(it, 0.dp, openFilm) }

@Preview(name = "06 Trình phát", widthDp = 852, heightDp = 393)
@Composable private fun PlayerPreview() = PreviewFrame {
    val example = remember { PrototypeState().apply { open(MockCatalog.films.last(), 2) } }
    PlayerScreen(example, {}, {})
}

@Preview(name = "07 Thư viện", widthDp = 393, heightDp = 852)
@Composable private fun LibraryPreview() = PreviewFrame { LibraryScreen(it, 0.dp, openFilm, startFilm) {} }

@Preview(name = "08 Thông báo", widthDp = 393, heightDp = 852)
@Composable private fun NoticesPreview() = PreviewFrame { NotificationsScreen(it, 0.dp, openFilm) {} }

@Preview(name = "09 Cài đặt", widthDp = 393, heightDp = 852)
@Composable private fun SettingsPreview() = PreviewFrame { SettingsScreen(it, 0.dp, {}, {}) }

@Preview(name = "10 Giao diện", widthDp = 393, heightDp = 852)
@Composable private fun AppearancePreview() = PreviewFrame { AppearanceScreen(it.look, it::updateLook, 0.dp) {} }

