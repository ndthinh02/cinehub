package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.cinehub.R
import com.example.cinehub.searchKey

internal data class Mood(val name: String, val genreSlug: String)
internal data class BrowseTile(val key: String, val name: String, val target: CatalogBrowse, val art: List<Title> = emptyList())

internal data class SearchBrowseTiles(
    val moods: List<BrowseTile>, val genres: List<BrowseTile>, val countries: List<BrowseTile>, val years: List<BrowseTile>,
)

private const val SearchGenrePreviewCount = 4
private const val SearchCountryPreviewCount = 6
private val featuredCountries = listOf("viet-nam", "han-quoc", "trung-quoc", "nhat-ban", "thai-lan", "an-do")
private val filmMoods = listOf(
    Mood("Thư giãn", "hai-huoc"), Mood("Cảm xúc", "tinh-cam"), Mood("Kịch tính", "hanh-dong"),
    Mood("Cả nhà cùng xem", "gia-dinh"), Mood("Phiêu lưu", "phieu-luu"), Mood("Hồi hộp", "kinh-di"),
    Mood("Thoát khỏi thực tại", "vien-tuong"), Mood("Câu chuyện sâu lắng", "chinh-kich"),
)

@Composable
private fun rememberSearchGenreTiles(catalog: Catalog): List<BrowseTile> =
    remember(catalog.genresFromProvider, catalog.titles) {
        val genreFacets = catalog.genresFromProvider.ifEmpty { catalog.genres.filter(String::isNotBlank).map { MovieFacet(it, it) } }
        val artwork = mutableMapOf<String, MutableList<Title>>()
        catalog.titles.filter { it.posterUrl != null || it.poster != 0 }.forEach { title ->
            title.genre.split(',').forEach { genre ->
                val images = artwork.getOrPut(searchKey(genre)) { mutableListOf() }
                if (images.size < 2 && images.none { it.id == title.id }) images.add(title)
            }
        }
        genreFacets.map { facet ->
            BrowseTile("genre-${facet.slug}", facet.name, CatalogBrowse(genre = facet.slug),
                artwork[searchKey(facet.name)].orEmpty())
        }
    }

@Composable
private fun rememberSearchCountryTiles(catalog: Catalog): List<BrowseTile> =
    remember(catalog.countriesFromProvider, catalog.countries) {
        val countryFacets = catalog.countriesFromProvider.ifEmpty { catalog.countries.filter(String::isNotBlank).map { MovieFacet(it, it) } }
        countryFacets.distinctBy(MovieFacet::slug).map { facet ->
            BrowseTile("country-${facet.slug}", facet.name, CatalogBrowse(country = facet.slug))
        }
    }

@Composable
internal fun rememberSearchBrowseTiles(catalog: Catalog, years: List<Int>): SearchBrowseTiles {
    val genreTiles = rememberSearchGenreTiles(catalog)
    val countryTiles = rememberSearchCountryTiles(catalog)
    return remember(genreTiles, countryTiles, catalog.titles, years) {
        val yearTiles = years.ifEmpty { catalog.titles.map(Title::year) }
            .filter { it > 0 }
            .distinct()
            .sortedDescending()
            .take(6)
            .map { BrowseTile("year-$it", it.toString(), CatalogBrowse(year = it)) }
        val bySlug = genreTiles.associateBy { searchKey(it.target.genre).replace(' ', '-') }
        val moods = filmMoods.mapNotNull { mood ->
            bySlug[mood.genreSlug]?.copy(key = "mood-${mood.genreSlug}", name = mood.name)
        }
        SearchBrowseTiles(moods, genreTiles, countryTiles, yearTiles)
    }
}

@Composable
internal fun SearchGenresScreen(catalog: Catalog, back: () -> Unit, browse: (CatalogBrowse) -> Unit) {
    SearchFacetScreen("Thể loại", "search-all-genres", rememberSearchGenreTiles(catalog), back, browse)
}

@Composable
internal fun SearchCountriesScreen(catalog: Catalog, back: () -> Unit, browse: (CatalogBrowse) -> Unit) {
    SearchFacetScreen("Quốc gia", "search-all-countries", rememberSearchCountryTiles(catalog), back, browse)
}

@Composable
private fun SearchFacetScreen(label: String, tag: String, tiles: List<BrowseTile>,
                              back: () -> Unit, browse: (CatalogBrowse) -> Unit) {
    val list = rememberLazyGridState()
    val reveal = rememberListReveal(list)
    Column(Modifier.fillMaxSize()) {
        TopBar(label, back)
        if (tiles.isEmpty()) {
            val subject = label.lowercase()
            EmptyState(R.drawable.ic_compass, "Chưa có $subject", "Danh mục $subject sẽ xuất hiện tại đây.",
                Modifier.fillMaxSize())
        } else {
            LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize().testTag(tag), state = list,
                contentPadding = PaddingValues(CineSpace.margin),
                verticalArrangement = Arrangement.spacedBy(CineSpace.gutter),
                horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                addBrowseRows(tag, null, tiles, reveal, browse)
            }
        }
    }
}

