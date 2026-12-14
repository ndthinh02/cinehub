package com.example.cinehub.stitch

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.lifecycle.ViewModelProvider
import com.example.cinehub.R
import com.example.cinehub.searchKey
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val detailRoute = "detail/{id}?origin={origin}"
private const val episodesRoute = "episodes/{id}?group={group}"
private const val galleryRoute = "gallery/{id}?image={image}"
private const val catalogRoute = "catalog/{group}?genre={genre}&country={country}&year={year}"
private const val previewRoute = "preview/{id}?episode={episode}&autoplay={autoplay}&source={source}&position={position}"

private fun NavBackStackEntry.playbackKey(): String = "$id:${arguments?.getString("id")}:${arguments?.getInt("episode")}:${arguments?.getString("source")}"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun CineHubApp(
    window: PlaybackWindow, playerModel: PlayerModel, catalogs: CatalogModel, catalog: Catalog, appearance: Appearance,
    playerSettings: PlayerSettings, saveError: Boolean, updatePlayer: ((PlayerSettings) -> PlayerSettings) -> Unit,
    update: ChangeAppearance, openPictureInPicture: (() -> Unit)? = null,
) {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val feedback = rememberCineFeedback()
    val nav = rememberNavController()
    val loadMovieImages = remember(catalogs) { catalogs::movieImages }
    var stagedGallery by remember { mutableStateOf<Pair<String, List<MovieImage>>?>(null) }
    val reselect = remember { MutableSharedFlow<Tab>(extraBufferCapacity = 1) }
    val destination by nav.currentBackStackEntryAsState()
    val route = destination?.destination?.route
    val tab = Tab.entries.firstOrNull { it.path == route }
    val settingsChrome = route.settingsRoute()
    val chromeTab = tab ?: Tab.Settings.takeIf { settingsChrome }
    val navBackdrop = rememberFrostedBackdrop(chromeTab != null && appearance.motionOptions.glass)
    val density = LocalDensity.current
    var bottomChromeHeight by remember { mutableIntStateOf(0) }
    val navInset = if (chromeTab == null) 0.dp else with(density) { bottomChromeHeight.toDp() }
    val player = playerModel.session
    val saved = catalog.initialSaved
    val searches by catalogs.searches.collectAsState()
    val scope = rememberCoroutineScope()
    val currentPlayerSettings by rememberUpdatedState(playerSettings)
    var librarySection by rememberSaveable { mutableStateOf(LibrarySection.Saved) }
    var message by remember { mutableStateOf("") }
    var messageVisible by remember { mutableStateOf(false) }
    var messageSequence by remember { mutableIntStateOf(0) }
    var burst by remember { mutableStateOf<FavoriteBurst?>(null) }
    var pendingFavoriteOrigin by remember { mutableStateOf<Offset?>(null) }
    var burstSequence by remember { mutableIntStateOf(0) }
    fun notify(text: String) {
        message = text
        messageSequence++
        messageVisible = true
    }

    fun back() { nav.popBackStack() }
    fun select(tab: Tab) {
        feedback()
        if (route == tab.path) {
            reselect.tryEmit(tab)
            return
        }
        nav.navigate(tab.path) {
            popUpTo(Tab.Home.path) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    fun open(title: Title, origin: String?) {
        catalogs.rememberTitle(title)
        nav.navigate("detail/${title.id}?origin=${Uri.encode(origin.orEmpty())}") { launchSingleTop = true }
    }
    fun browse(selection: CatalogBrowse) {
        nav.navigate("catalog/${selection.group.name}?genre=${Uri.encode(selection.genre)}" +
            "&country=${Uri.encode(selection.country)}&year=${selection.year ?: 0}") { launchSingleTop = true }
    }
    fun preview(title: Title, episode: Int?, autoplay: Boolean = false, source: String = "", position: Long = -1) {
        catalogs.rememberTitle(title)
        nav.navigate("preview/${title.id}?episode=${episode ?: if (title.series) 1 else 0}&autoplay=$autoplay&source=${Uri.encode(source)}&position=$position") {
            if (autoplay || source.isNotEmpty()) popUpTo(previewRoute) { inclusive = true }
            launchSingleTop = true
        }
    }
    fun favorite(title: Title, origin: Offset?, addIfMissing: Boolean = true) {
        scope.launch {
            try {
                val added = catalogs.dao.toggleFavorite(title, addIfMissing)
                if (added && origin != null) burst = FavoriteBurst(origin, ++burstSequence)
                notify(if (added) "Đã thêm vào yêu thích" else "Đã bỏ yêu thích")
                feedback()
            } catch (_: IOException) { notify("Không lưu được yêu thích.") }
            catch (_: android.database.SQLException) { notify("Không lưu được yêu thích.") }
        }
    }
    fun toggleSaved(title: Title) {
        val origin = pendingFavoriteOrigin
        pendingFavoriteOrigin = null
        favorite(title, origin)
    }
    fun toggleWatchlist(title: Title) {
        scope.launch {
            try {
                val added = catalogs.dao.toggleWatchlist(title)
                notify(if (added) "Đã thêm vào danh sách xem" else "Đã bỏ khỏi danh sách xem")
                feedback()
            } catch (_: android.database.SQLException) { notify("Không lưu được danh sách xem.") }
        }
    }
    val featured = catalog.featured.firstOrNull()
    val previewFeature: (() -> Unit)? = featured?.let { title -> { preview(title, null) } }

    val playerEntry = destination?.takeIf { route == previewRoute }
    LaunchedEffect(route, playerEntry?.playbackKey()) {
        if (playerEntry != null) {
            val id = playerEntry.arguments?.getString("id") ?: return@LaunchedEffect
            val requestedEpisode = playerEntry.arguments?.getInt("episode")?.takeIf { it > 0 }
            val cachedTitle = catalog[id]
            val needsDetail = catalogs.provider != null && cachedTitle != null &&
                (cachedTitle.kind == null || (requestedEpisode != null && cachedTitle.episodes.isEmpty()) ||
                    catalogs.needsPlaybackDetail(cachedTitle))
            val title = if (cachedTitle == null || needsDetail) {
                try { catalogs.detail(id) } catch (_: IOException) { cachedTitle }
            } else cachedTitle
            if (title == null) {
                withContext(Dispatchers.Main.immediate) { playerModel.leave() }
                return@LaunchedEffect
            }
            val episode = requestedEpisode ?: title.episodes.firstOrNull()?.number?.takeIf { title.series }
            val settings = currentPlayerSettings
            val options = catalogs.sourceChoices(title, episode)
            val episodeId = title.episodes.firstOrNull { it.number == episode }?.id
            val history = if (settings.privatePlayback || options.isEmpty()) null else catalogs.dao.entry(id)?.takeIf {
                if (episodeId == null) it.episode == episode else it.episodeId == episodeId
            }
            val requestedSource = playerEntry.arguments?.getString("source")?.takeIf(String::isNotEmpty)
            val source = options.firstOrNull { it.sourceId == (requestedSource ?: history?.sourceId) } ?: options.firstOrNull()
            val carriedPosition = playerEntry.arguments?.getLong("position")?.takeIf { it >= 0 && requestedSource == source?.sourceId }
            val startAt = carriedPosition ?: history?.takeIf { !it.completed && it.sourceId == source?.sourceId }?.positionMs ?: 0L
            withContext(Dispatchers.Main.immediate) {
                val autoplay = playerEntry.arguments?.getBoolean("autoplay") == true ||
                    (requestedSource == null && source?.sourceId?.startsWith(KkPhimSourcePrefix) == true)
                playerModel.open(playerEntry.playbackKey(), source, startAt, settings,
                    castMediaItem(title, episode, source), autoplay) { progress ->
                    if (source != null && !settings.privatePlayback) catalogs.dao.recordWatch(title, episode, source.sourceId, progress)
                }
                messageVisible = false
            }
        } else if (route != null) {
            withContext(Dispatchers.Main.immediate) { playerModel.leave() }
        }
    }
    val inPlayer = playerEntry != null && player?.status?.error != true
    val immersive = inPlayer && player?.fullscreen == true && !playerModel.pictureInPicture
    val lightChrome = palette.light && playerEntry == null
    SideEffect {
        if (route != null) {
            window.apply(player = inPlayer, full = immersive, light = lightChrome,
                darkStatus = playerEntry != null)
        }
    }
    LaunchedEffect(messageSequence) {
        if (messageVisible) {
            delay(2300)
            messageVisible = false
        }
    }

    MovieInteractionHost(saved, catalog.watchlist, burst, play = { preview(it.title, it.episode) },
            open = { open(it.title, it.origin) }, toggleFavorite = { title, origin -> favorite(title, origin) },
            toggleWatchlist = ::toggleWatchlist,
            clearHistory = { id -> scope.launch { catalogs.dao.clearHistory(id) } },
            hideResume = { id -> scope.launch { catalogs.dao.hideResume(id) } }) {
        CompositionLocalProvider(LocalTabReselect provides reselect, LocalApprovedArtwork provides catalogs.approvedArtworkUrls,
            LocalMovieImageLoader provides loadMovieImages,
            LocalFavoriteOrigin provides { pendingFavoriteOrigin = it },
            LocalBottomChromeInset provides if (navBackdrop != null) navInset else 0.dp) {
            Box(Modifier.fillMaxSize().background(palette.surfaces.background)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .then(if (chromeTab != null) Modifier.imePadding() else Modifier)) {
                Box(Modifier.matchParentSize().padding(bottom = if (navBackdrop == null) navInset else 0.dp)
                    .recordBackdrop(navBackdrop)) {
                    PosterTransitionHost(catalog.sample || catalogs.approvedArtworkUrls.isNotEmpty() ||
                        com.example.cinehub.BuildConfig.KKPHIM_IMAGES_APPROVED) {
                    NavHost(
                        navController = nav, startDestination = Tab.Home.path, modifier = Modifier.matchParentSize(),
                        enterTransition = { cineEnter(motion, back = false) },
                        exitTransition = { cineExit(motion, back = false) },
                        popEnterTransition = { cineEnter(motion, back = true) },
                        popExitTransition = { cineExit(motion, back = true) },
                    ) {
                        composable(Tab.Home.path) {
                            CompositionLocalProvider(LocalCineVisibility provides this, LocalPosterArea provides "home") {
                                CineScreenScaffold(Tab.Home) {
                                    HomeScreen(catalog, ::open, ::preview, { select(Tab.Search) }, {
                                        librarySection = LibrarySection.Resume
                                        select(Tab.Library)
                                    }, catalog.watchlist, ::toggleWatchlist, retryShelf = { catalogs.loadShelf(it) },
                                        requestShelf = { catalogs.loadShelf(it, force = false) },
                                        openShelf = { browse(CatalogBrowse(it)) }) { catalogs.refresh(force = true) }
                                }
                            }
                        }
                        composable(catalogRoute, arguments = listOf(
                            navArgument("genre") { defaultValue = "" },
                            navArgument("country") { defaultValue = "" },
                            navArgument("year") { type = NavType.IntType; defaultValue = 0 },
                        ), deepLinks = listOf(navDeepLink { uriPattern = "cinehub://catalog/{group}" })) { entry ->
                            CompositionLocalProvider(LocalCineVisibility provides this, LocalPosterArea provides "discover") {
                                CineScreenScaffold {
                                    val years by catalogs.releaseYears.collectAsState()
                                    val facetsError by catalogs.facetsError.collectAsState()
                                    val args = entry.arguments
                                    val group = MovieGroup.entries.firstOrNull { it.name == args?.getString("group") } ?: MovieGroup.Recent
                                    val initial = CatalogBrowse(group, args?.getString("genre").orEmpty(),
                                        args?.getString("country").orEmpty(), args?.getInt("year")?.takeIf { it > 0 })
                                    DiscoverScreen(catalog, ::open, catalogs.provider, catalogs.pages, years, facetsError, catalogs::reloadFacets,
                                        initial, ::back)
                                }
                            }
                        }
                        composable("discover", deepLinks = listOf(navDeepLink { uriPattern = "cinehub://discover" })) {
                            LaunchedEffect(Unit) { nav.navigate(Tab.Search.path) { popUpTo("discover") { inclusive = true }; launchSingleTop = true } }
                        }
                        composable("search_genres") {
                            CineScreenScaffold { SearchGenresScreen(catalog, ::back, ::browse) }
                        }
                        composable("search_countries") {
                            CineScreenScaffold { SearchCountriesScreen(catalog, ::back, ::browse) }
                        }
                        composable(Tab.Search.path) { entry ->
                            val search = remember(entry) { ViewModelProvider(entry)[SearchViewModel::class.java] }
                            CompositionLocalProvider(LocalCineVisibility provides this, LocalPosterArea provides "search") {
                                SearchTheme { CineScreenScaffold(Tab.Search) {
                                    val years by catalogs.releaseYears.collectAsState()
                                    val facetsError by catalogs.facetsError.collectAsState()
                                    SearchScreen(catalog, ::open, catalogs.provider, catalogs.pages, searches.map(SearchEntry::term), years,
                                        facetsError, catalogs::reloadFacets, ::browse,
                                        showAllGenres = { nav.navigate("search_genres") { launchSingleTop = true } },
                                        showAllCountries = { nav.navigate("search_countries") { launchSingleTop = true } },
                                        recordSearch = { scope.launch { catalogs.recordSearch(it) } },
                                        clearSearch = { term -> scope.launch { catalogs.dao.clearSearch(term?.let(::searchKey)) } },
                                        viewModel = search, profileName = appearance.localDisplayName,
                                        openProfile = { nav.navigate("local_profile") { launchSingleTop = true } })
                                } }
                            }
                        }
                        composable(Tab.Library.path) {
                            CompositionLocalProvider(LocalCineVisibility provides this, LocalPosterArea provides "library") {
                                CineScreenScaffold(Tab.Library) {
                                    LibraryScreen(catalog, saved, librarySection, { librarySection = it }, ::open, ::preview,
                                        clearHistory = { id -> scope.launch { catalogs.dao.clearHistory(id) } },
                                        removeFavorite = { title -> favorite(title, null, addIfMissing = false) },
                                        changeStyle = { style -> update { it.copy(libraryStyle = style) } }) {
                                        select(Tab.Search)
                                    }
                                }
                            }
                        }
                        composable(Tab.Settings.path) {
                            SettingsScaffold(this) {
                                SettingsScreen(appearance, { nav.navigate(it.route) { launchSingleTop = true } },
                                    saveError, openProfile = { nav.navigate("local_profile") })
                            }
                        }
                        composable("local_profile") {
                            CompositionLocalProvider(LocalCineVisibility provides this) {
                                SettingsScaffold {
                                    LocalProfileScreen(appearance, catalog, saveError, ::back, ::open,
                                        openLibrary = { section -> librarySection = section; select(Tab.Library) },
                                        openFullProfile = { nav.navigate(FullProfileRoute) { launchSingleTop = true } })
                                }
                            }
                        }
                        composable(FullProfileRoute) {
                            CompositionLocalProvider(LocalCineVisibility provides this) {
                                SettingsScaffold {
                                    FullProfileScreen(appearance, catalog, update, ::back, ::open, saveError)
                                }
                            }
                        }
                        composable(SettingsDestination.Appearance.route) {
                            SettingsScaffold(this) {
                                AppearanceScreen(appearance, featured, update, ::back, { nav.navigate("themes") },
                                    { nav.navigate("accents") }, previewFeature, saveError, sample = catalog.sample)
                            }
                        }
                        composable(SettingsDestination.Language.route) {
                            SettingsScaffold(this) { LanguageSettingsScreen(appearance, update, ::back, saveError) }
                        }
                        composable(SettingsDestination.Player.route) {
                            SettingsScaffold(this) { PlayerSettingsScreen(playerSettings, updatePlayer, ::back, saveError) }
                        }
                        listOf(SettingsDestination.Captions, SettingsDestination.Network, SettingsDestination.Privacy).forEach { section ->
                            composable(section.route) {
                                SettingsScaffold(this) { PlayerPreferenceScreen(section, playerSettings, updatePlayer, ::back, saveError) }
                            }
                        }
                        listOf(SettingsDestination.Storage, SettingsDestination.Backup).forEach { section ->
                            composable(section.route) {
                                SettingsScaffold(this) { LocalDataScreen(section, catalogs.dao, ::back, catalogs.pages::clear) }
                            }
                        }
                        composable("themes") { SettingsScaffold(this) { ThemePicker(appearance, update, ::back, saveError) } }
                        composable("accents") { SettingsScaffold(this) { AccentPicker(appearance, update, ::back, previewFeature, saveError) } }
                        composable(detailRoute, arguments = listOf(navArgument("origin") { defaultValue = "" })) { entry ->
                            val id = entry.arguments?.getString("id")
                            val titleState = rememberMovieDetail(id, catalog, catalogs)
                            val title = titleState.title
                            val extras by produceState(MovieExtras(), id) {
                                value = if (id != null) catalogs.movieExtras(id) else MovieExtras()
                            }
                            CompositionLocalProvider(LocalCineVisibility provides this,
                                LocalPosterArea provides "detail/${title?.id.orEmpty()}") {
                                CineScreenScaffold {
                                    if (titleState.loading || title == null) MovieRouteState(titleState, ::back) else DetailScreen(title, catalog, title.id in saved,
                                        { toggleSaved(title) }, ::back, ::open, { preview(title, it) },
                                        { group -> nav.navigate("episodes/${title.id}?group=$group") },
                                        entry.arguments?.getString("origin"), appearance.episodeLayout,
                                        { layout -> update { it.copy(episodeLayout = layout) } }, titleState.error, titleState.retry,
                                        extras = extras, openImage = { index ->
                                            stagedGallery = title.id to extras.images
                                            nav.navigate("gallery/${title.id}?image=$index") { launchSingleTop = true }
                                        })
                                }
                            }
                        }
                        composable(galleryRoute, arguments = listOf(navArgument("image") {
                            type = NavType.IntType
                            defaultValue = 0
                        })) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            val staged = stagedGallery?.takeIf { it.first == id }?.second
                            val images by produceState<List<MovieImage>?>(staged, id) {
                                if (staged == null) value = if (id.isBlank()) emptyList() else catalogs.movieImages(id)
                            }
                            CompositionLocalProvider(LocalCineVisibility provides this) {
                                val gallery = images
                                when {
                                    gallery == null -> CineScreenScaffold {
                                        TopBar("Hình ảnh", ::back)
                                    }
                                    gallery.isEmpty() -> CineScreenScaffold {
                                        EmptyState(R.drawable.ic_film, "Chưa có hình ảnh", "Bộ ảnh của phim hiện chưa khả dụng.",
                                            Modifier.fillMaxSize(), "Quay lại", ::back)
                                    }
                                    else -> MovieGalleryScreen(id, gallery, entry.arguments?.getInt("image") ?: 0, ::back)
                                }
                            }
                        }
                        composable(episodesRoute, arguments = listOf(navArgument("group") {
                            type = NavType.IntType
                            defaultValue = -1
                        })) { entry ->
                            CineScreenScaffold {
                                val titleState = rememberMovieDetail(entry.arguments?.getString("id"), catalog, catalogs)
                                val title = titleState.title
                                if (titleState.loading || title == null) MovieRouteState(titleState, ::back)
                                else EpisodesScreen(title, catalog, ::back, appearance.episodeLayout,
                                    { layout -> update { it.copy(episodeLayout = layout) } },
                                    entry.arguments?.getInt("group")?.takeIf { it >= 0 }) { preview(title, it) }
                            }
                        }
                        composable(previewRoute, arguments = listOf(navArgument("episode") {
                            type = NavType.IntType
                            defaultValue = 0
                        }, navArgument("autoplay") { type = NavType.BoolType; defaultValue = false },
                            navArgument("source") { defaultValue = "" },
                            navArgument("position") { type = NavType.LongType; defaultValue = -1L })) { entry ->
                            val title = catalog[entry.arguments?.getString("id")]
                            val session = playerModel.ownedSession(entry.playbackKey())
                            when {
                                title == null -> CineScreenScaffold { MissingTitle(::back) }
                                session != null -> {
                                    val current = entry.arguments?.getInt("episode")?.takeIf { it > 0 }
                                        ?: title.episodes.firstOrNull()?.number?.takeIf { title.series } ?: 0
                                    val next = title.episodes.firstOrNull { it.number == current + 1 }
                                    val nextApproved by produceState(false, session, next) {
                                        value = next != null && catalogs.source(title, next.number) != null
                                    }
                                    val sources by produceState(emptyList<PlaybackSource>(), session, current) {
                                        value = catalogs.sourceChoices(title, current.takeIf { it > 0 })
                                    }
                                    val castServer = session.source?.serverLabel?.takeIf { session.isCasting && current > 0 }
                                    val castPrevious = remember(title, current, castServer) {
                                        castServer?.let { neighboringCastEpisode(title, current, it, forward = false) }
                                    }
                                    val castNext = remember(title, current, castServer) {
                                        castServer?.let { neighboringCastEpisode(title, current, it, forward = true) }
                                    }
                                    fun playOnTv(target: CastEpisode) {
                                        preview(title, target.number, session.status.requestedPlay || session.status.ended,
                                            target.source.sourceId, 0L)
                                    }
                                    PlayerPreview(window, session, title, current, playerSettings, ::back,
                                        nextEpisode = if (nextApproved) ({ number -> preview(title, number, autoplay = true) }) else null,
                                        pictureInPicture = playerModel.pictureInPicture, openPictureInPicture = openPictureInPicture,
                                        sources = sources, switchSource = { id ->
                                            session.updatePosition()
                                            preview(title, current.takeIf { it > 0 }, session.status.requestedPlay, id, session.position)
                                        },
                                        castPrevious = castPrevious?.let { target -> { playOnTv(target) } },
                                        castNext = castNext?.let { target -> { playOnTv(target) } },
                                        castDevices = playerModel.castDevices, disconnectCast = { playerModel.disconnectCast() })
                                }
                                else -> Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black))
                            }
                        }
                    }
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        messageVisible && playerEntry == null,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = if (navBackdrop != null) navInset else 0.dp),
                        enter = if (motion.enabled) fadeIn(motion.tweenSpec()) +
                            slideInVertically(motion.settle()) { it / 2 } else EnterTransition.None,
                        exit = if (motion.enabled) fadeOut(motion.tweenSpec(MotionTime.Fast)) else ExitTransition.None,
                    ) {
                        val shape = CineSpace.card
                        val snack = if (chromeTab == null) Modifier.navigationBarsPadding() else Modifier
                        Box(snack.padding(CineSpace.margin).clip(shape).background(palette.surfaces.elevated)
                            .border(CineSpace.line, palette.surfaces.border, shape)
                            .semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = CineSpace.margin, vertical = CineSpace.gutter)) {
                            Text(message, CineType.label)
                        }
                    }
                }
                if (chromeTab != null) {
                    BottomNav(chromeTab, ::select, floating = appearance.motionOptions.glass || chromeTab == Tab.Search || settingsChrome,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .onSizeChanged { bottomChromeHeight = it.height }
                            .navigationBarsPadding(),
                        backdrop = navBackdrop, searchStyle = chromeTab == Tab.Search, settingsStyle = settingsChrome)
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PosterTransitionHost(enabled: Boolean, content: @Composable () -> Unit) {
    SharedTransitionLayout(Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalCineSharedScope provides this, LocalPosterTransitions provides enabled, content = content)
    }
}

private data class MovieRoute(val title: Title?, val loading: Boolean = false, val error: String? = null, val retry: (() -> Unit)? = null)

@Composable
private fun rememberMovieDetail(id: String?, catalog: Catalog, catalogs: CatalogModel): MovieRoute {
    val local = catalog[id]
    var retry by remember(id) { mutableIntStateOf(0) }
    val state by produceState(MovieRoute(local, catalogs.provider != null), id, retry) {
        if (id == null || catalogs.provider == null) return@produceState
        value = MovieRoute(local, loading = local == null)
        try {
            value = MovieRoute(catalogs.detail(id, force = retry > 0))
        } catch (error: IOException) {
            value = MovieRoute(local, error = (error as? MovieRequestError)?.description ?: "Không tải được chi tiết phim.")
        }
    }
    return if (catalogs.provider == null) MovieRoute(local) else state.copy(retry = { retry++ })
}

@Composable
private fun MovieRouteState(state: MovieRoute, back: () -> Unit) {
    Column {
        TopBar("CINEHUB", back, wordmark = true)
        if (state.loading) CineSkeleton(Modifier.fillMaxWidth().padding(CineSpace.margin).height(156.dp))
        else EmptyState(R.drawable.ic_film, "Nội dung không khả dụng", state.error ?: "Mục này không có trong danh mục hiện tại.",
            Modifier.weight(1f), if (state.retry != null) "Thử lại" else "Quay lại", state.retry ?: back)
    }
}

@Composable
private fun MissingTitle(back: () -> Unit) {
    Column {
        TopBar("CINEHUB", back, wordmark = true)
        EmptyState(R.drawable.ic_film, "Nội dung không khả dụng", "Mục này không có trong danh mục hiện tại.",
            Modifier.weight(1f), "Quay lại", back)
    }
}

