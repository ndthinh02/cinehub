package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.cinehub.R
import kotlin.random.Random

internal enum class HomeSectionLayout {
    HeroCarousel, ContinueWatching, PortraitRail, LandscapeRail, BentoGrid,
    FeaturedSpotlight, RankedList, MosaicGrid, CategoryTiles,
}

internal data class HomeSection(val group: MovieGroup, val layout: HomeSectionLayout)

internal object HomeFeedComposer {
    val genres = listOf(MovieGroup.Action, MovieGroup.Romance, MovieGroup.Horror, MovieGroup.ScienceFiction,
        MovieGroup.Period, MovieGroup.Animation)
    val countries = listOf(MovieGroup.Korea, MovieGroup.China, MovieGroup.Western, MovieGroup.Japan, MovieGroup.Thailand)

    private val lead = listOf(
        HomeSection(MovieGroup.Recent, HomeSectionLayout.PortraitRail),
        HomeSection(MovieGroup.Movies, HomeSectionLayout.LandscapeRail),
        HomeSection(MovieGroup.Featured, HomeSectionLayout.BentoGrid),
        HomeSection(MovieGroup.Series, HomeSectionLayout.PortraitRail),
        HomeSection(MovieGroup.Korea, HomeSectionLayout.MosaicGrid),
        HomeSection(MovieGroup.Cinema, HomeSectionLayout.FeaturedSpotlight),
        HomeSection(MovieGroup.China, HomeSectionLayout.PortraitRail),
        HomeSection(MovieGroup.Action, HomeSectionLayout.LandscapeRail),
        HomeSection(MovieGroup.Animation, HomeSectionLayout.BentoGrid),
        HomeSection(MovieGroup.Television, HomeSectionLayout.RankedList),
    )

    fun sections(mode: HomeLayout, seed: Int): List<HomeSection> {
        val remaining = MovieGroup.homeSections.filter { group -> lead.none { it.group == group } }
        val supplementary = if (mode == HomeLayout.Varied) remaining.shuffled(Random(seed)) else remaining
        val ordered = lead + supplementary.mapIndexed { index, group ->
            val layout = when (index % 3) {
                0 -> HomeSectionLayout.PortraitRail
                1 -> HomeSectionLayout.LandscapeRail
                else -> HomeSectionLayout.MosaicGrid
            }
            HomeSection(group, layout)
        }
        return ordered.map { section ->
            val layout = when (mode) {
                HomeLayout.Traditional -> HomeSectionLayout.PortraitRail
                HomeLayout.Compact -> when (section.layout) {
                    HomeSectionLayout.FeaturedSpotlight, HomeSectionLayout.BentoGrid -> HomeSectionLayout.LandscapeRail
                    HomeSectionLayout.MosaicGrid -> HomeSectionLayout.PortraitRail
                    else -> section.layout
                }
                HomeLayout.Cinematic -> when (section.group) {
                    MovieGroup.Featured -> HomeSectionLayout.FeaturedSpotlight
                    MovieGroup.Recent, MovieGroup.Series -> HomeSectionLayout.LandscapeRail
                    else -> section.layout
                }
                HomeLayout.Varied -> section.layout
            }
            section.copy(layout = layout)
        }
    }

    fun titles(
        sections: List<HomeSection>, catalog: Catalog, selected: TitleKind, hero: List<Title>,
    ): Map<MovieGroup, List<Title>> = buildMap {
        val seen = (hero + catalog.resume.map(WatchSample::title)).mapTo(mutableSetOf(), Title::id)
        sections.forEach { section ->
            val available = catalog.sections[section.group]?.titles.orEmpty().filter(selected::includes)
            val distinct = available.filterNot { it.id in seen }
            val minimum = when (section.layout) {
                HomeSectionLayout.BentoGrid, HomeSectionLayout.MosaicGrid, HomeSectionLayout.RankedList -> 3
                HomeSectionLayout.FeaturedSpotlight -> 1
                else -> 4
            }
            val titles = (distinct + available.filter { it.id in seen }.take((minimum - distinct.size).coerceAtLeast(0)))
                .take(if (section.layout == HomeSectionLayout.RankedList) 12 else 8)
            val shown = when (section.layout) {
                HomeSectionLayout.BentoGrid, HomeSectionLayout.MosaicGrid -> titles.take(3)
                HomeSectionLayout.FeaturedSpotlight -> titles.take(1)
                HomeSectionLayout.RankedList -> rank(titles).ifEmpty { titles }.take(5)
                else -> titles
            }
            seen.addAll(shown.map(Title::id))
            put(section.group, titles)
        }
    }