internal fun LazyGridScope.searchCatalogSections(
    tiles: SearchBrowseTiles, reveal: ListReveal, browse: (CatalogBrowse) -> Unit, showAllGenres: () -> Unit,
    showAllCountries: () -> Unit,
) {
    addBrowseRows("mood", "Theo tâm trạng", tiles.moods, reveal, browse)
    addBrowseRows("genre", "Thể loại", tiles.genres.take(SearchGenrePreviewCount), reveal, browse,
        more = showAllGenres.takeIf { tiles.genres.size > SearchGenrePreviewCount })
    val byCountry = tiles.countries.associateBy { searchKey(it.target.country).replace(' ', '-') }
    val countryPreview = (featuredCountries.mapNotNull(byCountry::get) + tiles.countries)
        .distinctBy(BrowseTile::key).take(SearchCountryPreviewCount)
    addBrowseRows("country", "Quốc gia", countryPreview, reveal, browse,
        more = showAllCountries.takeIf { tiles.countries.size > SearchCountryPreviewCount })
    addBrowseRows("year", "Năm phát hành", tiles.years, reveal, browse)
    addBrowseRows("type", "Loại phim", listOf(MovieGroup.Movies, MovieGroup.Series, MovieGroup.Animation, MovieGroup.All).map {
        BrowseTile("type-${it.name}", it.label, CatalogBrowse(it))
    }, reveal, browse)
}

private fun LazyGridScope.addBrowseRows(
    section: String, label: String?, tiles: List<BrowseTile>, reveal: ListReveal, browse: (CatalogBrowse) -> Unit,
    more: (() -> Unit)? = null,
) {
    if (tiles.isEmpty()) return
    if (label != null) item("section-$section", span = { GridItemSpan(maxLineSpan) }, contentType = "search-section") {
        if (more == null) Heading(label, CineType.section, reveal.modifier("section-$section"))
        else Box(reveal.modifier("section-$section")) { SectionHeader(label, more) }
    }
    itemsIndexed(tiles, key = { _, tile -> tile.key }, contentType = { _, _ -> "browse-tile" }) { index, tile ->
        if (tile.target.country.isNotBlank()) {
            CountryCard(tile, reveal.modifier(tile.key)) { browse(tile.target) }
        } else MoodCard(tile, index, reveal.modifier(tile.key)) { browse(tile.target) }
    }
}

@Composable
private fun CountryCard(tile: BrowseTile, modifier: Modifier, open: () -> Unit) {
    val palette = LocalCinePalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val flag = remember(tile.target.country) { searchCountryFlag(tile.target.country) }
    val fill = if (palette.light) palette.surfaces.elevated else palette.surfaces.surface
    Row(modifier.fillMaxWidth().heightIn(min = 80.dp).pressMotion(pressed)
        .clip(SearchPill).background(fill)
        .action(SearchPill, interactionSource = interaction, onClick = open).padding(CineSpace.gutter),
        horizontalArrangement = Arrangement.spacedBy(CineSpace.small), verticalAlignment = Alignment.CenterVertically) {
        Text(tile.name, CineType.label, modifier = Modifier.weight(1f), lines = 2)
        if (flag != null) {
            Image(painterResource(flag), contentDescription = null,
                modifier = Modifier.size(42.dp, 30.dp).clip(CineSpace.tab), contentScale = ContentScale.Fit)
        } else Icon(R.drawable.ic_language, palette.mutedText, Modifier.size(CineHubIcons.Small))
    }
}

@Composable
internal fun MoodCard(tile: BrowseTile, index: Int, modifier: Modifier = Modifier, open: () -> Unit) {
    val palette = LocalCinePalette.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val accent = AccentTone.entries[(tile.key.hashCode() and Int.MAX_VALUE) % AccentTone.entries.size]
    val ink = paletteFor(palette.mode, accent).accent
    val fill = Brush.linearGradient(listOf(lerp(palette.surfaces.surface, ink, .12f),
        lerp(palette.surfaces.surface, ink, if (index % 2 == 0) .30f else .24f)))
    BoxWithConstraints(
        modifier.fillMaxWidth().pressMotion(pressed).heightIn(min = 80.dp).clip(SearchPill).background(fill)
            .action(SearchPill, interactionSource = interaction, onClick = open),
    ) {
        val canShowTogether = maxWidth >= 140.dp
        Text(tile.name, CineType.label, modifier = Modifier.align(Alignment.TopStart)
            .padding(start = CineSpace.gutter, top = CineSpace.gutter,
                end = if (canShowTogether) 56.dp else CineSpace.gutter, bottom = CineSpace.gutter), lines = 2)
        if (canShowTogether) {
            tile.art.getOrNull(1)?.let { title ->
                Artwork(title.poster, Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 3.dp)
                    .width(34.dp).aspectRatio(2f / 3).graphicsLayer { rotationZ = -9f }.shadow(3.dp, CineSpace.tab).clip(CineSpace.tab),
                    title.posterUrl, crossfade = true)
            }
            Box(Modifier.align(Alignment.BottomEnd).padding(end = CineSpace.small, bottom = CineSpace.xs)
                .width(36.dp).aspectRatio(2f / 3).graphicsLayer { rotationZ = 9f }.shadow(3.dp, CineSpace.tab).clip(CineSpace.tab)
                .background(Brush.verticalGradient(listOf(ink.copy(alpha = .5f), palette.surfaces.elevated))),
                contentAlignment = Alignment.Center) {
                val art = tile.art.firstOrNull()
                if (art != null) Artwork(art.poster, Modifier.matchParentSize(), art.posterUrl, crossfade = true)
                else Icon(R.drawable.ic_film, palette.surfaces.primaryText, Modifier.size(CineHubIcons.Small))
            }
        }
    }
}
