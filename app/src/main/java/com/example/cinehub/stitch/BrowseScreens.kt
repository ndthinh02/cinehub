package com.example.cinehub.stitch

import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.IOException
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.offset
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.cinehub.R
import com.example.cinehub.searchKey
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor

internal enum class TitleKind(val title: String) {
    All("Tất cả"), Movie("Phim lẻ"), Series("Phim bộ");

    fun includes(title: Title): Boolean = when (this) {
        All -> true
        Movie -> !title.series
        Series -> title.series
    }
}

@Composable
internal fun HomeScreen(catalog: Catalog, open: OpenTitle, player: (Title, Int?) -> Unit,
                        discover: () -> Unit, resume: () -> Unit, saved: List<String>, toggleSaved: (Title) -> Unit,
                        retryShelf: (MovieGroup) -> Unit,
                        requestShelf: (MovieGroup) -> Unit,
                        openShelf: (MovieGroup) -> Unit,
                        reload: suspend () -> Unit) {
    var selected by rememberSaveable { mutableStateOf(TitleKind.All) }
    val appearance = LocalAppearance.current
    val bottomInset = LocalBottomChromeInset.current
    val shelfLoadingColor = LocalCinePalette.current.surfaces.surface
    val heroTitles = catalog.featured
    val heroLoading = heroTitles.isEmpty() && catalog.sections[MovieGroup.Featured]?.loading == true
    val seed = rememberSaveable { kotlin.random.Random.nextInt() }
    val sections = remember(appearance.homeLayout, seed, selected, catalog.sections.keys) {
        HomeFeedComposer.sections(appearance.homeLayout, seed).filter { section ->
            section.group in catalog.sections && (selected == TitleKind.All || section.group == MovieGroup.Recent ||
                selected == TitleKind.Movie && section.group == MovieGroup.Movies ||
                selected == TitleKind.Series && section.group == MovieGroup.Series)
        }
    }
    val sectionTitles = remember(sections, catalog.sections, catalog.resume, selected, heroTitles) {
        HomeFeedComposer.titles(sections, catalog, selected, heroTitles)
    }
    val recommendations = remember(catalog.titles, catalog.history, catalog.sample) {
        if (catalog.sample) emptyList() else HomeFeedComposer.recommendations(catalog)
    }
    val heroImages = remember { LruCache<Int, ImageBitmap>(3) }
    val list = rememberLazyListState()
    val reveal = rememberListReveal(list)
    val density = LocalDensity.current
    var heroHeight by remember { mutableIntStateOf(0) }
    var headerHeight by remember(density) { mutableIntStateOf(with(density) { CineHeaderHeight.roundToPx() }) }
    val headerProgress = rememberScrollHeaderProgress(list) { heroHeight.toFloat() - headerHeight }
    val bannerVisible by remember { derivedStateOf { list.firstVisibleItemIndex == 0 } }
    ScrollTabToStart(Tab.Home) { if (it) list.animateScrollToItem(0) else list.scrollToItem(0) }
    if (catalog.titles.isEmpty() && catalog.sections.isEmpty() && catalog.resume.isEmpty()) {
        Column {
            TopBar("CINEHUB", wordmark = true) { UnavailableNotifications() }
            EmptyState(R.drawable.ic_film, "Danh mục đang trống", "Danh mục phim sẽ có khi nguồn nội dung được xác nhận.",
                Modifier.weight(1f))
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val availableHeight = (maxHeight - bottomInset).coerceAtLeast(0.dp)
        val wideHero = maxWidth > availableHeight
        val minimumHero = availableHeight * appearance.homeLayout.heroFraction
        val contentGutter = Modifier.padding(horizontal = CineSpace.margin)
        val featured = remember(catalog.titles, selected) { catalog.titles.filter(selected::includes) }
        HomeRefresh(Modifier.fillMaxSize(), reload) {
            LazyColumn(
                Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = bottomInset),
                verticalArrangement = Arrangement.spacedBy(if (appearance.homeLayout == HomeLayout.Compact) CineSpace.gutter else CineSpace.margin),
            ) {
                if (heroTitles.isNotEmpty() || heroLoading) item("hero", contentType = HomeSectionLayout.HeroCarousel) {
                    if (heroLoading) {
                        CineSkeleton(Modifier.fillMaxWidth().height(minimumHero).onSizeChanged { heroHeight = it.height })
                    } else key(heroTitles.size, minimumHero) {
                        HeroCarousel(heroTitles, appearance.autoBanner && bannerVisible, catalog.sample, saved, player, open,
                            toggleSaved, heroImages, wideHero, with(density) { maxWidth.roundToPx() },
                            minimumHero, Modifier.onSizeChanged { heroHeight = it.height }
                                .testTag("cine-home-hero"), headerProgress, { list.isScrollInProgress }) {
                            // The clipped artwork compensates for part of the list's motion.
                            if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat() else heroHeight.toFloat()
                        }
                    }
                }
                if (heroTitles.isEmpty() && !heroLoading) item("empty-hero-header") {
                    TopBar("CINEHUB", wordmark = true) { UnavailableNotifications() }
                }
                val watching = catalog.resume.filterNot { it.title.id == OpenFilms.BunnyId }
                if (watching.isNotEmpty() || catalog.sections.isNotEmpty()) item("resume", contentType = HomeSectionLayout.ContinueWatching) {
                    Column(contentGutter.then(reveal.modifier("resume"))) {
                        SectionHeader("Đang xem tiếp", resume)
                        if (watching.isEmpty()) Text("Chưa có phim đang xem dở.", CineType.labelSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                            items(watching, key = { "${it.title.id}:${it.episode}" }, contentType = { "resume-card" }) { watch ->
                                WatchCard(watch, Modifier.width(244.dp), fullTitle = true) {
                                    player(watch.title, watch.episode)
                                }
                            }
                        }
                    }
                }
                if (recommendations.isNotEmpty() && selected == TitleKind.All) {
                    revealItem(reveal, "recommendations") {
                        Box(contentGutter) { PosterRail("Gợi ý từ lịch sử xem", recommendations, open) }
                    }
                }
                if (catalog.titles.isNotEmpty()) item("categories", contentType = "home-filter") {
                    LazyRow(contentGutter.then(reveal.modifier("categories")).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                        items(TitleKind.entries, key = TitleKind::name) { kind -> Chip(kind.title, kind == selected) { selected = kind } }
                    }
                }
                if (!catalog.sample && featured.isNotEmpty()) item("home-surprise", contentType = "discovery-action") {
                    Box(contentGutter.fillMaxWidth()) { RandomMovieAction(featured, open) }
                }
                if (catalog.sections.isEmpty() && catalog.titles.isNotEmpty()) {
                    revealItem(reveal, "trending") { Box(contentGutter) { PosterRail("Phim gợi ý", featured, open, discover) } }
                    revealItem(reveal, "releases") { Box(contentGutter) { PosterRail("Mới phát hành", catalog.recent.filter(selected::includes), open, discover) } }
                    revealItem(reveal, "series") { Box(contentGutter) { PosterRail("Phim bộ", catalog.titles.filter(Title::series), open, discover) } }
                } else {
                    sections.forEach { (group, layout) ->
                        val shelf = catalog.sections.getValue(group)
                        item("api-${group.name}", contentType = layout) {
                            LaunchedEffect(group) { requestShelf(group) }
                            val titles = sectionTitles[group].orEmpty()
                            val label = if (group == MovieGroup.Featured && layout == HomeSectionLayout.BentoGrid)
                                "Tuyển tập nổi bật" else group.label
                            if (titles.isNotEmpty()) HomeSectionRenderer(label, layout, titles, open, player,
                                reveal, "api-${group.name}") { openShelf(group) }
                            else Column(contentGutter) {
                                SectionHeader(label) { openShelf(group) }
                                if (shelf.loading) Box(Modifier.fillMaxWidth().height(176.dp)
                                    .background(shelfLoadingColor, CineSpace.card))
                                else if (shelf.message == null) Text("Chưa có phim trong danh mục này.", CineType.labelSmall)
                            }
                            shelf.message?.let { message ->
                                Row(contentGutter.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(message, CineType.labelSmall, modifier = Modifier.weight(1f))
                                    Button("Thử lại", { retryShelf(group) }, filled = false)
                                }
                            }
                        }
                        if (selected == TitleKind.All && group == MovieGroup.Series) {
                            revealItem(reveal, "genres") {
                                HomeCategoryTiles("Khám phá theo thể loại", HomeFeedComposer.genres, openShelf)
                            }
                        }
                        if (selected == TitleKind.All && group == MovieGroup.Animation) {
                            revealItem(reveal, "countries") {
                                HomeCategoryTiles("Khám phá theo quốc gia", HomeFeedComposer.countries, openShelf)
                            }
                        }
                        if (selected == TitleKind.All && group == MovieGroup.Television) {
                            revealItem(reveal, "collections") {
                                HomeCategoryTiles("Bộ sưu tập", listOf(MovieGroup.Featured, MovieGroup.Cinema), openShelf)
                            }
                        }
                    }
                }
                item("end-space") { Spacer(Modifier.height(CineSpace.large)) }
            }
        }
        if (heroTitles.isNotEmpty() || heroLoading) HomePinnedHeader(headerProgress, Modifier.align(Alignment.TopCenter)) { headerHeight = it }
    }
}

