package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.R

internal fun libraryGenres(genres: String): String =
    genres.split(',').map(String::trim).filter(String::isNotEmpty)
        .distinctBy(String::lowercase).take(2).joinToString(", ")

internal fun libraryPosterColumns(width: Dp, fontScale: Float): Int {
    val minimum = 88.dp * fontScale.coerceAtLeast(1f)
    val available = width - CineSpace.margin * 2 - CineSpace.gutter * 2
    return if (available >= minimum * 3) 3 else 2
}

@Composable
internal fun LibraryCollection(
    titles: List<Title>, style: LibraryStyle, gridState: LazyGridState, listState: LazyListState,
    open: OpenTitle, removeFavorite: ((Title) -> Unit)?, active: Boolean,
) {
    if (style != LibraryStyle.Compact) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cinematic = style == LibraryStyle.Cinematic
            val columns = if (cinematic) 2 else libraryPosterColumns(maxWidth, LocalDensity.current.fontScale)
            TitleGrid(titles, columns, open, gridState, alignLabels = true, landscape = cinematic,
                active = active, animateEntrance = false)
        }
    } else {
        val reveal = rememberListReveal(listState, active = active, animateEntrance = false)
        LazyColumn(Modifier.fillMaxSize(), state = listState,
            contentPadding = PaddingValues(start = CineSpace.margin, end = CineSpace.margin,
                top = CineSpace.small, bottom = CineSpace.gutter + LocalBottomChromeInset.current),
            verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            items(titles, key = Title::id, contentType = { "library-film" }) { title ->
                val origin = "library/list/${title.id}"
                val interactions = remember { MutableInteractionSource() }
                val pressed by interactions.collectIsPressedAsState()
                val item = movieItemInteraction(MovieTarget(title, origin), interactions) { open(title, origin) }
                Row(Modifier.fillMaxWidth().then(reveal.modifier(title.id)).then(item),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                    Artwork(title.poster, Modifier.width(56.dp).aspectRatio(2f / 3).posterContinuity(origin)
                        .pressMotion(pressed).clip(posterCorners()), title.posterUrl)
                    Column(Modifier.weight(1f)) {
                        MovieTitleText(title, CineType.label, lines = 2)
                        MovieCardMetadata(title, alignRows = true)
                    }
                    if (removeFavorite != null) FavoriteRemove(title) { removeFavorite(title) }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRemove(title: Title, remove: () -> Unit) {
    IconAction(R.drawable.ic_heart, "Bỏ yêu thích ${title.name}", remove,
        Modifier.drawBehind { drawCircle(Color.Black.copy(alpha = .75f), radius = 14.dp.toPx()) },
        tint = Color.White, iconSize = CineHubIcons.ExtraSmall)
}

@Composable
internal fun LibraryMediaGrid(
    watches: List<WatchSample>, state: LazyGridState, loading: Boolean, active: Boolean,
    area: MovieMenuArea, open: (WatchSample) -> Unit,
) {
    val reveal = rememberListReveal(state, active = active && !loading, animateEntrance = false)
    val placeholder = LocalCinePalette.current.surfaces.surface
    val groups = remember(watches, area) {
        if (area == MovieMenuArea.History) {
            watches.groupBy { watch -> watch.watchedAt.takeIf { it > 0 }?.let(::viewingDate) }
        } else mapOf(null to watches)
    }
    LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), state = state,
        contentPadding = PaddingValues(start = CineSpace.margin, end = CineSpace.margin,
            top = CineSpace.small, bottom = CineSpace.gutter + LocalBottomChromeInset.current),
        horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter),
        verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
        if (loading) {
            items(2, key = { "skeleton-$it" }) { Box(Modifier.fillMaxWidth().aspectRatio(16f / 9).background(placeholder, CineSpace.tab)) }
        } else {
            groups.forEach { (date, entries) ->
                if (date != null) item(key = "history-date:$date", span = { GridItemSpan(maxLineSpan) }, contentType = "date") {
                    Heading(date, CineType.labelSmall)
                }
                items(entries, key = { it.title.id }, contentType = { "library-media" }) { watch ->
                    LibraryMediaCard(watch, area, Modifier.fillMaxWidth().then(reveal.modifier(watch.title.id))) {
                        open(watch)
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryMediaCard(watch: WatchSample, area: MovieMenuArea, modifier: Modifier, open: () -> Unit) {
    val title = watch.title
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val item = movieItemInteraction(MovieTarget(title, episode = watch.episode, area = area), interactions, open)
    val duration = if (watch.durationMs > 0) playerTime(watch.durationMs) else title.durationLabel
    val progress = watch.progress.coerceIn(0f, 1f)
    Box(modifier.aspectRatio(16f / 9).pressMotion(pressed).clip(CineSpace.tab)
        .then(item)
        .semantics { stateDescription = watch.label }) {
        WatchBackdrop(title, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Black.copy(alpha = .26f), .34f to Color.Transparent,
            .58f to Color.Black.copy(alpha = .72f), 1f to Color.Black.copy(alpha = .95f))))
        Row(Modifier.align(Alignment.TopStart).padding(CineSpace.xs),
            horizontalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
            watch.episode?.takeIf { it > 0 }?.let { MediaBadge("Tập $it") }
            when {
                watch.nextEpisode -> MediaBadge("Tiếp theo")
                area == MovieMenuArea.Resume && watch.durationMs > 0 -> {
                    val minutes = ((watch.durationMs - watch.positionMs).coerceAtLeast(0) + 59_999) / 60_000
                    MediaBadge("Còn ${minutes}p")
                }
                duration != null -> MediaBadge(duration)
            }
        }
        MovieTitleText(title, CineType.labelSmall, Color.White,
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .padding(start = CineSpace.small, end = CineSpace.small, bottom = CineSpace.small), lines = 2)
        if (watch.durationMs > 0 || progress > 0f) {
            Progress(progress, Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) })
        }
    }
}

private fun viewingDate(timestamp: Long): String =
    java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, java.util.Locale.forLanguageTag("vi"))
        .format(java.util.Date(timestamp))

@Composable
private fun MediaBadge(label: String) {
    Text(label, CineType.micro, Color.White,
        Modifier.background(Color.Black.copy(alpha = .78f), CineSpace.pill)
            .padding(horizontal = CineSpace.xs, vertical = 2.dp), lines = 1)
}