    fun rank(titles: List<Title>): List<Title> = titles.filter { it.tmdbRating != null }
        .sortedByDescending(Title::tmdbRating).take(5)

    fun recommendations(catalog: Catalog): List<Title> {
        val recent = catalog.history.take(5).map(WatchSample::title)
        val genres = recent.flatMap { it.genre.split(',') }.map(String::trim).filter(String::isNotEmpty).toSet()
        if (genres.isEmpty()) return emptyList()
        val watched = catalog.history.mapTo(hashSetOf()) { it.title.id }
        return catalog.titles.asSequence().filter { it.id !in watched }
            .filter { title -> title.genre.split(',').any { it.trim() in genres } }.take(8).toList()
    }
}

@Composable
internal fun HomeSectionRenderer(
    label: String, layout: HomeSectionLayout, titles: List<Title>, open: OpenTitle,
    play: (Title, Int?) -> Unit, reveal: ListReveal, revealKey: String, more: (() -> Unit)? = null,
) {
    if (titles.isEmpty()) return
    val ranked = if (layout == HomeSectionLayout.RankedList) HomeFeedComposer.rank(titles) else emptyList()
    val hasRanking = ranked.size >= 2
    Column(Modifier.fillMaxWidth().padding(horizontal = CineSpace.margin),
        verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
        SectionHeader(if (hasRanking) "$label · Điểm TMDB" else label, more)
        when (layout) {
            HomeSectionLayout.PortraitRail -> HomePortraitRail(label, titles, open)
            HomeSectionLayout.LandscapeRail -> HomeLandscapeRail(label, titles, open)
            HomeSectionLayout.BentoGrid -> {
                if (titles.size >= 3) HomeBento(label, titles, open) { reveal.modifier(revealKey, itemDelay = it * 38) }
                else HomeLandscapeRail(label, titles, open)
            }
            HomeSectionLayout.MosaicGrid -> {
                if (titles.size >= 3) HomeMosaic(label, titles, open) { reveal.modifier(revealKey, itemDelay = it * 38) }
                else HomePortraitRail(label, titles, open)
            }
            HomeSectionLayout.FeaturedSpotlight -> Box(reveal.modifier(revealKey)) { HomeSpotlight(label, titles.first(), open, play) }
            HomeSectionLayout.RankedList -> {
                if (hasRanking) Box(reveal.modifier(revealKey)) { HomeRanked(label, ranked, open) }
                else HomeLandscapeRail(label, titles, open)
            }
            else -> Unit
        }
    }
}

@Composable
private fun HomePortraitRail(label: String, titles: List<Title>, open: OpenTitle) {
    val appearance = LocalAppearance.current
    val state = rememberLazyListState()
    val reveal = rememberListReveal(state, label, horizontal = true)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth >= 600.dp -> columnsFor(maxWidth, appearance.density)
            maxWidth < 300.dp || appearance.density == PosterDensity.Large -> 2
            else -> 3
        }
        val width = with(LocalDensity.current) {
            ((constraints.maxWidth - CineSpace.gutter.roundToPx() * (columns - 1)) / columns)
                .coerceAtLeast(1).toDp()
        }
        LazyRow(
            state = state,
            horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter),
            flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Start),
        ) {
            items(titles, key = Title::id, contentType = { "portrait" }) { title ->
                Poster(title, open, Modifier.width(width).then(reveal.modifier(title.id)), section = label, editorial = true)
            }
        }
    }
}

@Composable
private fun HomeLandscapeRail(label: String, titles: List<Title>, open: OpenTitle) {
    val state = rememberLazyListState()
    val reveal = rememberListReveal(state, label, horizontal = true)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = (maxWidth * .76f).coerceAtMost(360.dp)
        LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
            items(titles, key = Title::id, contentType = { "landscape" }) { title ->
                Column(Modifier.width(width).then(reveal.modifier(title.id)), verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
                    EditorialArtwork(title, label, open, Modifier.fillMaxWidth().aspectRatio(16f / 9), landscape = true)
                    MovieTitleText(title)
                    MovieCardMetadata(title)
                }
            }
        }
    }
}