@Composable
private fun HeroCarousel(titles: List<Title>, autoBanner: Boolean, sample: Boolean, saved: List<String>,
                         play: (Title, Int?) -> Unit, open: OpenTitle, toggleSaved: (Title) -> Unit, images: LruCache<Int, ImageBitmap>,
                         wide: Boolean, width: Int, minimumHeight: Dp, modifier: Modifier,
                         collapse: State<Float>, isScrolling: () -> Boolean, scrollPx: () -> Float) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val motion = LocalCineMotion.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val pager = rememberPagerState { titles.size }
    LaunchedEffect(autoBanner, motion.enabled, lifecycle) {
        if (autoBanner && motion.enabled && titles.size > 1) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(8_000)
                    if (!pager.isScrollInProgress) {
                        pager.animateScrollToPage((pager.settledPage + 1) % pager.pageCount, animationSpec = motion.tweenSpec(MotionTime.Slow))
                    }
                }
            }
        }
    }
    val blur = rememberHeroBlur(motion.enabled, sourceScale = .5f)
    val screenTransition = LocalCineVisibility.current?.transition
    fun heroAlpha() = if (motion.enabled) 1f - scrollPhase(collapse.value, .16f, .9f) else 1f
    val actionsVisible by remember(collapse, motion) { derivedStateOf { heroAlpha() > .1f } }
    fun position() = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, titles.lastIndex.toFloat())
    val base by remember(pager, titles.size, motion) {
        derivedStateOf { if (motion.enabled) floor(position()).toInt() else pager.currentPage.coerceIn(titles.indices) }
    }
    val artworkTones = remember(titles, wide) { mutableStateMapOf<String, Color>() }
    val tone = motionColorState(artworkTones[titles[pager.settledPage.coerceIn(titles.indices)].id] ?: Color.Black,
        "Tông ảnh nổi bật")
    Box(modifier.fillMaxWidth().clipToBounds().background(colors.secondary)) {
            Box(Modifier.matchParentSize()) {
                val artwork = titles[base]
                val nextArtwork = titles.getOrNull(base + 1)
                val posterMotion = Modifier.matchParentSize().graphicsLayer {
                    if (motion.enabled) {
                        translationY = scrollPx() * HeroParallax
                    }
                }
                Box(if (blur.isNotEmpty()) posterMotion.reducedResolutionBlur {
                    if (isScrolling() || pager.isScrollInProgress || screenTransition?.isRunning == true) null
                    else blur.heroEffect(collapse.value)
                } else posterMotion) {
                fun Modifier.artMotion(index: Int, overlay: Boolean = false) = if (!motion.enabled) this else graphicsLayer {
                    val horizontal = (position() - index).coerceIn(-1f, 1f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    scaleX = 1f + abs(horizontal) * .055f
                    scaleY = scaleX
                    if (overlay) alpha = (position() - (index - 1)).coerceIn(0f, 1f)
                }
                key(artwork.id, wide) {
                    val highRes = rememberMovieBackdrop(artwork, width)
                    HeroArtwork(artwork, images, Modifier.matchParentSize().artMotion(base), placeholder = true, wide, highRes) { bitmap ->
                        artworkTones[artwork.id] = darkArtworkTone(bitmap)
                    }
                }
                if (motion.enabled && nextArtwork != null && pager.isScrollInProgress) {
                    HeroArtwork(nextArtwork, images, Modifier.matchParentSize().artMotion(base + 1, overlay = true), placeholder = false, wide)
                }
                }
            }
            Box(Modifier.matchParentSize().drawWithCache {
                val color = tone.value
                val gradient = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = .56f), .20f to Color.Transparent, .40f to Color.Transparent,
                    .63f to color.copy(alpha = .72f), .82f to color.copy(alpha = .94f), 1f to color,
                )
                onDrawBehind {
                    drawRect(gradient)
                    if (motion.enabled) {
                        val strength = if (blur.isEmpty()) .68f else .57f
                        drawRect(Color.Black, alpha = strength * scrollPhase(collapse.value, .06f, .91f))
                    }
                }
            })
            HorizontalPager(pager, Modifier.fillMaxWidth().heightIn(min = minimumHeight), key = { titles[it].id }) { page ->
                val title = titles[page]
                val menu = movieItemInteraction(MovieTarget(title)) { open(title, null) }
                Box(Modifier.fillMaxWidth().heightIn(min = minimumHeight).then(menu)) {
                    Column(
                        Modifier.align(Alignment.BottomStart)
                            .padding(start = CineSpace.margin, end = CineSpace.margin,
                                top = CineHeaderHeight + CineSpace.margin, bottom = CineSpace.margin)
                            .graphicsLayer {
                            if (motion.enabled) alpha = heroAlpha() * (1f - abs(position() - page).coerceIn(0f, 1f) * .50f)
                        },
                        verticalArrangement = Arrangement.spacedBy(CineSpace.small),
                    ) {
                        if (sample) SampleLabel(onImage = true)
                        val name = title.name.ifBlank { title.original }
                        val type = when {
                            name.length > 90 -> CineType.headline.copy(fontSize = 21.sp, lineHeight = 26.sp)
                            name.length > 56 -> CineType.headline
                            else -> CineType.display.copy(fontSize = 32.sp, lineHeight = 37.sp)
                        }
                        MovieTitleText(title, type, Color.White, modifier = Modifier.fillMaxWidth())
                        val genres = title.genre.split(',').map(String::trim).filter(String::isNotBlank).take(2)
                        val metadata = listOfNotNull(title.year.takeIf { it > 0 }?.toString(),
                            genres.takeIf { it.isNotEmpty() }?.joinToString(", "), title.durationLabel)
                        if (metadata.isNotEmpty()) Text(metadata.joinToString("  ·  "), CineType.labelSmall, Color.White, lines = 2)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                            Button("Phát", { play(title, null) }, Modifier.weight(1f), icon = R.drawable.ic_play, enabled = actionsVisible)
                            val isSaved = title.id in saved
                            Button(if (isSaved) "Đã lưu" else "Danh sách", { toggleSaved(title) }, Modifier.weight(1f),
                                icon = CineHubIcons.selected(R.drawable.ic_follow, isSaved), filled = false, onImage = true,
                                animateIcon = true, enabled = actionsVisible)
                        }
                    }
                }
            }
            if (titles.size > 1) Spacer(Modifier.align(Alignment.TopEnd).padding(top = CineHeaderHeight + CineSpace.xs, end = CineSpace.margin)
                .size(width = (titles.size * 11).dp, height = 6.dp).drawBehind {
                    val opacity = heroAlpha()
                    val gap = 11.dp.toPx()
                    val radius = 2.dp.toPx()
                    repeat(titles.size) { index -> drawCircle(Color.White.copy(alpha = .48f * opacity), radius, Offset(gap * index + gap / 2, center.y)) }
                    val selected = if (motion.enabled) position() else pager.currentPage.toFloat()
                    drawRoundRect(palette.accent.copy(alpha = opacity), Offset(gap * selected + gap / 2 - 4.dp.toPx(), center.y - radius),
                        Size(8.dp.toPx(), radius * 2), CornerRadius(radius))
                })
    }
}

