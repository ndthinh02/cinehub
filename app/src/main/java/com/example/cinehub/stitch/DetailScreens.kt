package com.example.cinehub.stitch

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cinehub.R

@Composable
internal fun DetailScreen(
    title: Title, catalog: Catalog, saved: Boolean, toggleSaved: () -> Unit, back: () -> Unit,
    open: OpenTitle, preview: (Int?) -> Unit, allEpisodes: (Int) -> Unit, origin: String?,
    episodeLayout: EpisodeLayout, changeEpisodeLayout: (EpisodeLayout) -> Unit,
    loadMessage: String? = null, retry: (() -> Unit)? = null,
    extras: MovieExtras = MovieExtras(), openImage: (Int) -> Unit = {},
) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    fun share() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, listOf(title.name, title.metadata, if (catalog.sample) "CINEHUB · Dữ liệu thử nghiệm" else "CINEHUB")
                .filter(String::isNotBlank).joinToString("\n"))
        }
        context.startActivity(Intent.createChooser(send, "Chia sẻ phim"))
    }
    val lightMovie = palette.light && !title.series
    val resume = catalog.resume.firstOrNull { it.title.id == title.id }
    val list = rememberLazyListState()
    val browser = rememberEpisodeBrowser(title, catalog)
    val reveal = rememberListReveal(list, title.id, acceptKey = {
        it in listOf("summary", "episodes_label", "gallery", "cast", "directors", "keywords")
    })
    val backdrop = extras.images.firstOrNull { it.kind == MovieImageKind.Backdrop }
    val poster = extras.images.firstOrNull { it.kind == MovieImageKind.Poster }
    var artworkTone by remember(title.id) { mutableStateOf(Color.Black) }
    val shade = motionColorState(artworkTone, "Tông ảnh chi tiết")
    val readTone: (android.graphics.Bitmap) -> Unit = { artworkTone = darkArtworkTone(it) }
    val episodeReveal = rememberEpisodeReveal(list, title, browser, episodeLayout)
    val density = LocalDensity.current
    val snapDistance = with(density) { 136.dp.toPx() }
    var backdropHeight by remember(title.id, lightMovie, density) { mutableIntStateOf(0) }
    val backdropProgress = rememberScrollHeaderProgress(list) {
        backdropHeight.takeIf { it > 0 }?.toFloat() ?: snapDistance
    }
    fun backdropScrollPx(): Float = if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat()
        else backdropHeight.toFloat()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().clipToBounds(), state = list,
            contentPadding = PaddingValues(bottom = CineSpace.large)) {
            item("backdrop") {
                if (lightMovie) {
                    LightMovieBackdrop(title, catalog.sample, origin, backdropProgress, ::backdropScrollPx,
                        backdrop, poster, shade, readTone, { list.isScrollInProgress }) { backdropHeight = it }
                } else BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val height = if (maxWidth >= 600.dp) 300.dp else 304.dp
                    Box(Modifier.fillMaxWidth().height(height)) {
                        DetailBackdropArtwork(title, backdropProgress, ::backdropScrollPx,
                            Modifier.matchParentSize().onSizeChanged { backdropHeight = it.height }, origin, backdrop, readTone, { list.isScrollInProgress })
                        Box(Modifier.matchParentSize().drawWithCache {
                            val gradient = Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = .48f), .48f to Color.Transparent,
                                .68f to lerp(shade.value, colors.background, .5f).copy(alpha = .55f), 1f to colors.background,
                            )
                            onDrawBehind { drawRect(gradient) }
                        })
                        if (catalog.sample) SampleLabel(Modifier.align(Alignment.BottomStart).padding(horizontal = CineSpace.margin))
                    }
                }
            }
            item("summary") {
                Column(Modifier.then(reveal.modifier("summary")).padding(horizontal = CineSpace.margin),
                    verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                    Heading(title.detailTitle, CineType.display)
                    if (title.original.isNotBlank() && !title.detailTitle.equals(title.original, ignoreCase = true)) {
                        Text(title.original, CineType.title, palette.mutedText)
                    }
                    val attributes = listOfNotNull(title.year.takeIf { it > 0 }?.toString(), title.durationLabel,
                        title.country.takeIf(String::isNotBlank), title.quality, title.language).joinToString("  ·  ")
                    if (attributes.isNotEmpty()) Text(attributes, CineType.labelSmall, palette.mutedText)
                    Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                        if (title.genre.isNotBlank()) Tag(title.genre, Modifier.weight(1f, fill = false), lines = 1)
                        if (title.series) Tag("Phim bộ") else if (title.kind == "single" || catalog.sample) Tag("Phim lẻ")
                    }
                    Button(
                        if (resume != null) "Tiếp tục xem" else if (title.series) "Phát tập 1" else "Phát",
                        { preview(resume?.episode ?: title.episodes.firstOrNull()?.number?.takeIf { title.series }) },
                        Modifier.fillMaxWidth(), icon = R.drawable.ic_play,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                        FavoriteAnchor { anchor, capture ->
                            Button(if (saved) "Đã thích" else "Yêu thích", { capture(); toggleSaved() }, Modifier.weight(1f).then(anchor),
                                icon = CineHubIcons.selected(R.drawable.ic_heart, saved), filled = false, animateIcon = true)
                        }
                        Button("Chia sẻ", ::share, Modifier.weight(1f), icon = R.drawable.ic_share, filled = false)
                    }
                    title.releaseProgress()?.let { Text(it, CineType.labelSmall, palette.mutedText) }
                    val publication = when (title.publication) { "completed" -> "Đã hoàn tất"; "ongoing" -> "Đang phát hành"; "trailer" -> "Sắp phát hành"; else -> null }
                    if (publication != null) Text(publication, CineType.labelSmall, palette.mutedText)
                    val ratings = listOfNotNull(
                        title.tmdbRating?.let { formatMovieRating("TMDB", it) },
                        title.imdbRating?.let { formatMovieRating("IMDb", it) },
                    )
                    if (ratings.isNotEmpty()) Text(ratings.joinToString("  ·  "), CineType.labelSmall, palette.mutedText)
                    OpenFilms.creditsFor(title.id).forEach { credit ->
                        Text(credit.attribution, CineType.labelSmall, palette.mutedText)
                        Button(credit.label, { uriHandler.openUri(credit.source) }, filled = false)
                    }
                    title.licensedArtwork?.let { artwork ->
                        Text(artwork.attribution, CineType.labelSmall, palette.mutedText)
                        Button("Giấy phép hình ảnh", { uriHandler.openUri(artwork.license) }, filled = false)
                    }
                    if (title.synopsis.isNotBlank()) {
                        var expanded by rememberSaveable(title.id) { mutableStateOf(false) }
                        var overflow by remember(title.synopsis) { mutableStateOf(false) }
                        val motion = LocalCineMotion.current
                        if (lightMovie) Heading("Nội dung phim", CineType.title)
                        Column(if (motion.enabled) Modifier.animateContentSize(motion.settle()) else Modifier) {
                            androidx.compose.foundation.text.BasicText(
                                title.synopsis,
                                style = CineType.body.withInterfaceFont().copy(color = colors.secondaryText),
                                maxLines = if (expanded) Int.MAX_VALUE else 4,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { if (!expanded) overflow = it.hasVisualOverflow },
                            )
                            if (expanded || overflow) Button(if (expanded) "Thu gọn" else "Đọc thêm",
                                { expanded = !expanded }, filled = false)
                        }
                    }
                }
            }
            if (loadMessage != null && retry != null) item("detail-error") {
                Box(Modifier.padding(horizontal = CineSpace.margin)) { PageMessage(loadMessage, retry) }
            }
            if (extras.images.isNotEmpty()) revealItem(reveal, "gallery") {
                Box(Modifier.padding(horizontal = CineSpace.margin, vertical = CineSpace.gutter)) {
                    MovieGalleryRail(title.id, extras.images, openImage)
                }
            }
            if (title.series && title.episodes.isNotEmpty()) {
                item("episodes_label") {
                    Column(Modifier.then(reveal.modifier("episodes_label")).padding(start = CineSpace.margin, end = CineSpace.margin, top = CineSpace.large)) {
                        SectionHeader("Danh sách tập") { allEpisodes(browser.selected.intValue) }
                    }
                }
                episodeItems(browser, list, episodeLayout, changeEpisodeLayout, episodeReveal,
                    sectionEnd = true,
                    play = { preview(it) }) { episode, modifier, playing, watched, play ->
                    EpisodeRow(title, episode, modifier, playing, watched, resume, play)
                }
            }
            val cast = extras.credits.filter { it.department == "Acting" }
                .ifEmpty { title.cast.distinct().map { MovieCredit(it, it, null, "Acting", null) } }
            val directors = extras.credits.filter { it.department == "Directing" }
                .ifEmpty { title.directors.distinct().map { MovieCredit(it, it, null, "Directing", null) } }
            if (cast.isNotEmpty()) revealItem(reveal, "cast") { CreditRail("Diễn viên", cast) }
            if (directors.isNotEmpty()) revealItem(reveal, "directors") { CreditRail("Đạo diễn", directors) }
            val keywords = extras.keywords.ifEmpty { title.keywords }
            if (keywords.isNotEmpty()) revealItem(reveal, "keywords") {
                Column(Modifier.padding(horizontal = CineSpace.margin, vertical = CineSpace.gutter),
                    verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    SectionHeader("Từ khóa")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                        items(keywords.size, key = { "keyword-$it" }) { Tag(keywords[it], lines = 1) }
                    }
                }
            }
            item("related") {
                val related = catalog.titles.filter { it.id != title.id }.sortedBy { it.genre != title.genre }
                Column(Modifier.padding(start = CineSpace.margin, end = CineSpace.margin, top = CineSpace.large)) {
                    PosterRail(if (title.series) "Phim bộ và phim liên quan" else "Phim tương tự", related.take(6), open)
                }
            }
        }
        val overArtwork by remember(backdropProgress) { derivedStateOf { backdropProgress.value < .8f } }
        IconAction(R.drawable.ic_back, "Quay lại", back,
            Modifier.align(Alignment.TopStart).padding(CineSpace.small),
            tint = if (overArtwork && !lightMovie) Color.White else colors.primaryText)
    }
}

