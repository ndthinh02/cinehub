package com.example.cinehub

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import com.example.cinehub.stitch.*

@Preview(name = "CINEHUB · Tìm kiếm", widthDp = 393, heightDp = 850)
@Composable
private fun CineSearchPreview() {
    val appearance = Appearance(motion = false)
    val catalog = remember {
        Catalog(genresFromProvider = listOf(
            MovieFacet("hai-huoc", "Hài hước"), MovieFacet("tinh-cam", "Tình cảm"),
            MovieFacet("hanh-dong", "Hành động"), MovieFacet("kinh-di", "Kinh dị"),
            MovieFacet("vien-tuong", "Viễn tưởng"),
        ), countriesFromProvider = listOf(MovieFacet("viet-nam", "Việt Nam"), MovieFacet("han-quoc", "Hàn Quốc"),
            MovieFacet("trung-quoc", "Trung Quốc"), MovieFacet("nhat-ban", "Nhật Bản"),
            MovieFacet("thai-lan", "Thái Lan"), MovieFacet("an-do", "Ấn Độ"), MovieFacet("phap", "Pháp")))
    }
    CineHubTheme(appearance) {
        SearchTheme {
            CompositionLocalProvider(LocalBottomChromeInset provides 76.dp) {
                Box(Modifier.fillMaxSize()) {
                    SearchScreen(catalog, { _, _ -> }, null, remember { CatalogPages() }, emptyList(), emptyList(),
                        null, {}, {}, {}, {}, {}, {}, remember { SearchViewModel(SavedStateHandle()) }, "", {})
                    BottomNav(Tab.Search, {}, floating = true, Modifier.align(Alignment.BottomCenter), searchStyle = true)
                }
            }
        }
    }
}