@Composable
private fun HeroArtwork(title: Title, cache: LruCache<Int, ImageBitmap>, modifier: Modifier, placeholder: Boolean,
                        wide: Boolean, highRes: String? = null,
                        onBitmap: ((android.graphics.Bitmap) -> Unit)? = null) {
    val resource = title.backdrop.takeIf { it != 0 } ?: title.poster
    val alignment = if (wide || highRes != null || title.backdrop != 0 || title.backdropUrl != null) Alignment.Center else Alignment.TopCenter
    if (resource == 0) {
        val fallback = title.backdropUrl ?: title.posterUrl
        Artwork(0, modifier, highRes ?: fallback, alignment, fallbackRemote = fallback, crossfade = true, onBitmap = onBitmap)
        return
    }
    val resources = LocalResources.current
    val motion = LocalCineMotion.current
    var bitmap by remember(resource, cache) { mutableStateOf(cache.get(resource)) }
    LaunchedEffect(bitmap) { bitmap?.asAndroidBitmap()?.let { onBitmap?.invoke(it) } }
    var failed by remember(resource) { mutableStateOf(false) }
    LaunchedEffect(resource, resources, cache) {
        if (bitmap == null) {
            bitmap = withContext(Dispatchers.IO) {
                BitmapFactory.decodeResource(resources, resource)?.asImageBitmap()?.also { cache.put(resource, it) }
            }
            failed = bitmap == null
        }
    }
    key(resource) {
        Crossfade(bitmap, modifier, animationSpec = motion.tweenSpec(MotionTime.Tab), label = "Ảnh phim nổi bật") { image ->
            if (image != null) Image(image, null, Modifier.fillMaxSize(), alignment = alignment, contentScale = ContentScale.Crop)
            else if (placeholder && !failed) CineSkeleton(Modifier.fillMaxSize())
            else if (placeholder && failed) Artwork(resource, Modifier.fillMaxSize())
        }
    }
}


internal enum class Order(val label: String, val field: String = "year", val direction: String? = null) {
    Default("Nổi bật"), Newest("Năm mới nhất", direction = "desc"), Classic("Năm cũ nhất", direction = "asc"),
    UpdatedNewest("Cập nhật gần nhất", "modified.time", "desc"), UpdatedOldest("Cập nhật lâu nhất", "modified.time", "asc"),
    AddedNewest("Thêm gần nhất", "_id", "desc"), AddedOldest("Thêm lâu nhất", "_id", "asc"),
}
internal enum class CatalogState { Suggestions, Loading, Results, Empty, Error }

internal data class CatalogResult(val state: CatalogState, val titles: List<Title> = emptyList(),
                                 val nextPage: Int? = null, val message: String? = null)

internal class CatalogPages {
    private val recent = LruCache<MovieQuery, CatalogResult>(4)
    operator fun get(query: MovieQuery): CatalogResult? = recent.get(query)
    fun keep(query: MovieQuery, value: CatalogResult) { recent.put(query, value) }
    fun clear() { recent.evictAll() }
}


