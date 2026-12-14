package com.example.cinehub.stitch

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class IntroPage(val title: String, val description: String)

private val introPages = listOf(
    IntroPage("Điện ảnh, Tinh tế.", "Khám phá phim lẻ và phim bộ trong một không gian dành cho điện ảnh."),
    IntroPage("Tuyển chọn cho người sành phim.", "Tìm phim theo thể loại, quốc gia hoặc từ khóa tiếng Việt."),
    IntroPage("Giao diện theo sở thích.", "Chọn chủ đề, màu nhấn và cỡ chữ phù hợp với cách bạn xem."),
)

@Composable
internal fun OnboardingScreen(@DrawableRes backdrop: Int?, finish: () -> Unit) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val motion = LocalAppearance.current.motion
    val pager = rememberPagerState { introPages.size }
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
        val artworkHeight = minOf(maxHeight * .73f, 580.dp)
        Box(Modifier.fillMaxWidth().height(artworkHeight)) {
            if (backdrop != null) Artwork(backdrop, Modifier.matchParentSize())
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .72f),
                        .33f to Color.Black.copy(alpha = .28f),
                        .62f to colors.background.copy(alpha = .54f),
                        1f to colors.background,
                    ),
                ),
            )
        }
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            val availableHeight = maxHeight
            Column(
                Modifier.align(Alignment.TopCenter).widthIn(max = 560.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).heightIn(min = availableHeight)
                    .padding(start = CineSpace.margin, end = CineSpace.margin, top = CineSpace.small, bottom = CineSpace.section),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("CINEHUB", CineType.headline, Color.White)
                    Box(
                        Modifier.heightIn(min = CineSpace.touch).widthIn(min = CineSpace.touch)
                            .action(CineSpace.pill, onClick = finish),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Bỏ qua", CineType.labelSmall, Color.White,
                            Modifier.background(Color.Black.copy(alpha = .66f), CineSpace.pill)
                                .border(CineSpace.line, Color.White.copy(alpha = .3f), CineSpace.pill)
                                .padding(horizontal = CineSpace.gutter, vertical = CineSpace.small),
                        )
                    }
                }
                Column(Modifier.padding(top = CineSpace.large)) {
                    if (backdrop != null) SampleLabel(Modifier.padding(bottom = CineSpace.small))
                    HorizontalPager(pager, Modifier.fillMaxWidth()) { index ->
                        val page = introPages[index]
                        Column(verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                            Heading(page.title, CineType.display)
                            Text(page.description, CineType.bodyLarge, colors.secondaryText)
                        }
                    }
                    Row(Modifier.selectableGroup().padding(vertical = CineSpace.small)) {
                        introPages.indices.forEach { index ->
                            val selected = pager.currentPage == index
                            Box(
                                Modifier.size(CineSpace.touch).clip(CineSpace.pill)
                                    .selectable(selected, role = Role.Tab) {
                                        scope.launch {
                                            if (motion) pager.animateScrollToPage(index) else pager.scrollToPage(index)
                                        }
                                    }.semantics { contentDescription = "Trang ${index + 1}" },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Box(Modifier.width(if (selected) 24.dp else 6.dp).height(6.dp)
                                    .background(if (selected) palette.accent else palette.mutedText, CineSpace.pill))
                            }
                        }
                    }
                    Button("Bắt đầu xem", finish, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