private fun formatMovieRating(source: String, rating: Double): String =
    "$source ${"%.1f".format(java.util.Locale.ROOT, rating).replace('.', ',')}/10"

@Composable
private fun CreditRail(label: String, credits: List<MovieCredit>) {
    val palette = LocalCinePalette.current
    Column(Modifier.padding(horizontal = CineSpace.margin, vertical = CineSpace.gutter),
        verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        SectionHeader(label)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
            items(credits, key = MovieCredit::key) { person ->
                Column(Modifier.width(108.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
                    Box(Modifier.size(60.dp).clip(CineSpace.pill).background(palette.surfaces.elevated),
                        contentAlignment = Alignment.Center) {
                        if (person.avatar != null) Artwork(0, Modifier.matchParentSize(), person.avatar, crossfade = true)
                        else Text(person.name.split(' ').filter(String::isNotBlank).take(2)
                            .joinToString("") { it.first().uppercase() }, CineType.title, palette.accent)
                    }
                    Text(person.name, CineType.labelSmall, lines = 2, align = androidx.compose.ui.text.style.TextAlign.Center)
                    person.character?.let { Text(it, CineType.micro, palette.mutedText, lines = 2,
                        align = androidx.compose.ui.text.style.TextAlign.Center) }
                }
            }
        }
    }
}