@Composable
private fun pagedMovies(provider: MovieProvider?, pages: CatalogPages, query: MovieQuery, retry: Int, nearEnd: Boolean,
                        enabled: Boolean = true, debounce: Long = 0): CatalogResult {
    var result by remember(provider, query) { mutableStateOf(pages[query] ?: CatalogResult(CatalogState.Loading)) }
    val remote = provider ?: return result
    LaunchedEffect(remote, query, retry, enabled) {
        if (!enabled) return@LaunchedEffect
        if (retry == 0 && pages[query] != null) return@LaunchedEffect
        result = CatalogResult(CatalogState.Loading)
        if (debounce > 0) delay(debounce)
        try {
            val page = remote.page(query, 1, force = retry > 0)
            result = CatalogResult(if (page.titles.isEmpty()) CatalogState.Empty else CatalogState.Results, page.titles, page.nextPage,
                if (page.stale) "Đang hiển thị dữ liệu đã lưu." else null)
            pages.keep(query, result)
        } catch (error: IOException) {
            result = CatalogResult(CatalogState.Error, message = (error as? MovieRequestError)?.description)
        }
    }
    val pageNumber = result.nextPage
    LaunchedEffect(remote, query, retry, pageNumber, nearEnd) {
        if (!enabled || !nearEnd || pageNumber == null || result.message != null) return@LaunchedEffect
        try {
            val page = remote.page(query, pageNumber)
            val items = (result.titles + page.titles).distinctBy(Title::id)
            result = result.copy(titles = items, nextPage = page.nextPage,
                message = if (page.stale) "Đang hiển thị dữ liệu đã lưu." else null)
            pages.keep(query, result)
        } catch (error: IOException) {
            result = result.copy(message = (error as? MovieRequestError)?.description ?: "Không tải được trang tiếp theo.")
        }
    }
    return result
}

@Composable
internal fun CatalogLoading() {
    Column(Modifier.fillMaxSize().padding(CineSpace.margin), verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
        repeat(3) { CineSkeleton(Modifier.fillMaxWidth().height(36.dp)) }
    }
}

@Composable
private fun AnimatedCount(count: Int, suffix: String, modifier: Modifier = Modifier) {
    val motion = LocalCineMotion.current
    val color = LocalCinePalette.current.mutedText
    AnimatedContent(count, modifier, label = "Số kết quả", transitionSpec = {
        if (motion.enabled) {
            (fadeIn(motion.tweenSpec(MotionTime.Fast)) + slideInVertically(motion.tweenSpec(MotionTime.Fast)) { it / 3 })
                .togetherWith(fadeOut(motion.tweenSpec(MotionTime.Instant)) + slideOutVertically(motion.tweenSpec(MotionTime.Fast)) { -it / 3 })
        } else EnterTransition.None.togetherWith(ExitTransition.None)
    }) { value -> Text("$value$suffix", CineType.labelSmall, color, lines = 1) }
}

internal data class CatalogBrowse(
    val group: MovieGroup = MovieGroup.Recent, val genre: String = "", val country: String = "", val year: Int? = null,
)

