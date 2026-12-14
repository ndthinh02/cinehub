package com.example.cinehub

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.cinehub.stitch.KkMovieApi
import com.example.cinehub.stitch.KkMovieRepository
import com.example.cinehub.stitch.KkPhimDebugPlaybackSources
import com.example.cinehub.stitch.ApprovedPlaybackSources
import com.example.cinehub.stitch.OpenFilms
import com.example.cinehub.stitch.parseApprovedPlayback
import com.example.cinehub.stitch.parseApprovedPlaybackOptions
import com.example.cinehub.stitch.parseApprovedArtwork
import com.example.cinehub.stitch.resolveMovieArtwork
import com.example.cinehub.stitch.MovieCache
import com.example.cinehub.stitch.MovieDatabase
import com.example.cinehub.stitch.MovieDao
import com.example.cinehub.stitch.MovieGroup
import com.example.cinehub.stitch.MovieImageKind
import com.example.cinehub.stitch.MovieQuery
import com.example.cinehub.stitch.MovieRequestError
import com.example.cinehub.stitch.SearchEntry
import com.example.cinehub.stitch.Title
import com.example.cinehub.stitch.WatchProgress
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MovieIntegrationTest {
    @Test
    fun richMetadataUsesTypedImagesAndSharesConcurrentRequests(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, MovieDatabase::class.java).build()
        try {
            val calls = java.util.concurrent.ConcurrentHashMap<String, Int>()
            val client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                val endpoint = request.url.pathSegments.last()
                calls.merge(endpoint, 1, Int::plus)
                val slug = if (request.url.pathSegments.contains("wrong-film")) "other-film" else "fixture-film"
                val fields = when (endpoint) {
                    "images" -> """"image_sizes":{"backdrop":{"w300":"https://image.tmdb.org/t/p/w300",
                       "w1280":"https://image.tmdb.org/t/p/w1280","original":"https://image.tmdb.org/t/p/original"},
                       "poster":{"w185":"https://image.tmdb.org/t/p/w185"}},
                       "images":[{"type":"backdrop","file_path":"/frame.jpg","width":1920,"height":1080},
                                 {"type":"poster","file_path":"/cover.jpg","width":500,"height":750}]"""
                    "peoples" -> """"profile_sizes":{"w185":"https://image.tmdb.org/t/p/w185"},
                       "peoples":[{"tmdb_people_id":1,"name":"Diễn viên kiểm thử","character":"Vai diễn",
                                   "known_for_department":"Acting","profile_path":"/face.jpg"},
                                  {"tmdb_people_id":2,"name":"Đạo diễn kiểm thử","known_for_department":"Directing"}]"""
                    else -> """"keywords":[{"name":"original","name_vn":"Bản dịch"},{"name":"fallback"}]"""
                }
                response(request, 200, """{"success":true,"data":{"slug":"$slug",$fields}}""")
            }.build()
            val repository = KkMovieRepository(KkMovieApi(client = client), db.movies(), allowImages = true)
            val pendingImages = async { repository.movieImages("fixture-film") }
            val extras = repository.movieExtras("fixture-film")
            assertEquals(pendingImages.await(), extras.images)
            assertEquals(mapOf("images" to 1, "peoples" to 1, "keywords" to 1), calls)
            val backdrop = extras.images.first { it.kind == MovieImageKind.Backdrop }
            assertEquals("https://image.tmdb.org/t/p/w300/frame.jpg", backdrop.urlFor(260))
            assertEquals("https://image.tmdb.org/t/p/original/frame.jpg", backdrop.urlFor(1700, allowOriginal = true))
            assertEquals("https://image.tmdb.org/t/p/w185/cover.jpg", extras.images.last().urlFor(160))
            assertEquals("Vai diễn", extras.credits.first().character)
            assertEquals("https://image.tmdb.org/t/p/w185/face.jpg", extras.credits.first().avatar)
            assertEquals(listOf("Bản dịch", "fallback"), extras.keywords)
            assertTrue(repository.movieImages("wrong-film").isEmpty())
        } finally { db.close() }
    }

    @Test
    fun debugPlaybackUsesTheRequestedEpisodeAndFullMovieOnly(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, MovieDatabase::class.java).build()
        try {
            val slug = "matching-film"
            val fixture = """{"status":true,"movie":{"slug":"$slug","name":"Matching Film","type":"single",
                "poster_url":"matching.webp"},"episodes":[{"server_name":"Vietsub","server_data":[
                  {"slug":"tap-1","name":"1","link_m3u8":"https://example.test/one.m3u8"},
                  {"slug":"tap-2","name":"2","link_m3u8":"https://example.test/two.m3u8?token=example"},
                  {"slug":"full","name":"Full","link_m3u8":"https://example.test/full.m3u8",
                    "link_embed":"https://example.test/embed.html"}]},
                {"server_name":"Mirror","server_data":[
                  {"slug":"tap-2","name":"2","link_m3u8":"http://example.test/cleartext.m3u8"},
                  {"slug":"tap-2","name":"2","link_m3u8":"https://example.test/not-a-stream.html"}]}]}"""
            val client = OkHttpClient.Builder().addInterceptor { chain ->
                response(chain.request(), 200, fixture)
            }.build()
            val api = KkMovieApi(client = client)
            val debug = KkMovieRepository(api, db.movies(), allowImages = true, allowPlayback = true)
            val sources = KkPhimDebugPlaybackSources(ApprovedPlaybackSources(context.assets))
            val title = debug.detail(slug)
            assertEquals("https://phimimg.com/uploads/movies/matching.webp", title.posterUrl)
            assertEquals("https://example.test/full.m3u8", sources.source(title, null)?.uri)
            assertEquals(listOf("https://example.test/two.m3u8?token=example"), sources.choices(title, 2).map { it.uri })
            assertNull(sources.source(title, 99))
            assertNull(sources.source(title.copy(kind = "series"), null))
            val disabled = KkMovieRepository(api, db.movies(), allowImages = false).detail(slug)
            assertNull(disabled.posterUrl)
            assertNull(sources.source(disabled, 2))
            try {
                debug.detail("different-film")
                fail("A response for a different film must be rejected")
            } catch (_: MovieRequestError) {
                // The fallback endpoint must also reject the mismatched slug.
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun realV1DetailLoadsAfterSlugContractFailureAndKeepsServerLabels(): Unit = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val fixture = instrumentation.context.assets.open("kkphim-contract/detail-v1.json").bufferedReader().use { it.readText() }
        val db = Room.inMemoryDatabaseBuilder(instrumentation.targetContext, MovieDatabase::class.java).build()
        try {
            val slug = "duoc-su-tu-su-phan-3"
            val calls = java.util.concurrent.CopyOnWriteArrayList<String>()
            val client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                val path = request.url.encodedPath
                calls += path
                if (path == "/phim/$slug") response(request, 404, "{}")
                else if (path == "/v1/api/phim/$slug") response(request, 200, fixture)
                else response(request, 404, "{}")
            }.build()
            val title = KkMovieRepository(KkMovieApi(client = client), db.movies(), allowImages = false).detail(slug)
            assertEquals(slug, title.id)
            assertTrue(title.episodes.any { episode -> episode.servers.any { it.name?.isNotBlank() == true } })
            assertNotNull(title.tmdbId)
            assertNull(title.posterUrl)
            assertEquals(listOf("/phim/$slug", "/v1/api/phim/$slug"), calls.take(2))
        } finally { db.close() }
    }

    @Test
    fun artworkBasesAndOnlyApprovedDirectSourcesAreAccepted() {
        assertEquals("https://phimimg.com/uploads/movies/folder/poster.webp",
            resolveMovieArtwork("folder/poster.webp", "https://phimimg.com/uploads/movies/"))
        assertEquals("https://phimimg.com/uploads/movies/poster.webp",
            resolveMovieArtwork("poster.webp", "https://phimimg.com/uploads/movies"))
        assertEquals("https://phimimg.com/uploads/movies/poster.webp",
            resolveMovieArtwork("uploads/movies/poster.webp", "https://phimimg.com/uploads/movies/"))
        val licenses = parseApprovedArtwork("""{"version":1,"titles":{"film":{"poster":"https://example.test/p.webp",
            "attribution":"Artist","license":"https://example.test/license"}}}""")
        assertEquals("https://example.test/p.webp", licenses.getValue("film").poster)
        val sources = parseApprovedPlaybackOptions("""{"version":1,"titles":{"film":{"movie":[
          {"id":"a","format":"hls","url":"https://example.test/a.m3u8","license":"https://example.test/license","attribution":"Publisher"},
          {"id":"b","format":"mp4","url":"https://example.test/b.mp4","license":"https://example.test/license","attribution":"Publisher"},
          {"id":"embed","format":"mp4","url":"https://example.test/watch.html","license":"https://example.test/license","attribution":"Publisher"}
        ]}}}""")
        assertEquals(listOf("a", "b"), sources.getValue("film").getValue("movie").map { it.sourceId })
    }

    @Test
    fun loadsApprovedMovieAndRejectsEntriesWithoutRightsOrHttps() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val film = OpenFilms.titles.single()
        val sources = ApprovedPlaybackSources(context.assets)
        assertEquals("video/mp4", sources.source(film, null)?.mimeType)
        assertNull(sources.source(film, 1))
        assertNull(sources.source(film.copy(id = "another-title"), null))
        val parsed = parseApprovedPlayback("""{"version":1,"titles":{"series":{
            "tap-1":{"id":"verified-1","format":"hls","url":"https://example.test/video.m3u8",
              "license":"https://example.test/rights","attribution":"Example"},
            "tap-2":{"id":"missing-rights","format":"hls","url":"https://example.test/video.m3u8"},
            "tap-3":{"id":"cleartext","format":"mp4","url":"http://example.test/video.mp4",
              "license":"https://example.test/rights","attribution":"Example"}}}}""")
        assertEquals(setOf("tap-1"), parsed.getValue("series").keys)
    }

    @Test
    fun licensedFilmsUseTheirOwnArtworkAndPlayback() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sources = ApprovedPlaybackSources(context.assets)
        val (sintel, elephants) = OpenFilms.licensedCatalog
        assertEquals(listOf("Sintel", "Elephants Dream"), listOf(sintel.name, elephants.name))
        assertEquals(4, listOf(sintel.poster, sintel.backdrop, elephants.poster, elephants.backdrop).distinct().size)
        assertEquals("blender-durian-sintel-2010-1024", sources.source(sintel, null)?.sourceId)
        assertEquals("blender-orange-elephants-dream-2006-archive", sources.source(elephants, null)?.sourceId)
        assertNull(sources.source(elephants.copy(id = "voi-ma"), null))
        assertNull(sources.source(sintel, 1))
    }

    @Test
    fun libraryHistoryAndSearchSurviveDatabaseReopen() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "library-test-${System.nanoTime()}.db"
        val title = Title("room-test", "Phim kiểm tra Room", "Room test", 2024, "", "", "", 0, emptyList(), 0, 0)
        suspend fun database(action: suspend (MovieDao) -> Unit) {
            val db = Room.databaseBuilder(context, MovieDatabase::class.java, name).build()
            try { action(db.movies()) } finally { db.close() }
        }
        try {
            database { dao ->
                assertTrue(dao.toggleFavorite(title))
                dao.recordWatch(title, null, "approved-test", WatchProgress(22_000, 72_000, false))
                dao.recordSearch(SearchEntry("dien anh", "điện ảnh", 20))
                dao.cache(MovieCache("test", "{}", 20))
            }
            database { dao ->
                val stored = dao.library().first().single()
                assertTrue(stored.favoriteAt > 0)
                assertEquals(22_000L, stored.positionMs)
                assertEquals("approved-test", stored.sourceId)
                assertEquals("điện ảnh", dao.searchHistory().first().single().term)
                val backup = dao.backup()
                dao.hideResume(title.id)
                assertTrue(dao.entry(title.id)!!.hiddenFromResume)
                dao.clearHistory()
                assertEquals(0L, dao.entry(title.id)!!.watchedAt)
                assertTrue(dao.entry(title.id)!!.favoriteAt > 0)
                dao.clearCache()
                assertNull(dao.cached("test"))
                dao.restore(backup)
                assertEquals(22_000L, dao.entry(title.id)!!.positionMs)
                assertFalse(dao.entry(title.id)!!.hiddenFromResume)
                assertTrue(dao.toggleWatchlist(title))
                repeat(2) { assertFalse(dao.toggleFavorite(title, addIfMissing = false)) }
                val retained = requireNotNull(dao.entry(title.id))
                assertEquals(0L, retained.favoriteAt)
                assertTrue(retained.watchlistAt > 0)
                assertEquals(22_000L, retained.positionMs)
            }
        } finally { context.deleteDatabase(name) }
    }

    @Test
    fun buildsDocumentedRoutesAndEncodesVietnameseSearch() {
        val api = KkMovieApi()
        assertEquals("/v1/api/home", api.pageUrl(MovieQuery(MovieGroup.Featured), 1).encodedPath)
        assertEquals("/v1/api/quoc-gia/au-my", api.pageUrl(MovieQuery(MovieGroup.Western), 1).encodedPath)
        assertEquals("/v1/api/the-loai/vien-tuong", api.pageUrl(MovieQuery(MovieGroup.ScienceFiction), 2).encodedPath)
        assertEquals("/v1/api/danh-sach", api.pageUrl(MovieQuery(MovieGroup.All), 1).encodedPath)
        val latest = api.pageUrl(MovieQuery(), 2)
        assertEquals("/danh-sach/phim-moi-cap-nhat", latest.encodedPath)
        assertEquals("2", latest.queryParameter("page"))
        val filtered = api.pageUrl(MovieQuery(MovieGroup.Series, country = "han-quoc", year = 2024, yearOrder = "desc"), 1)
        assertEquals("/v1/api/danh-sach/phim-bo", filtered.encodedPath)
        assertEquals("han-quoc", filtered.queryParameter("country"))
        assertEquals("2024", filtered.queryParameter("year"))
        val search = api.pageUrl(MovieQuery(keyword = "điện ảnh & năm"), 2)
        assertEquals("/v1/api/tim-kiem", search.encodedPath)
        assertEquals("điện ảnh & năm", search.queryParameter("keyword"))
        assertTrue(search.isHttps)
    }

    @Test
    fun paginatesAndFallsBackToCacheOnlyForTransientFailures() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val requests = AtomicInteger()
        val status = AtomicInteger(200)
        val db = Room.inMemoryDatabaseBuilder(context, MovieDatabase::class.java).build()
        try {
            val api = KkMovieApi(client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                requests.incrementAndGet()
                val page = request.url.queryParameter("page")!!.toInt()
                val code = status.get()
                if (code == 0) throw IOException("Offline")
                val payload = """{"status":"success","data":{"items":[{"slug":"slug-$page","name":"Phim $page"}],
                    "params":{"pagination":{"currentPage":$page,"totalItems":3,"totalItemsPerPage":1}}}}"""
                response(request, code, payload)
            }.build())
            val repository = KkMovieRepository(api, db.movies(), allowImages = false)
            val query = MovieQuery(keyword = "phim")
            assertEquals(2, repository.page(query, 1).nextPage)
            assertEquals("slug-2", repository.page(query, 2).titles.single().id)
            assertEquals(2, requests.get())
            assertEquals("slug-1", repository.page(query, 1).titles.single().id)
            assertEquals(2, requests.get())
            status.set(0)
            val offline = repository.page(query, 1, force = true)
            assertTrue(offline.stale)
            assertEquals("slug-1", offline.titles.single().id)
            assertEquals(4, requests.get())
            status.set(403)
            val denied = runCatching { repository.page(query, 1, force = true) }.exceptionOrNull()
            assertEquals(403, (denied as MovieRequestError).httpStatus)
            assertEquals(5, requests.get())
        } finally { db.close() }
    }

    @Test
    fun normalizesImagePathsAndKeepsEpisodesIndependentOfPlaybackLinks() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, MovieDatabase::class.java).build()
        try {
            val film = """{"slug":"series-test","name":"Phim bộ thử nghiệm","type":"series","content":"External synopsis",
                "poster_url":"uploads/movies/2026/poster.webp"}"""
            val api = KkMovieApi(client = OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request()
                val payload = if (request.url.encodedPath.startsWith("/phim/")) """{"status":true,"movie":$film,"episodes":[
                    {"server_data":[{"slug":"tap-10","name":"Tập 10","link_m3u8":"https://example.test/video.m3u8"},
                    {"slug":"tap-02","name":"Tập 02"},{"slug":"trailer","name":"Trailer"}]},
                    {"server_data":[{"slug":"tap-02","name":"Tập 02 (lặp)"}]}]}"""
                else """{"status":true,"data":{"APP_DOMAIN_CDN_IMAGE":"https://phimimg.com","items":[$film]}}"""
                response(request, 200, payload)
            }.build())
            val dao = db.movies()
            val images = KkMovieRepository(api, dao, allowImages = true)
            val metadata = KkMovieRepository(api, dao, allowImages = false)
            val query = MovieQuery(MovieGroup.Series)
            assertEquals("https://phimimg.com/uploads/movies/2026/poster.webp", images.page(query, 1).titles.single().posterUrl)
            assertNull(metadata.page(query, 1).titles.single().posterUrl)
            val detail = metadata.detail("series-test")
            assertEquals(listOf("tap-02", "tap-10"), detail.episodes.map { it.id })
            assertTrue(detail.synopsis.isEmpty())
            val stored = dao.cached("kkphim-facts-v1:text:${api.detailUrl(detail.id)}")!!.payload
            assertFalse(stored.contains("example.test"))
            assertFalse(stored.contains("External synopsis"))
            assertFalse(stored.contains("poster.webp"))
        } finally { db.close() }
    }

    private fun response(request: okhttp3.Request, code: Int, json: String): Response = Response.Builder()
        .request(request).protocol(Protocol.HTTP_1_1).code(code).message("Fixture")
        .body(json.toResponseBody("application/json".toMediaType())).build()
}