@Composable
private fun DetailBackdropArtwork(
    title: Title, progress: State<Float>, scrollPx: () -> Float, modifier: Modifier, origin: String? = null,
    image: MovieImage?, onBitmap: (android.graphics.Bitmap) -> Unit, isScrolling: () -> Boolean,
) {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val blur = rememberHeroBlur(motion.enabled, sourceScale = .5f)
    val screenTransition = LocalCineVisibility.current?.transition
    BoxWithConstraints(modifier.clipToBounds()) {
        val width = with(LocalDensity.current) { maxWidth.roundToPx() }
        val artwork = Modifier.matchParentSize().graphicsLayer {
            if (motion.enabled) translationY = scrollPx() * HeroParallax
        }
        Box(if (blur.isNotEmpty()) artwork.reducedResolutionBlur {
            if (isScrolling() || screenTransition?.isRunning == true) null else blur.heroEffect(progress.value)
        } else artwork) {
            val fallback = title.backdropUrl ?: title.posterUrl
            val enhanced = image?.urlFor(width)?.takeIf { title.licensedArtwork == null }
            Artwork(title.backdrop.takeIf { it != 0 } ?: title.poster, Modifier.matchParentSize().posterContinuity(origin),
                enhanced ?: fallback, fallbackRemote = fallback, crossfade = true, onBitmap = onBitmap)
        }
        if (motion.enabled) {
            Spacer(Modifier.matchParentSize().drawBehind {
                val strength = if (blur.isEmpty()) .5f else .4f
                drawRect(palette.surfaces.background, alpha = strength * scrollPhase(progress.value, .06f, .91f))
            })
        }
    }
}