@Composable
internal fun DiscoverScreen(catalog: Catalog, open: OpenTitle, provider: MovieProvider?, pages: CatalogPages,
                            availableYears: List<Int>, facetsError: String?, retryFacets: () -> Unit,
                            selection: CatalogBrowse, back: () -> Unit) {
    val colors = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val grid = rememberLazyGridState()
    var kind by rememberSaveable { mutableStateOf(TitleKind.All) }
    var genre by rememberSaveable { mutableStateOf(selection.genre.ifBlank { selection.group.genre }) }
    var country by rememberSaveable { mutableStateOf(selection.country.ifBlank { selection.group.country }) }
    var order by rememberSaveable { mutableStateOf(Order.Default) }
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    var localResult by remember(catalog.titles) { mutableStateOf(CatalogResult(CatalogState.Loading)) }
    var group by rememberSaveable { mutableStateOf(selection.group.takeIf { it.country.isBlank() && it.genre.isBlank() } ?: MovieGroup.Recent) }
    var year by rememberSaveable { mutableStateOf(selection.year) }
    var yearEnd by rememberSaveable { mutableStateOf<Int?>(null) }
    var limit by rememberSaveable { mutableIntStateOf(24) }
    var language by rememberSaveable { mutableStateOf("") }
    val nearEnd by remember(grid) { derivedStateOf { grid.layoutInfo.let { it.totalItemsCount > 0 && (it.visibleItemsInfo.lastOrNull()?.index ?: 0) >= it.totalItemsCount - 4 } } }
    val remoteResult = pagedMovies(provider, pages, MovieQuery(group, genre = genre, country = country, year = year, language = language,
        yearOrder = order.direction, sortField = order.field, limit = limit, yearEnd = yearEnd), retry, nearEnd)
    val result = if (provider == null) localResult else remoteResult
    val activeFilters = listOf(kind != TitleKind.All || group != MovieGroup.Recent, genre.isNotEmpty(), country.isNotEmpty(),
        order != Order.Default, year != null, language.isNotEmpty()).count { it }
    val genreOptions = if (provider == null) catalog.genres.map { MovieFacet(it, it) } else catalog.genresFromProvider
    val countryOptions = if (provider == null) catalog.countries.map { MovieFacet(it, it) } else catalog.countriesFromProvider
    val filters = listOf(group, genre, country, year, yearEnd, limit, language, order, kind)
    var appliedFilters by remember { mutableStateOf(filters) }
    LaunchedEffect(filters) {
        if (appliedFilters != filters) {
            appliedFilters = filters
            grid.requestScrollToItem(0)
        }
    }
    LaunchedEffect(catalog.titles, kind, genre, country, order, retry, provider) {
        if (provider != null) return@LaunchedEffect
        val selectedKind = kind
        val selectedGenre = genre
        val selectedCountry = country
        val selectedOrder = order
        if (localResult.state == CatalogState.Error) localResult = CatalogResult(CatalogState.Loading)
        localResult = queryCatalog {
            val filtered = catalog.titles.filter {
                selectedKind.includes(it) && (selectedGenre.isEmpty() || it.genre == selectedGenre) &&
                    (selectedCountry.isEmpty() || it.country == selectedCountry)
            }
            when (selectedOrder) {
                Order.Newest -> filtered.sortedByDescending(Title::year)
                Order.Classic -> filtered.sortedBy(Title::year)
                else -> filtered
            }
        }
    }
    Column {
        TopBar("Danh mục phim", back) {
            Box {
                IconAction(R.drawable.ic_filter, "Bộ lọc", { showFilters = true })
                if (activeFilters > 0) AnimatedCount(activeFilters, "", Modifier.align(Alignment.TopEnd)
                    .background(colors.surfaces.elevated, CineSpace.pill).padding(horizontal = 4.dp))
            }
        }
        LazyRow(Modifier.selectableGroup(), contentPadding = PaddingValues(horizontal = CineSpace.margin),
            horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            if (provider == null) items(TitleKind.entries, key = TitleKind::name) { option -> Chip(option.title, option == kind) { kind = option } }
            else items(MovieGroup.primary, key = MovieGroup::name) { option -> Chip(option.label, option == group) { group = option } }
        }
        LazyRow(Modifier.selectableGroup(), contentPadding = PaddingValues(horizontal = CineSpace.margin),
            horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            item("all-genres") { Chip("Mọi thể loại", genre.isEmpty()) { genre = "" } }
            items(genreOptions, key = MovieFacet::slug) { option -> Chip(option.name, genre == option.slug) { genre = option.slug } }
        }
        LazyRow(Modifier.selectableGroup(), contentPadding = PaddingValues(horizontal = CineSpace.margin),
            horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            item("all-countries") { Chip("Mọi quốc gia", country.isEmpty()) { country = "" } }
            items(countryOptions, key = MovieFacet::slug) { option -> Chip(option.name, country == option.slug) { country = option.slug } }
        }
        Row(Modifier.padding(horizontal = CineSpace.margin), verticalAlignment = Alignment.CenterVertically) {
            if (catalog.sample) SampleLabel(Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
            if (result.state == CatalogState.Results || result.state == CatalogState.Empty) {
                AnimatedCount(result.titles.size, " phim")
            }
        }
        AnimatedContent(result, Modifier.weight(1f), contentKey = { it.state }, transitionSpec = {
            if (motion.enabled) fadeIn(motion.tweenSpec(MotionTime.Tab)).togetherWith(fadeOut(motion.tweenSpec(MotionTime.Instant)))
            else EnterTransition.None.togetherWith(ExitTransition.None)
        }, label = "Danh mục khám phá") { shown ->
            when (shown.state) {
                CatalogState.Loading, CatalogState.Suggestions -> CatalogLoading()
                CatalogState.Error -> EmptyState(R.drawable.ic_warning, "Không đọc được danh mục",
                    shown.message ?: "Bạn có thể thử tải lại danh sách phim.", Modifier.fillMaxSize(), "Thử lại") { retry++ }
                CatalogState.Empty -> {
                    EmptyState(R.drawable.ic_compass, "Không tìm thấy phim", "Hãy thử lại với một bộ lọc khác.",
                        Modifier.fillMaxSize(), "Đặt lại bộ lọc") {
                        kind = TitleKind.All
                        genre = ""
                        country = ""
                        order = Order.Default
                        group = MovieGroup.Recent
                        year = null
                        yearEnd = null
                        limit = 24
                        language = ""
                    }
                }
                CatalogState.Results -> BoxWithConstraints(Modifier.fillMaxSize()) {
                    TitleGrid(shown.titles, columnsFor(maxWidth, LocalAppearance.current.density), open, grid, shown.message, revealIdentity = filters) { retry++ }
                }
            }
        }
    }
    DiscoverFilters(genreOptions, countryOptions, availableYears, order, genre, country, year, yearEnd, limit, language, provider != null,
        visible = showFilters, close = { showFilters = false }, facetsError = facetsError, retryFacets = retryFacets) {
        newOrder, newGenre, newCountry, newYear, newEnd, newLimit, newLanguage ->
        order = newOrder
        genre = newGenre
        country = newCountry
        year = newYear
        yearEnd = newEnd
        limit = newLimit
        language = newLanguage
        showFilters = false
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiscoverFilters(genres: List<MovieFacet>, countries: List<MovieFacet>, years: List<Int>, currentOrder: Order, currentGenre: String,
                            currentCountry: String, currentYear: Int?, currentEnd: Int?, currentLimit: Int, currentLanguage: String,
                            remote: Boolean, visible: Boolean, close: () -> Unit,
                            facetsError: String?, retryFacets: () -> Unit,
                            apply: (Order, String, String, Int?, Int?, Int, String) -> Unit) {
    Sheet("Bộ lọc", close, visible) {
        var order by rememberSaveable { mutableStateOf(currentOrder) }
        var genre by rememberSaveable { mutableStateOf(currentGenre) }
        var country by rememberSaveable { mutableStateOf(currentCountry) }
        var year by rememberSaveable { mutableStateOf(currentYear?.toString().orEmpty()) }
        var end by rememberSaveable { mutableStateOf(currentEnd?.toString().orEmpty()) }
        var limit by rememberSaveable { mutableIntStateOf(currentLimit) }
        var language by rememberSaveable { mutableStateOf(currentLanguage) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Heading("Bộ lọc", modifier = Modifier.weight(1f))
            Button("Đặt lại", {
                order = Order.Default
                genre = ""
                country = ""
                year = ""
                end = ""
                limit = 24
                language = ""
            }, filled = false)
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (facetsError != null) PageMessage(facetsError, retryFacets)
            Heading("Sắp xếp theo", CineType.label)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                (if (remote) Order.entries else listOf(Order.Default, Order.Newest, Order.Classic)).forEach { option ->
                    Chip(option.label, order == option) { order = option }
                }
            }
            Heading("Thể loại", CineType.label)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                Chip("Tất cả", genre.isEmpty()) { genre = "" }
                genres.forEach { option -> Chip(option.name, genre == option.slug) { genre = option.slug } }
            }
            Heading("Quốc gia", CineType.label)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                Chip("Tất cả", country.isEmpty()) { country = "" }
                countries.forEach { option -> Chip(option.name, country == option.slug) { country = option.slug } }
            }
            if (remote) {
                Heading("Năm phát hành", CineType.label)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    item("all-years") { Chip("Tất cả", year.isEmpty()) { year = ""; end = "" } }
                    items(years, key = { it }) { value -> Chip(value.toString(), year == value.toString()) {
                        year = value.toString(); end = ""
                    } }
                }
                if (years.isEmpty()) Text("Chưa tải được danh sách năm.", CineType.labelSmall)
                year.toIntOrNull()?.let { start ->
                    Heading("Đến năm", CineType.label)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                        item("single-year") { Chip("Một năm", end.isEmpty()) { end = "" } }
                        items(years.filter { it > start }, key = { it }) { value ->
                            Chip(value.toString(), end == value.toString()) { end = value.toString() }
                        }
                    }
                }
                Heading("Số phim mỗi trang", CineType.label)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    listOf(10, 24, 48, 64).forEach { count -> Chip(count.toString(), limit == count) { limit = count } }
                }
                Heading("Ngôn ngữ", CineType.label)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    listOf("" to "Tất cả", "vietsub" to "Vietsub", "thuyet-minh" to "Thuyết minh", "long-tieng" to "Lồng tiếng").forEach { (key, label) ->
                        Chip(label, language == key) { language = key }
                    }
                }
            }
        }
        Button("Áp dụng bộ lọc", { apply(order, genre, country, year.toIntOrNull(), end.toIntOrNull(), limit, language) }, Modifier.fillMaxWidth(),
            enabled = year.isBlank() || year.toIntOrNull() in years)
    }
}

