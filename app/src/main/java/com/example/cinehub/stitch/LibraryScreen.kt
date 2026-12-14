package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import com.example.cinehub.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.withContext

internal enum class LibrarySection(val label: String, val icon: Int) {
    Saved("Danh sách", R.drawable.ic_follow),
    Favorite("Yêu thích", R.drawable.ic_heart),
    Resume("Xem tiếp", R.drawable.ic_play),
    History("Lịch sử", R.drawable.ic_clock);

    val showsGrid get() = this == Saved || this == Favorite
}

@Composable
internal fun LibraryScreen(
    catalog: Catalog, saved: List<String>, section: LibrarySection, change: (LibrarySection) -> Unit,
    open: OpenTitle, player: (Title, Int?) -> Unit, clearHistory: (String?) -> Unit, removeFavorite: (Title) -> Unit,
    changeStyle: ((LibraryStyle) -> Unit)? = null, discover: () -> Unit,
) {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val grid = rememberLazyGridState()
    val favoriteGrid = rememberLazyGridState()
    val watchlistList = rememberLazyListState()
    val favoritesList = rememberLazyListState()
    val resumeGrid = rememberLazyGridState()
    val historyGrid = rememberLazyGridState()
    val sections = LibrarySection.entries
    val pager = rememberPagerState(initialPage = section.ordinal) { sections.size }
    var pressedTab by remember { mutableStateOf<LibrarySection?>(null) }
    val selectedTab = pressedTab ?: sections[pager.currentPage]
    val currentSection by rememberUpdatedState(section)
    val onChange by rememberUpdatedState(change)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.drop(1).collectLatest { page ->
            val settled = sections[page]
            if (settled != currentSection) {
                withFrameNanos { }
                if (!pager.isScrollInProgress && pager.settledPage == page && settled != currentSection) onChange(settled)
            }
        }
    }
    LaunchedEffect(section) {
        try {
            if (pager.settledPage != section.ordinal || pager.targetPage != section.ordinal) {
                if (motion.enabled) {
                    pager.animateScrollToPage(section.ordinal, animationSpec = motion.indicatorSpring(leadingEdge = true))
                } else {
                    pager.scrollToPage(section.ordinal)
                }
            }
        } finally {
            if (pressedTab == section) pressedTab = null
        }
    }
    var newestFirst by rememberSaveable { mutableStateOf(false) }
    var previewStyle by rememberSaveable { mutableStateOf(LibraryStyle.Grid) }
    val libraryStyle = if (changeStyle == null) previewStyle else LocalAppearance.current.libraryStyle
    val chooseStyle = changeStyle ?: { selected: LibraryStyle -> previewStyle = selected }
    val gridView = libraryStyle != LibraryStyle.Compact
    var recentFirst by rememberSaveable { mutableStateOf(true) }
    var historyOptions by rememberSaveable { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val library by produceState<LibraryContent?>(null, catalog, saved, query, newestFirst, recentFirst) {
        val projected = projectLibrary(catalog, saved, query, newestFirst, recentFirst)
        withContext(Dispatchers.Main.immediate) { value = projected }
    }
    val loading = library == null || catalog.libraryLoading
    ScrollTabToStart(Tab.Library) { animate ->
        val activeGrid = when (section) {
            LibrarySection.Saved -> grid.takeIf { gridView }
            LibrarySection.Favorite -> favoriteGrid.takeIf { gridView }
            LibrarySection.History -> historyGrid
            LibrarySection.Resume -> resumeGrid
        }
        if (activeGrid != null) {
            if (activeGrid.layoutInfo.totalItemsCount > 0) {
                if (animate) activeGrid.animateScrollToItem(0) else activeGrid.scrollToItem(0)
            }
        } else {
            val list = if (section == LibrarySection.Favorite) favoritesList else watchlistList
            if (list.layoutInfo.totalItemsCount > 0) {
                if (animate) list.animateScrollToItem(0) else list.scrollToItem(0)
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar("Thư viện") {
            IconAction(CineHubIcons.selected(R.drawable.ic_search, searchVisible), "Tìm trong thư viện",
                { searchVisible = !searchVisible; if (!searchVisible) query = "" }, animateIcon = true)
        }
        if (searchVisible) LocalField(query, { query = it }, "Tìm trong thư viện")
        Row(Modifier.fillMaxWidth().padding(horizontal = CineSpace.small).selectableGroup().drawBehind {
            val gap = CineSpace.xs.toPx()
            val width = ((size.width - gap * (sections.size - 1)) / sections.size).coerceAtLeast(0f)
            val position = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, sections.lastIndex.toFloat())
            val center = width / 2 + (width + gap) * position
            val x = if (layoutDirection == LayoutDirection.Ltr) center else size.width - center
            val trackWidth = minOf(42.dp.toPx(), width)
            val line = 2.dp.toPx()
            drawRoundRect(palette.accent, Offset(x - trackWidth / 2, size.height - line),
                Size(trackWidth, line), CornerRadius(line / 2))
        },
            horizontalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
            sections.forEach { option ->
                val active = selectedTab == option
                val ink = motionColor(if (active) palette.accent else palette.mutedText, "Nhãn thẻ thư viện")
                Column(
                    Modifier.weight(1f).heightIn(min = 52.dp).clip(CineSpace.tab)
                        .selectable(active, role = Role.Tab) {
                            if (option != section) pressedTab = option
                            change(option)
                        }.padding(bottom = CineSpace.xs),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    CineHubIcons.AnimatedGlyph(CineHubIcons.selected(option.icon, active), ink, size = CineHubIcons.Small)
                    Text(option.label, CineType.labelSmall, ink, lines = 1, align = TextAlign.Center)
                }
            }
        }
        LibraryDivider()
        HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), key = { sections[it].name }) { page ->
            val visible = sections[page]
            Column(Modifier.fillMaxSize()) {
                if (catalog.sample) SampleLabel(Modifier.padding(horizontal = CineSpace.margin))
                if (visible.showsGrid) {
                    val favorite = visible == LibrarySection.Favorite
                    val films = if (favorite) library?.favorites.orEmpty() else library?.watchlist.orEmpty()
                    LibraryHeading(if (favorite) "Phim yêu thích" else "Phim đã lưu",
                        "${films.size} phim · ${if (newestFirst) "Năm mới nhất" else "Theo thứ tự lưu"}") {
                        IconAction(CineHubIcons.selected(R.drawable.ic_grid, gridView), "Hiển thị dạng lưới",
                            { chooseStyle(LibraryStyle.Grid) }, Modifier.semantics { selected = gridView },
                            tint = if (gridView) palette.accent else palette.mutedText, iconSize = CineHubIcons.Small)
                        IconAction(CineHubIcons.selected(R.drawable.ic_list, !gridView), "Hiển thị dạng danh sách",
                            { chooseStyle(LibraryStyle.Compact) }, Modifier.semantics { selected = !gridView },
                            tint = if (gridView) palette.mutedText else palette.accent, iconSize = CineHubIcons.Small)
                        IconAction(R.drawable.ic_filter,
                            if (newestFirst) "Sắp xếp theo thứ tự lưu" else "Sắp xếp theo năm mới nhất",
                            { newestFirst = !newestFirst }, tint = palette.mutedText, iconSize = CineHubIcons.Small)
                    }
                    if (library == null) {
                        CatalogLoading()
                    } else if (films.isEmpty()) {
                        EmptyState(if (favorite) R.drawable.ic_heart else R.drawable.ic_follow,
                            if (favorite) "Chưa có phim yêu thích" else "Danh sách xem đang trống",
                            if (favorite) "Thêm phim yêu thích từ trang chi tiết hoặc menu phim."
                            else "Lưu những phim và phim bộ bạn muốn xem sau.",
                            Modifier.fillMaxSize(), "Khám phá phim", discover)
                    } else {
                        LibraryCollection(films, libraryStyle, if (favorite) favoriteGrid else grid,
                            if (favorite) favoritesList else watchlistList, open, removeFavorite.takeIf { favorite },
                            active = pager.settledPage == page)
                    }
                } else {
                    val isHistory = visible == LibrarySection.History
                    val films = if (isHistory) library?.history.orEmpty() else library?.resume.orEmpty()
                    val mediaGrid = if (isHistory) historyGrid else resumeGrid
                    LibraryHeading(if (isHistory) "Gần đây" else "Đang xem",
                        if (loading) "Đang tải" else
                            "${films.size} phim · ${if (recentFirst) "Mới nhất" else "Cũ nhất"}") {
                        IconAction(R.drawable.ic_filter, if (recentFirst) "Sắp xếp cũ nhất" else "Sắp xếp mới nhất",
                            {
                                recentFirst = !recentFirst
                                mediaGrid.requestScrollToItem(0)
                            },
                            tint = palette.mutedText, iconSize = CineHubIcons.Small)
                        if (isHistory && catalog.history.isNotEmpty()) {
                            IconAction(R.drawable.ic_more, "Tùy chọn lịch sử", { historyOptions = true },
                                tint = palette.mutedText, iconSize = CineHubIcons.Small)
                        }
                    }
                    if (films.isNotEmpty() || loading) {
                        LibraryMediaGrid(films, mediaGrid, loading, active = pager.settledPage == page,
                            area = if (isHistory) MovieMenuArea.History else MovieMenuArea.Resume) { watch ->
                            if (isHistory) open(watch.title, null) else player(watch.title, watch.episode)
                        }
                    } else {
                        EmptyState(if (isHistory) R.drawable.ic_clock else R.drawable.ic_play,
                            if (isHistory) "Chưa có lịch sử xem" else "Không có phim đang xem dở",
                            if (isHistory) "Các phim và tập phim đã xem sẽ xuất hiện tại đây."
                            else "Phim bạn xem dở sẽ xuất hiện tại đây.",
                            Modifier.fillMaxSize(), "Khám phá phim", discover)
                    }
                }
            }
        }
    }
    Sheet("Tùy chọn lịch sử", { historyOptions = false }, visible = historyOptions) {
        Button("Xóa tất cả", { historyOptions = false; confirm = true }, icon = R.drawable.ic_trash, filled = false)
    }
    Sheet("Xóa lịch sử", { confirm = false }, visible = confirm) {
        Heading("Xóa lịch sử xem", modifier = Modifier.padding(vertical = CineSpace.gutter))
        Text("Xóa lịch sử và tiến độ xem đã lưu trên thiết bị này.")
        Row(Modifier.fillMaxWidth().padding(top = CineSpace.gutter), horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            Button("Hủy", { confirm = false }, Modifier.weight(1f), filled = false)
            Button("Xóa lịch sử", { clearHistory(null); confirm = false }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun LibraryHeading(title: String, detail: String, actions: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = CineSpace.margin, end = CineSpace.small),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = CineSpace.xs)) {
            Heading(title, CineType.label)
            Text(detail, CineType.labelSmall, LocalCinePalette.current.mutedText)
        }
        actions()
    }
}

@Composable
private fun LibraryDivider() {
    Spacer(Modifier.fillMaxWidth().height(.5.dp)
        .background(LocalCinePalette.current.surfaces.border.copy(alpha = .55f)))
}