@Composable
private fun LightMovieBackdrop(
    title: Title, sample: Boolean, origin: String?, progress: State<Float>, scrollPx: () -> Float,
    image: MovieImage?, poster: MovieImage?, shade: State<Color>, onBitmap: (android.graphics.Bitmap) -> Unit,
    isScrolling: () -> Boolean, onBackdropHeight: (Int) -> Unit,
) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = CineSpace.margin)) {
            val backdropHeight = maxWidth / (if (maxWidth >= 600.dp) 21f / 9 else 16f / 9)
            Box(Modifier.fillMaxWidth().height(backdropHeight + 112.dp)) {
                Box(Modifier.fillMaxWidth().height(backdropHeight).clip(CineSpace.hero)) {
                    DetailBackdropArtwork(title, progress, scrollPx,
                        Modifier.matchParentSize().onSizeChanged { onBackdropHeight(it.height) },
                        image = image, onBitmap = onBitmap, isScrolling = isScrolling)
                    Spacer(Modifier.matchParentSize().drawWithCache {
                        val gradient = Brush.verticalGradient(
                            0f to Color.Transparent,
                            .6f to lerp(shade.value, colors.background, .8f).copy(alpha = .4f), 1f to colors.background,
                        )
                        onDrawBehind { drawRect(gradient) }
                    })
                }
                val posterWidth = with(LocalDensity.current) { 112.dp.roundToPx() }
                val richPoster = poster?.urlFor(posterWidth)?.takeIf { title.licensedArtwork == null }
                Artwork(title.poster, Modifier.align(Alignment.BottomStart).padding(start = CineSpace.small)
                    .width(112.dp).aspectRatio(2f / 3).posterContinuity(origin).clip(posterCorners()), richPoster ?: title.posterUrl,
                    fallbackRemote = title.posterUrl, crossfade = true)
                if (sample) SampleLabel(Modifier.align(Alignment.BottomStart).padding(start = 132.dp, bottom = CineSpace.small))
            }
        }
        Spacer(Modifier.height(CineSpace.gutter))
    }
}

@Composable
internal fun EpisodesScreen(title: Title, catalog: Catalog, back: () -> Unit, layout: EpisodeLayout,
                            changeLayout: (EpisodeLayout) -> Unit, initialGroup: Int?, play: (Int) -> Unit) {
    val list = rememberLazyListState()
    val browser = rememberEpisodeBrowser(title, catalog, initialGroup)
    val resume = catalog.resume.firstOrNull { it.title.id == title.id }
    val reveal = rememberEpisodeReveal(list, title, browser, layout)
    Column(Modifier.fillMaxSize()) {
        TopBar(title.detailTitle, back)
        Text(title.releaseProgress() ?: (title.episodes.size.toString() + " tập"), CineType.labelSmall,
            modifier = Modifier.align(Alignment.End).padding(horizontal = CineSpace.margin, vertical = CineSpace.small))
        LazyColumn(Modifier.weight(1f).fillMaxWidth().clipToBounds().testTag("episode-list"), state = list,
            contentPadding = PaddingValues(bottom = CineSpace.margin)) {
            episodeItems(browser, list, layout, changeLayout, reveal, play = play) { episode, modifier, playing, watched, open ->
                EpisodeRow(title, episode, modifier, playing, watched, resume, open)
            }
        }
    }
}

@Composable
private fun EpisodeRow(title: Title, episode: Episode, modifier: Modifier, playing: Boolean, watched: Boolean,
                       resume: WatchSample?, open: () -> Unit) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    Row(
        modifier.fillMaxWidth().clip(CineSpace.card).background(colors.surface)
            .then(if (playing) Modifier.border(CineSpace.line, palette.accent, CineSpace.card) else Modifier)
            .action(label = "Mở ${episode.listTitle}", onClick = open).semantics {
                if (playing || watched) stateDescription = if (playing) "Đang xem" else "Đã xem"
            }
            .padding(CineSpace.small),
        horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter), verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(112.dp).aspectRatio(16f / 9).clip(CineSpace.tab)) {
            Artwork(title.poster.takeIf { it != 0 } ?: title.backdrop, Modifier.matchParentSize(),
                title.posterUrl ?: title.backdropUrl)
            Box(Modifier.align(Alignment.Center).size(32.dp).background(Color.Black.copy(alpha = .68f), CineSpace.pill),
                contentAlignment = Alignment.Center) {
                Icon(R.drawable.ic_play, Color.White, Modifier.size(16.dp))
            }
            if (playing && resume != null && resume.progress in 0f..1f && resume.progress > 0f) {
                Progress(resume.progress, Modifier.align(Alignment.BottomCenter).fillMaxWidth().testTag("episode-progress"))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(episode.listTitle, CineType.title, lines = 2)
            if (episode.duration.isNotBlank()) Text(episode.duration, CineType.labelSmall, palette.mutedText, lines = 1)
        }
    }
}