@Composable
internal fun LocalField(value: String, update: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier,
                        inSharedContainer: Boolean = false, onDone: (() -> Unit)? = null) {
    SearchField(value, update, onDone ?: {}, modifier, placeholder, inset = !inSharedContainer,
        isSearch = onDone == null)
}

@Composable
internal fun PageMessage(message: String, retry: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = CineSpace.small), verticalAlignment = Alignment.CenterVertically) {
        Text(message, CineType.labelSmall, modifier = Modifier.weight(1f))
        Button("Thử lại", retry, filled = false)
    }
}

@Composable
internal fun TitleGrid(titles: List<Title>, columns: Int, open: OpenTitle, state: LazyGridState = rememberLazyGridState(),
                       message: String? = null, revealIdentity: Any? = null, alignLabels: Boolean = false,
                       landscape: Boolean = false, active: Boolean = true, animateEntrance: Boolean = true,
                       retry: () -> Unit = {}) {
    val motion = LocalCineMotion.current
    val reveal = rememberListReveal(state, revealIdentity, staggerEntrance = alignLabels && animateEntrance,
        active = active, animateEntrance = animateEntrance)
    LazyVerticalGrid(
        GridCells.Fixed(columns), Modifier.fillMaxSize(), state = state,
        contentPadding = PaddingValues(start = CineSpace.margin, end = CineSpace.margin, top = CineSpace.gutter,
            bottom = CineSpace.gutter + LocalBottomChromeInset.current),
        horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter),
        verticalArrangement = Arrangement.spacedBy(CineSpace.gutter),
    ) {
        items(titles, key = Title::id, contentType = { "poster" }) { title ->
            val placement = if (motion.enabled) Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = motion.settle()) else Modifier
            Poster(title, open, placement.then(reveal.modifier(title.id)).fillMaxWidth(),
                alignLabels = alignLabels, landscape = landscape)
        }
        message?.let { item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { PageMessage(it, retry) } }
    }
}

