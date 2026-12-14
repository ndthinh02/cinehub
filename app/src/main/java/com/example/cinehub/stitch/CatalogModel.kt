package com.example.cinehub.stitch

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.cinehub.BuildConfig
import com.example.cinehub.loadStitchCatalog
import com.example.cinehub.searchKey
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal class CatalogModel(app: Application) : AndroidViewModel(app) {
    val dao = MovieDatabase.get(app).movies()
    val pages = CatalogPages()
    private val artwork = runCatching { loadApprovedArtwork(app.assets) }.getOrElse {
        android.util.Log.w("CineHubArtwork", "Could not read approved artwork catalog", it)
        emptyMap()
    }
    val approvedArtworkUrls = artwork.values.flatMap { listOfNotNull(it.poster, it.backdrop) }.toSet()
    val provider: MovieProvider? = if (BuildConfig.KKPHIM_METADATA_APPROVED) {
        KkMovieRepository(KkMovieApi(), dao, BuildConfig.KKPHIM_IMAGES_APPROVED, artwork,
            allowPlayback = BuildConfig.KKPHIM_PLAYBACK_ENABLED)
    } else null
    private val localCatalog = loadStitchCatalog()
    private val preview = if (provider == null && localCatalog.sample) localCatalog else Catalog(
        knownTitles = if (BuildConfig.DEBUG) OpenFilms.titles else emptyList(),
        licensedFilms = OpenFilms.licensedCatalog,
    )
    private val home = MutableStateFlow(if (provider != null) MovieGroup.homeSections.associateWith { CatalogShelf() } else emptyMap())
    private val genres = MutableStateFlow(emptyList<MovieFacet>())
    private val countries = MutableStateFlow(emptyList<MovieFacet>())
    val releaseYears = MutableStateFlow(emptyList<Int>())
    val facetsError = MutableStateFlow<String?>(null)
    private var facetsJob: Job? = null
    private val jobs = mutableMapOf<MovieGroup, Job>()
    private val shelfRequests = Semaphore(3)
    val searches = dao.searchHistory().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val details = MutableStateFlow<Map<String, Title>>(emptyMap())
    private val sources: PlaybackSourceProvider = ApprovedPlaybackSources(app.assets).let {
        if (BuildConfig.KKPHIM_PLAYBACK_ENABLED) KkPhimDebugPlaybackSources(it) else it
    }

    fun needsPlaybackDetail(title: Title): Boolean =
        BuildConfig.KKPHIM_PLAYBACK_ENABLED && provider != null && preview[title.id] == null &&
            title.episodes.none { episode -> episode.servers.any { it.hlsUrl != null } }

    val catalog = combine(home, genres, countries, dao.library(), details) { shelves, categories, regions, savedRows, opened ->
        val rows = if (provider == null) savedRows else savedRows.filterNot(::isPreviewEntry)
        val remote = shelves.values.flatMap(CatalogShelf::titles).distinctBy(Title::id)
        val listed = if (preview.sample) preview.titles else remote
        val listedById = listed.associateBy(Title::id)
        val stored = rows.mapNotNull { row -> preview[row.id] ?: opened[row.id] ?: listedById[row.id] ?: row.title()?.let { title ->
            val restored = if (BuildConfig.KKPHIM_IMAGES_APPROVED) title else title.copy(posterUrl = null, backdropUrl = null)
            restored.withLicensedArtwork(artwork[restored.id])
        } }
        val byId = (listed + stored + opened.values).associateBy(Title::id)
        val watched = rows.filter { it.watchedAt > 0 }.sortedByDescending(LibraryMovie::watchedAt)
        val viewingTimeByGenre = mutableMapOf<String, Long>()
        watched.forEach { row ->
            if (row.activelyWatchedMs > 0) {
                byId[row.id]?.genre?.split(',')?.map(String::trim)?.filter(String::isNotEmpty)?.distinct()?.forEach { genre ->
                    viewingTimeByGenre[genre] = viewingTimeByGenre.getOrDefault(genre, 0L) + row.activelyWatchedMs
                }
            }
        }
        fun watch(row: LibraryMovie): WatchSample? {
            val title = byId[row.id] ?: return null
            val left = ((row.durationMs - row.positionMs).coerceAtLeast(0) + 59_999) / 60_000
            val label = if (row.completed) "Đã xem xong" else if (row.durationMs > 0) "Còn $left phút" else "Đã xem"
            val episode = title.episodes.firstOrNull { it.id == row.episodeId }
            return WatchSample(title, if (row.durationMs > 0) (row.positionMs.toFloat() / row.durationMs).coerceIn(0f, 1f) else 0f,
                listOfNotNull(episode?.title, label).joinToString(" · "), episode?.number ?: row.episode,
                row.positionMs, row.durationMs, watchedAt = row.watchedAt)
        }
        val resume = watched.filterNot(LibraryMovie::hiddenFromResume).mapNotNull { row ->
            val last = watch(row) ?: return@mapNotNull null
            if (!row.completed) return@mapNotNull last
            val episodes = last.title.episodes.ifEmpty { row.title()?.episodes.orEmpty() }
            val currentEpisode = last.episode ?: return@mapNotNull null
            val completed = row.completedEpisodeIds()
            val next = episodes.asSequence().filter { it.number > currentEpisode && it.id !in completed }
                .minByOrNull(Episode::number) ?: return@mapNotNull null
            last.copy(episode = next.number, label = "Tập tiếp theo · ${next.title}",
                positionMs = 0, durationMs = 0, progress = 0f, nextEpisode = true)
        }
        preview.copy(titles = listed, knownTitles = preview.knownTitles + stored + opened.values, sections = shelves,
            viewingTimeMs = watched.sumOf(LibraryMovie::activelyWatchedMs),
            mostWatchedGenre = viewingTimeByGenre.maxByOrNull { it.value }?.key,
            genresFromProvider = categories, countriesFromProvider = regions,
            history = watched.mapNotNull(::watch), resume = resume,
            initialSaved = rows.filter { it.favoriteAt > 0 }.sortedByDescending(LibraryMovie::favoriteAt).map(LibraryMovie::id),
            watchlist = rows.filter { it.watchlistAt > 0 }.sortedByDescending(LibraryMovie::watchlistAt).map(LibraryMovie::id),
            completedEpisodes = watched.mapNotNull { row ->
                row.completedEpisodeIds().takeIf { it.isNotEmpty() }?.let { row.id to it }
            }.toMap())
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, preview.copy(resume = emptyList(), history = emptyList(),
        initialSaved = emptyList(), watchlist = emptyList(), sections = home.value, libraryLoading = true))

    init {
        if (provider != null) {
            refresh()
            reloadFacets()
        }
    }

    private fun isPreviewEntry(row: LibraryMovie): Boolean {
        val fixture = localCatalog[row.id] ?: return false
        val saved = row.title() ?: return false
        return saved.name == fixture.name && saved.original == fixture.original && saved.year == fixture.year && saved.kind == fixture.kind
    }

    fun reloadFacets() {
        val remote = provider ?: return
        if (facetsJob?.isActive == true) return
        facetsJob = viewModelScope.launch {
            val failed = mutableListOf<String>()
            suspend fun fetch(label: String, block: suspend () -> Unit) {
                try { block() } catch (_: IOException) { failed.add(label) }
            }
            coroutineScope {
                val jobs = listOf(async { fetch("thể loại") { genres.value = remote.facets(false) } },
                    async { fetch("quốc gia") { countries.value = remote.facets(true) } },
                    async { fetch("năm") { releaseYears.value = remote.years() } })
                jobs.forEach { it.await() }
            }
            facetsError.value = failed.takeIf { it.isNotEmpty() }?.joinToString(", ")?.let { "Không tải được bộ lọc $it." }
        }
    }

    fun refresh(force: Boolean = false) {
        if (provider == null) return
        (MovieGroup.preloaded + jobs.keys).distinct().forEach { loadShelf(it, force) }
        if (force && (genres.value.isEmpty() || countries.value.isEmpty() || releaseYears.value.isEmpty())) reloadFacets()
    }

    fun loadShelf(group: MovieGroup, force: Boolean = true) {
        val remote = provider ?: return
        if (!force && group in jobs) return
        jobs[group]?.cancel()
        jobs[group] = viewModelScope.launch {
            home.update { it + (group to (it[group] ?: CatalogShelf()).copy(loading = true, message = null)) }
            try {
                val page = shelfRequests.withPermit { remote.page(MovieQuery(group), 1, force) }
                home.update { it + (group to CatalogShelf(page.titles.take(12), loading = false, message = if (page.stale) "Đang hiển thị dữ liệu đã lưu." else null)) }
            } catch (error: IOException) {
                val message = (error as? MovieRequestError)?.description ?: "Không tải được danh mục."
                home.update { it + (group to (it[group] ?: CatalogShelf()).copy(loading = false, message = message)) }
            }
        }
    }

    fun rememberTitle(title: Title) {
        details.update { (it - title.id + (title.id to title)).entries.toList().takeLast(30).associate { entry -> entry.toPair() } }
    }

    suspend fun movieImages(id: String): List<MovieImage> =
        if (preview[id] != null) emptyList() else (provider as? KkMovieRepository)?.movieImages(id).orEmpty()

    suspend fun movieExtras(id: String): MovieExtras =
        if (preview[id] != null) MovieExtras() else (provider as? KkMovieRepository)?.movieExtras(id) ?: MovieExtras()

    suspend fun detail(id: String, force: Boolean = false): Title? = preview[id] ?: (
        provider?.detail(id, force)?.also(::rememberTitle) ?: catalog.value[id] ?: dao.entry(id)?.title())

    suspend fun source(title: Title, episode: Int?) = if (preview.sample && preview[title.id] != null) preview.previewMedia
        else sources.source(title, episode)

    suspend fun sourceChoices(title: Title, episode: Int?) = if (preview.sample && preview[title.id] != null)
        listOfNotNull(preview.previewMedia) else sources.choices(title, episode)

    suspend fun recordSearch(term: String) {
        val value = term.trim().take(150)
        val key = searchKey(value)
        if (key.isNotBlank()) dao.recordSearch(SearchEntry(key, value, System.currentTimeMillis()))
    }
}


internal data class LibraryContent(
    val watchlist: List<Title> = emptyList(),
    val favorites: List<Title> = emptyList(),
    val resume: List<WatchSample> = emptyList(),
    val history: List<WatchSample> = emptyList(),
)

internal suspend fun projectLibrary(catalog: Catalog, saved: List<String>, query: String,
                                    newestFirst: Boolean, recentFirst: Boolean): LibraryContent =
    withContext(Dispatchers.Default) {
        val tokens = searchKey(query).split(' ')
        fun films(ids: List<String>): List<Title> {
            val matches = ids.mapNotNull(catalog::get).filter { it.matchesTokens(tokens) }
            return if (newestFirst) matches.sortedByDescending(Title::year) else matches
        }
        fun samples(entries: List<WatchSample>): List<WatchSample> {
            val matches = entries.filter { it.title.matchesTokens(tokens) }
            return if (recentFirst) matches else matches.asReversed()
        }
        LibraryContent(films(catalog.watchlist), films(saved), samples(catalog.resume), samples(catalog.history))
    }