@Composable
private fun HomeBento(label: String, titles: List<Title>, open: OpenTitle, reveal: (Int) -> Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
        HomeCaptionCard(titles[0], label, open, Modifier.fillMaxWidth().then(reveal(0)), imageRatio = 2f, landscape = true)
        Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
            titles.drop(1).take(2).forEachIndexed { index, title ->
                key(title.id) {
                    HomeCaptionCard(title, label, open, Modifier.weight(1f).then(reveal(index + 1)), imageRatio = 1.35f, landscape = true)
                }
            }
        }
    }
}

@Composable
private fun HomeMosaic(label: String, titles: List<Title>, open: OpenTitle, reveal: (Int) -> Modifier) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
        HomeCaptionCard(titles[0], label, open, Modifier.weight(1.25f).then(reveal(0)), imageRatio = 2f / 3)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
            titles.drop(1).take(2).forEachIndexed { index, title ->
                key(title.id) {
                    HomeCaptionCard(title, label, open, Modifier.fillMaxWidth().then(reveal(index + 1)), imageRatio = 16f / 9, landscape = true)
                }
            }
        }
    }
}

@Composable
private fun HomeSpotlight(label: String, title: Title, open: OpenTitle, play: (Title, Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        EditorialArtwork(title, label, open, Modifier.fillMaxWidth().aspectRatio(16f / 9), landscape = true)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
            Column(Modifier.weight(1f)) {
                MovieTitleText(title, CineType.headline)
                Text(title.metadata, CineType.labelSmall, LocalCinePalette.current.mutedText, lines = 2)
            }
            Button("Xem", { play(title, null) }, icon = R.drawable.ic_play)
        }
    }
}

@Composable
private fun HomeRanked(label: String, titles: List<Title>, open: OpenTitle) {
    val palette = LocalCinePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        titles.forEachIndexed { index, title ->
            key(title.id) {
                val origin = "${LocalPosterArea.current}/$label/${title.id}"
                val interaction = movieItemInteraction(MovieTarget(title, origin)) { open(title, origin) }
                Row(Modifier.fillMaxWidth().then(interaction), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                    Text((index + 1).toString(), CineType.display, palette.accent, Modifier.width(30.dp))
                    Artwork(title.poster, Modifier.width(44.dp).aspectRatio(2f / 3)
                        .posterContinuity(origin).clip(posterCorners()), title.posterUrl)
                    Column(Modifier.weight(1f)) {
                        MovieTitleText(title)
                        Text("${title.year}  ·  TMDB ${"%.1f".format(java.util.Locale.US, title.tmdbRating)}",
                            CineType.labelSmall, palette.mutedText)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeCaptionCard(title: Title, label: String, open: OpenTitle, modifier: Modifier,
                            imageRatio: Float, landscape: Boolean = false) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
        EditorialArtwork(title, label, open, Modifier.fillMaxWidth().aspectRatio(imageRatio), landscape)
        MovieTitleText(title, CineType.body)
    }
}

@Composable
private fun EditorialArtwork(title: Title, section: String, open: OpenTitle, modifier: Modifier, landscape: Boolean) {
    val origin = "${LocalPosterArea.current}/$section/${title.id}"
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val item = movieItemInteraction(MovieTarget(title, origin), interactions) { open(title, origin) }
    Box(modifier.then(item)) {
        val artwork = Modifier.matchParentSize().posterContinuity(origin).pressMotion(pressed).clip(posterCorners())
        if (landscape) Artwork(title.backdrop.takeIf { it != 0 } ?: title.poster, artwork, title.backdropUrl ?: title.posterUrl)
        else Artwork(title.poster, artwork, title.posterUrl)
    }
}

@Composable
internal fun HomeCategoryTiles(label: String, groups: List<MovieGroup>, open: (MovieGroup) -> Unit) {
    val colors = LocalCinePalette.current.surfaces
    Column(Modifier.fillMaxWidth().padding(horizontal = CineSpace.margin),
        verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        SectionHeader(label)
        groups.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                row.forEach { group ->
                    val name = group.label.removePrefix("Phim ").replaceFirstChar { it.uppercase() }
                    Row(Modifier.weight(1f).heightIn(min = 52.dp).clip(CineSpace.card).background(colors.surface)
                        .action { open(group) }.padding(horizontal = CineSpace.gutter, vertical = CineSpace.small),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                        Text(name, CineType.body, modifier = Modifier.weight(1f))
                        Icon(R.drawable.ic_arrow, colors.secondaryText)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