@Composable
internal fun SearchScreen(catalog: Catalog, open: OpenTitle, provider: MovieProvider?, pages: CatalogPages, searches: List<String>, years: List<Int>,
                          facetsError: String?, retryFacets: () -> Unit, browse: (CatalogBrowse) -> Unit,
                          showAllGenres: () -> Unit, showAllCountries: () -> Unit,
                          recordSearch: (String) -> Unit, clearSearch: (String?) -> Unit,
                          viewModel: SearchViewModel, profileName: String, openProfile: () -> Unit) {
    val palette = LocalCinePalette.current
    val focus = LocalFocusManager.current
    val colors = palette.surfaces
    val motion = LocalCineMotion.current
    val state by viewModel.state.collectAsState()
    val (query, kind, order, genre, country, year, yearEnd, limit, language, showFilters) = state
    val header = rememberSearchHeader()
    var retry by remember { mutableIntStateOf(0) }
    var localResult by remember(catalog.titles) { mutableStateOf(CatalogResult(CatalogState.Loading)) }
    val results = rememberLazyListState()
    val suggestions = rememberLazyGridState()
    val suggestionReveal = rememberListReveal(suggestions)
    val browseTiles = rememberSearchBrowseTiles(catalog, years)
    val searchIdentity = listOf(searchKey(query), genre, country, year, yearEnd, limit, language, order, kind)
    val resultReveal = rememberListReveal(results, searchIdentity)
    var appliedSearch by remember { mutableStateOf(searchIdentity) }
    LaunchedEffect(searchIdentity) {
        if (appliedSearch != searchIdentity) {
            appliedSearch = searchIdentity
            results.requestScrollToItem(0)
        }
    }
    val nearEnd by remember(results) { derivedStateOf { results.layoutInfo.let { it.totalItemsCount > 0 && (it.visibleItemsInfo.lastOrNull()?.index ?: 0) >= it.totalItemsCount - 4 } } }
    val remoteResult = pagedMovies(provider, pages, MovieQuery(keyword = query.trim(), genre = genre, country = country, year = year,
        language = language, yearOrder = order.direction, sortField = order.field, limit = limit, yearEnd = yearEnd),
        retry, nearEnd, query.isNotBlank(), debounce = 400)
    val baseResult = if (provider == null) localResult else remoteResult
    val result by produceState(baseResult, baseResult, state, provider, catalog.licensedFilms) {
        val projected = projectSearchResults(baseResult, state, provider != null, catalog.licensedFilms)
        withContext(Dispatchers.Main.immediate) { value = projected }
    }
    fun record(term: String) {
        val clean = term.trim()
        if (clean.isNotEmpty()) recordSearch(clean)
    }
    fun submit(term: String) {
        val trimmed = term.trim()
        viewModel.update { it.copy(query = trimmed) }
        record(trimmed)
        focus.clearFocus()
    }
    LaunchedEffect(query, kind, catalog.titles, retry, provider) {
        if (provider != null) return@LaunchedEffect
        val term = query
        val selectedKind = kind
        if (term.isBlank()) localResult = CatalogResult(CatalogState.Suggestions) else {
            if (localResult.state == CatalogState.Suggestions || localResult.state == CatalogState.Error) {
                localResult = CatalogResult(CatalogState.Loading)
            }
            localResult = queryCatalog { catalog.titles.filter { selectedKind.includes(it) && it.matches(term) } }
        }
    }
    ScrollTabToStart(Tab.Search) { animate ->
        header.reset()
        if (query.isBlank()) {
            if (suggestions.layoutInfo.totalItemsCount > 0) {
                if (animate) suggestions.animateScrollToItem(0) else suggestions.scrollToItem(0)
            }
        } else if (results.layoutInfo.totalItemsCount > 0) {
            if (animate) results.animateScrollToItem(0) else results.scrollToItem(0)
        }
    }
    val bottomInset = LocalBottomChromeInset.current
    val density = LocalDensity.current
    var fieldHeight by remember(density) { mutableIntStateOf(with(density) { 56.dp.roundToPx() }) }
    var filtersHeight by remember { mutableIntStateOf(0) }
    val fieldInset = with(density) { fieldHeight.toDp() }
    val resultInset = fieldInset + with(density) { filtersHeight.toDp() }
    SearchFrame(header, profileName, openProfile) {
            val searchPage = if (query.isBlank()) CatalogResult(CatalogState.Suggestions) else result
            AnimatedContent(searchPage, Modifier.matchParentSize(),
                contentKey = { it.state }, label = "Kết quả tìm kiếm", transitionSpec = {
                    val enter = if (motion.enabled) fadeIn(motion.tweenSpec(MotionTime.Normal)) else EnterTransition.None
                    val exit = if (motion.enabled) fadeOut(motion.tweenSpec(MotionTime.Fast)) else ExitTransition.None
                    enter.togetherWith(exit)
                }) { shown ->
                val contentInsets = Modifier.fillMaxSize().padding(top = resultInset, bottom = bottomInset)
                Box(Modifier.fillMaxSize()) {
                    when (shown.state) {
                        CatalogState.Empty -> EmptyState(R.drawable.ic_search, "Không tìm thấy kết quả",
                            "Hãy thử một từ khóa khác hoặc đổi loại nội dung.", contentInsets, "Xóa tìm kiếm") {
                                viewModel.update { it.copy(query = "", kind = TitleKind.All) }
                            }
                        CatalogState.Error -> EmptyState(R.drawable.ic_warning, "Không tìm kiếm được",
                            shown.message ?: "Vui lòng thử lại với từ khóa hiện tại.", contentInsets, "Thử lại") { retry++ }
                        CatalogState.Loading -> Box(contentInsets) { CatalogLoading() }
                        CatalogState.Results -> LazyColumn(Modifier.fillMaxSize(), state = results,
                            contentPadding = PaddingValues(start = CineSpace.margin, end = CineSpace.margin,
                                top = resultInset, bottom = bottomInset)) {
                            items(shown.titles, key = Title::id, contentType = { "result" }) { title ->
                                val origin = "search/result/${title.id}"
                                val placement = if (motion.enabled) Modifier.animateItem(fadeInSpec = null,
                                    fadeOutSpec = null, placementSpec = motion.settle()) else Modifier
                                Column(placement.then(resultReveal.modifier(title.id))) {
                                    SearchResultRow(title, origin) {
                                        record(query)
                                        focus.clearFocus()
                                        open(title, origin)
                                    }
                                    SearchDivider()
                                }
                            }
                            if (shown.titles.isEmpty() && shown.nextPage != null && kind != TitleKind.All) {
                                item("empty-filtered-page") { Text("Trang này không có phim thuộc loại đang chọn.", CineType.labelSmall) }
                            }
                            shown.message?.let { message -> item("page-error") { PageMessage(message) { retry++ } } }
                        }
                        CatalogState.Suggestions -> LazyVerticalGrid(GridCells.Fixed(2),
                            Modifier.fillMaxSize().testTag("search-suggestions"), state = suggestions,
                            contentPadding = PaddingValues(start = CineSpace.margin, end = CineSpace.margin,
                                top = fieldInset + CineSpace.small, bottom = CineSpace.margin + bottomInset),
                            horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter),
                            verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                            if (catalog.sample) item(span = { GridItemSpan(maxLineSpan) }) { SampleLabel() }
                            if (searches.isNotEmpty()) item("search-history", span = { GridItemSpan(maxLineSpan) }, contentType = "history") {
                                Column(suggestionReveal.modifier("search-history")) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Heading("Tìm kiếm gần đây", CineType.title, Modifier.weight(1f))
                                        Button("Xóa tất cả", { clearSearch(null) }, filled = false)
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                                        items(searches, key = { it }) { term ->
                                            Row(Modifier.widthIn(max = 220.dp).background(colors.surface, SearchPill),
                                                verticalAlignment = Alignment.CenterVertically) {
                                                Text(term, CineType.labelSmall, modifier = Modifier.weight(1f, fill = false)
                                                    .action(SearchPill) { submit(term) }.padding(CineSpace.gutter), lines = 1)
                                                IconAction(R.drawable.ic_close, "Xóa tìm kiếm $term", { clearSearch(term) },
                                                    iconSize = CineHubIcons.ExtraSmall)
                                            }
                                        }
                                    }
                                }
                            }
                            searchCatalogSections(browseTiles, suggestionReveal, browse, showAllGenres, showAllCountries)
                            if (!catalog.sample && catalog.titles.isNotEmpty()) item("search-surprise",
                                span = { GridItemSpan(maxLineSpan) }, contentType = "discovery-action") {
                                RandomMovieAction(catalog.titles, open)
                            }
                        }
                    }
                    if (shown.state != CatalogState.Suggestions) {
                        Column(Modifier.fillMaxWidth().padding(top = fieldInset)
                            .onSizeChanged { filtersHeight = it.height }.background(colors.background)) {
                            LazyRow(Modifier.selectableGroup(), contentPadding = PaddingValues(horizontal = CineSpace.margin),
                                horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                                items(TitleKind.entries, key = TitleKind::name) { choice -> Chip(choice.title, kind == choice) {
                                    viewModel.update { it.copy(kind = choice) }
                                } }
                            }
                            SearchDivider()
                            Row(Modifier.fillMaxWidth().heightIn(min = CineHubIcons.Touch)
                                .padding(start = CineSpace.margin, end = CineSpace.small),
                                verticalAlignment = Alignment.CenterVertically) {
                                if (shown.state == CatalogState.Results || shown.state == CatalogState.Empty) {
                                    AnimatedCount(shown.titles.size, " kết quả", Modifier.weight(1f))
                                } else Spacer(Modifier.weight(1f))
                                if (catalog.sample) SampleLabel()
                                if (provider != null) IconAction(R.drawable.ic_filter, "Bộ lọc tìm kiếm",
                                    { viewModel.update { it.copy(filtersVisible = true) } },
                                    tint = palette.mutedText, iconSize = CineHubIcons.Small)
                            }
                        }
                    }
                }
            }
            PinnedSearchBar(header, query, { text -> viewModel.update { it.copy(query = text) } },
                { submit(query) }, Modifier.onSizeChanged { fieldHeight = it.height })
    }
    if (provider != null) DiscoverFilters(catalog.genresFromProvider, catalog.countriesFromProvider, years, order, genre, country,
        year, yearEnd, limit, language, remote = true, visible = showFilters,
        close = { viewModel.update { it.copy(filtersVisible = false) } },
        facetsError = facetsError, retryFacets = retryFacets) {
        selectedOrder, selectedGenre, selectedCountry, start, end, pageSize, selectedLanguage ->
        viewModel.update { it.copy(order = selectedOrder, genre = selectedGenre, country = selectedCountry,
            year = start, yearEnd = end, pageSize = pageSize, language = selectedLanguage, filtersVisible = false) }
        results.requestScrollToItem(0)
    }
}

@Composable
internal fun SearchField(query: String, setQuery: (String) -> Unit, submit: () -> Unit, modifier: Modifier = Modifier,
                        placeholder: String = "Tìm kiếm phim, series, diễn viên…", inset: Boolean = true,
                        backdrop: FrostedBackdrop? = null, isSearch: Boolean = true, searchChrome: Boolean = false) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val motion = LocalCineMotion.current
    val shape = if (searchChrome) SearchPill else CineSpace.card
    val fill = if (searchChrome) colors.elevated else colors.surface
    val fieldType = if (searchChrome) CineType.bodySmall else CineType.body
    val fieldModifier = if (inset) {
        val padding = animateDpAsState(if (focused) CineSpace.small else CineSpace.margin,
            motion.tweenSpec(MotionTime.Tab), label = "Mở rộng tìm kiếm")
        modifier.layout { measurable, constraints ->
            val insetPx = padding.value.roundToPx()
            val child = measurable.measure(constraints.offset(horizontal = -2 * insetPx))
            layout(constraints.constrainWidth(child.width + 2 * insetPx), child.height) {
                child.placeRelative(insetPx, 0)
            }
        }
    } else modifier
    val outline = motionColor(
        if (focused) palette.accent else if (searchChrome) Color.Transparent else colors.border,
        "Focus tìm kiếm",
        if (searchChrome) MotionTime.Normal else MotionTime.Fast,
    )
    BasicTextField(
        query, setQuery, fieldModifier.fillMaxWidth(),
        textStyle = fieldType.withInterfaceFont().copy(color = colors.primaryText),
        singleLine = true,
        cursorBrush = SolidColor(palette.accent),
        keyboardOptions = KeyboardOptions(imeAction = if (isSearch) ImeAction.Search else ImeAction.Done),
        keyboardActions = KeyboardActions(onSearch = { submit() }, onDone = { submit() }),
        interactionSource = interaction,
        decorationBox = { input ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = CineSpace.touch).clip(shape)
                    .frostedSurface(backdrop, fill)
                    .border(if (searchChrome || focused) 2.dp else 1.dp, outline, shape)
                    .padding(start = CineSpace.gutter, end = if (query.isEmpty()) CineSpace.gutter else 0.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.small),
            ) {
                if (isSearch) CineHubIcons.Glyph(R.drawable.ic_search,
                    motionColor(if (focused) palette.accent else palette.mutedText, "Biểu tượng tìm kiếm"),
                    size = CineHubIcons.Small)
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text(placeholder, fieldType, color = palette.mutedText, lines = 1)
                    input()
                }
                if (query.isNotEmpty()) {
                    val label = localizedUi(if (isSearch) "Xóa từ khóa" else "Xóa tên")
                    if (searchChrome) Box(Modifier.size(CineSpace.touch).semantics { contentDescription = label }
                        .action(SearchPill) { setQuery("") }, contentAlignment = Alignment.Center) {
                        Icon(R.drawable.ic_close, palette.mutedText, Modifier.size(CineHubIcons.ExtraSmall))
                    } else IconAction(R.drawable.ic_close, label, { setQuery("") },
                        tint = if (focused) palette.accent else palette.mutedText, iconSize = CineHubIcons.Small)
                }
            }
        },
    )
}

@Composable
private fun SearchDivider() {
    val border = LocalCinePalette.current.surfaces.border
    Spacer(Modifier.fillMaxWidth().height(.5.dp).background(border.copy(alpha = .55f)))
}

@Composable
private fun RandomMovieAction(titles: List<Title>, open: OpenTitle) {
    Button("Khám phá phim ngẫu nhiên", {
        val title = titles.random()
        open(title, null)
    }, Modifier.fillMaxWidth(), icon = R.drawable.ic_film, filled = false)
}

@Composable
private fun SearchResultRow(title: Title, origin: String, open: () -> Unit) {
    val palette = LocalCinePalette.current
    val metadata = title.metadata
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val item = movieItemInteraction(MovieTarget(title, origin), interactions, open)
    Row(Modifier.fillMaxWidth().then(item).padding(vertical = CineSpace.xs),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
        Artwork(title.poster, Modifier.width(64.dp).aspectRatio(2f / 3).posterContinuity(origin)
            .pressMotion(pressed).clip(posterCorners()), title.posterUrl)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
            Text(title.name, CineType.title, lines = 2)
            if (metadata.isNotBlank()) Text(metadata, CineType.labelSmall, palette.surfaces.secondaryText, lines = 1)
        }
    }
}

@Composable
internal fun WatchCard(watch: WatchSample, modifier: Modifier = Modifier, compact: Boolean = false,
                       summary: String? = null, displayedProgress: Float = watch.progress,
                       fullTitle: Boolean = false, open: () -> Unit) {
    val palette = LocalCinePalette.current
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val item = movieItemInteraction(MovieTarget(watch.title, episode = watch.episode, area = MovieMenuArea.Resume), interactions, open)
    Column(
        modifier.then(item),
        verticalArrangement = Arrangement.spacedBy(CineSpace.xs),
    ) {
        Box(Modifier.fillMaxWidth().aspectRatio(if (compact) 2.2f else 16f / 9).pressMotion(pressed).clip(CineSpace.card)) {
            WatchBackdrop(watch.title, Modifier.matchParentSize())
            Box(Modifier.align(Alignment.Center).size(42.dp).background(Color.Black.copy(alpha = .68f), CineSpace.pill),
                contentAlignment = Alignment.Center) {
                Icon(R.drawable.ic_play, Color.White, Modifier.size(18.dp))
            }
            Progress(displayedProgress, Modifier.fillMaxWidth().align(Alignment.BottomCenter))
        }
        Column {
            if (fullTitle) MovieTitleText(watch.title)
            else Text(watch.title.name, CineType.title, lines = 2)
            Text(watch.label, CineType.labelSmall, palette.mutedText, lines = 1)
            if (summary != null) Text(summary, CineType.bodySmall, palette.surfaces.secondaryText, lines = 2)
        }
    }
}

