package com.example.cinehub.stitch

import androidx.compose.runtime.Immutable

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

internal enum class MovieGroup(val path: String, val label: String, val country: String = "", val genre: String = "") {
    Featured("", "Phim nổi bật"), Recent("", "Phim mới cập nhật"), Movies("phim-le", "Phim lẻ"), Series("phim-bo", "Phim bộ"),
    Cinema("phim-chieu-rap", "Phim chiếu rạp"), Animation("hoat-hinh", "Hoạt hình"), Television("tv-shows", "TV Shows"),
    Korea("", "Phim Hàn Quốc", country = "han-quoc"), China("", "Phim Trung Quốc", country = "trung-quoc"),
    Western("", "Phim Âu Mỹ", country = "au-my"), Japan("", "Phim Nhật Bản", country = "nhat-ban"),
    Thailand("", "Phim Thái Lan", country = "thai-lan"), Action("", "Phim hành động", genre = "hanh-dong"),
    Romance("", "Phim tình cảm", genre = "tinh-cam"), Horror("", "Phim kinh dị", genre = "kinh-di"),
    ScienceFiction("", "Phim khoa học viễn tưởng", genre = "vien-tuong"), Period("", "Phim cổ trang", genre = "co-trang"),
    All("", "Tất cả phim");

    companion object {
        val preloaded = listOf(Featured, Recent, Movies, Series)
        val homeSections = entries.filterNot { it == All }
        val primary = entries.filter { it.country.isEmpty() && it.genre.isEmpty() }
    }
}

@Immutable
internal data class MovieFacet(val slug: String, val name: String)
internal data class MovieQuery(
    val group: MovieGroup = MovieGroup.Recent, val keyword: String = "", val genre: String = "", val country: String = "",
    val year: Int? = null, val language: String = "", val yearOrder: String? = null, val sortField: String = "year",
    val limit: Int = 24, val yearEnd: Int? = null,
)

internal enum class DetailLookup { Slug, LegacyId, V1, TmdbMovie, TmdbTv, Imdb }
@Immutable
internal data class MoviePage(val titles: List<Title>, val nextPage: Int?, val stale: Boolean = false)
@Immutable
internal data class CatalogShelf(val titles: List<Title> = emptyList(), val loading: Boolean = true, val message: String? = null)

internal interface MovieProvider {
    suspend fun page(query: MovieQuery, page: Int, force: Boolean = false): MoviePage
    suspend fun detail(slug: String, force: Boolean = false): Title
    suspend fun facets(country: Boolean): List<MovieFacet>
    suspend fun years(): List<Int>
}

internal class MovieRequestError(val httpStatus: Int? = null, cause: Throwable? = null) : IOException(cause) {
    val description get() = when (httpStatus) {
        403 -> "Nguồn dữ liệu từ chối truy cập."
        404 -> "Không tìm thấy nội dung trên nguồn dữ liệu."
        429 -> "Nguồn dữ liệu đang giới hạn yêu cầu. Vui lòng thử lại sau."
        in 500..599 -> "Nguồn dữ liệu tạm gián đoạn. Vui lòng thử lại."
        else -> if (cause is JSONException) "Nguồn dữ liệu trả về định dạng chưa hỗ trợ."
            else "Không kết nối được với nguồn dữ liệu. Vui lòng thử lại."
    }
}

internal class KkMovieApi(
    private val base: HttpUrl = "https://phimapi.com/".toHttpUrl(),
    private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS)
        .connectTimeout(6, TimeUnit.SECONDS).followRedirects(false).retryOnConnectionFailure(false).build(),
) {

    fun pageUrl(query: MovieQuery, page: Int, latestSuffix: String = ""): HttpUrl = base.newBuilder().apply {
        val genre = query.genre.ifBlank { query.group.genre }
        val country = query.country.ifBlank { query.group.country }
        val dedicated = query.keyword.isBlank() && (query.group == MovieGroup.Recent || query.group.genre.isNotBlank() || query.group.country.isNotBlank())
        val facet = when {
            !dedicated -> null
            country.isNotBlank() -> "quoc-gia" to country
            genre.isNotBlank() -> "the-loai" to genre
            query.year != null && query.yearEnd == null -> "nam" to query.year.toString()
            else -> null
        }
        if (query.keyword.isNotBlank()) {
            addPathSegments("v1/api/tim-kiem")
            addQueryParameter("keyword", query.keyword.trim())
        } else if (query.group == MovieGroup.Featured && genre.isBlank() && country.isBlank() &&
            query.year == null && query.language.isBlank() && query.yearOrder == null) {
            addPathSegments("v1/api/home")
        } else if (facet != null) {
            addPathSegments("v1/api/${facet.first}")
            addPathSegment(facet.second)
        } else if (query.group == MovieGroup.All) {
            addPathSegments("v1/api/danh-sach")
        } else if (query.group != MovieGroup.Recent || query.genre.isNotBlank() || query.country.isNotBlank() ||
            query.year != null || query.language.isNotBlank() || query.yearOrder != null || query.limit != 24) {
            addPathSegments("v1/api/danh-sach")
            addPathSegment(query.group.path.ifBlank { "phim-moi" })
        } else addPathSegments("danh-sach/phim-moi-cap-nhat$latestSuffix")
        addQueryParameter("page", page.coerceAtLeast(1).toString())
        if (query.keyword.isNotBlank() || query.group != MovieGroup.Recent || query.genre.isNotBlank() ||
            query.country.isNotBlank() || query.year != null || query.language.isNotBlank() || query.yearOrder != null || query.limit != 24) {
            addQueryParameter("limit", query.limit.toString())
            if (facet?.first != "the-loai" && genre.isNotBlank()) addQueryParameter("category", genre)
            if (facet?.first != "quoc-gia" && country.isNotBlank()) addQueryParameter("country", country)
            if (facet?.first != "nam") query.year?.let { addQueryParameter("year", listOfNotNull(it, query.yearEnd).joinToString(",")) }
            query.language.takeIf(String::isNotBlank)?.let { addQueryParameter("sort_lang", it) }
            query.yearOrder?.let { addQueryParameter("sort_field", query.sortField); addQueryParameter("sort_type", it) }
        }
    }.build()

    fun detailUrl(id: String, lookup: DetailLookup = DetailLookup.Slug): HttpUrl = base.newBuilder().apply {
        addPathSegments(when (lookup) {
            DetailLookup.Slug -> "phim"
            DetailLookup.LegacyId -> "phim/id"
            DetailLookup.V1 -> "v1/api/phim"
            DetailLookup.TmdbMovie -> "tmdb/movie"
            DetailLookup.TmdbTv -> "tmdb/tv"
            DetailLookup.Imdb -> "imdb/title"
        })
        addPathSegment(id)
    }.build()

    fun detailExtraUrl(slug: String, endpoint: String) = detailUrl(slug, DetailLookup.V1).newBuilder().addPathSegment(endpoint).build()
    fun facetsUrl(country: Boolean): HttpUrl = base.newBuilder().addPathSegment(if (country) "quoc-gia" else "the-loai").build()

    suspend fun get(url: HttpUrl): String {
        for (attempt in 0..1) {
            try { return request(url) } catch (error: MovieRequestError) {
                if (attempt == 1 || (error.httpStatus != null && error.httpStatus !in 500..503)) throw error
                delay(450L)
            }
        }
        throw MovieRequestError()
    }

    private suspend fun request(url: HttpUrl): String = suspendCancellableCoroutine { continuation ->
        val call = client.newCall(Request.Builder().url(url).header("Accept", "application/json").build())
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) continuation.resumeWithException(MovieRequestError(cause = e))
            }

            override fun onResponse(call: Call, response: Response) {
                val result = runCatching {
                    response.use {
                        if (!it.isSuccessful) throw MovieRequestError(it.code)
                        val body = it.body?.source() ?: throw MovieRequestError(cause = JSONException("Empty response"))
                        body.readUtf8()
                    }
                }
                if (continuation.isActive) result.fold(continuation::resume) {
                    continuation.resumeWithException(if (it is MovieRequestError) it else MovieRequestError(cause = it))
                }
            }
        })
    }
}

internal class KkMovieRepository(private val api: KkMovieApi, private val dao: MovieDao, private val allowImages: Boolean,
                                 private val approvedArtwork: Map<String, LicensedArtwork> = emptyMap(),
                                 private val allowPlayback: Boolean = false) : MovieProvider {
    private val extraLocks = List(16) { Mutex() }
    private val extraRequests = Semaphore(3)

    override suspend fun page(query: MovieQuery, page: Int, force: Boolean): MoviePage {
        val keyword = query.keyword.trim()
        val identifier = when {
            keyword.matches(Regex("tt[0-9]+")) -> DetailLookup.Imdb to keyword
            keyword.matches(Regex("id:[a-zA-Z0-9]+")) -> DetailLookup.LegacyId to keyword.substringAfter(':')
            keyword.matches(Regex("tmdb:movie:[0-9]+")) -> DetailLookup.TmdbMovie to keyword.substringAfterLast(':')
            keyword.matches(Regex("tmdb:tv:[0-9]+")) -> DetailLookup.TmdbTv to keyword.substringAfterLast(':')
            else -> null
        }
        if (identifier != null && page == 1 && query.genre.isBlank() && query.country.isBlank() && query.year == null) {
            return MoviePage(listOf(detailBy(identifier.second, identifier.first, force)), null)
        }
        val url = api.pageUrl(query, page)
        return try { readPage(url, page, force) } catch (error: MovieRequestError) {
            if (!error.isContractFailure) throw error
            if (query.group.path.isNotBlank() && url.queryParameterNames == setOf("page", "limit")) {
                val legacy = url.newBuilder().removePathSegment(0).removePathSegment(0).removeAllQueryParameters("limit").build()
                return readPage(legacy, page, force)
            }
            if (!url.encodedPath.endsWith("/phim-moi-cap-nhat")) throw error
            try { readPage(api.pageUrl(query, page, "-v3"), page, force) } catch (fallback: MovieRequestError) {
                if (!fallback.isContractFailure) throw fallback
                readPage(api.pageUrl(query, page, "-v2"), page, force)
            }
        }
    }

    private suspend fun readPage(url: HttpUrl, page: Int, force: Boolean) = cached(url, force, 15 * 60_000L) { json, stale ->
        val data = json.optJSONObject("data") ?: json
        val items = data.getJSONArray("items")
        val imageBase = data.text("APP_DOMAIN_CDN_IMAGE") ?: data.text("pathImage")
        val movies = items.objects().mapNotNull { movie(it, imageBase, allowImages) }.distinctBy(Title::id)
            .map { it.withLicensedArtwork(approvedArtwork[it.id]) }
        val paging = data.optJSONObject("pagination") ?: data.optJSONObject("params")?.optJSONObject("pagination")
        val current = paging?.optInt("currentPage", page) ?: page
        val pageSize = paging?.optInt("totalItemsPerPage") ?: 0
        val itemCount = paging?.optLong("totalItems") ?: 0L
        val total = paging?.optLong("totalPages")?.takeIf { it > 0 }
            ?: if (pageSize > 0) (itemCount + pageSize - 1) / pageSize else 0L
        val next = (current + 1).takeIf { current == page && page < total && items.length() > 0 }
        MoviePage(movies, next, stale)
    }

    override suspend fun detail(slug: String, force: Boolean): Title {
        return try { detailBy(slug, DetailLookup.Slug, force) } catch (error: MovieRequestError) {
            if (!error.isContractFailure) throw error
            detailBy(slug, DetailLookup.V1, force)
        }
    }

    suspend fun detailBy(id: String, lookup: DetailLookup, force: Boolean = false) =
        cached(api.detailUrl(id, lookup), force, if (allowPlayback) 10 * 60_000L else 12 * 60 * 60_000L) { json, _ ->
            val envelope = json.optJSONObject("data") ?: json
            val item = envelope.optJSONObject("movie") ?: envelope.getJSONObject("item")
            val servers = envelope.optJSONArray("episodes") ?: item.optJSONArray("episodes")
            val episodes = servers.objects().flatMap { server ->
                server.optJSONArray("server_data").objects().mapNotNull { entry ->
                    val slug = entry.text("slug") ?: return@mapNotNull null
                    val label = entry.text("name") ?: return@mapNotNull null
                    if (slug.equals("trailer", true)) return@mapNotNull null
                    val source = EpisodeServer(server.text("server_name"), entry.text("filename"),
                        entry.optBoolean("hasDirectHls"), entry.optBoolean("hasEmbed"),
                        if (allowPlayback) kkPhimHlsUrl(entry.text("link_m3u8")) else null)
                    Episode(0, label, "", "", slug, listOf(source))
                }
            }.groupBy(Episode::id).values.map { group -> group.first().copy(servers = group.flatMap(Episode::servers).distinct()) }
                .sortedBy { it.id.removePrefix("tap-").toIntOrNull() ?: Int.MAX_VALUE }
                .mapIndexed { index, episode -> episode.copy(number = index + 1) }
            val cdn = envelope.text("APP_DOMAIN_CDN_IMAGE") ?: envelope.text("pathImage") ?: "https://phimimg.com"
            val title = movie(item, cdn, allowImages) ?: throw JSONException("Movie identity")
            if ((lookup == DetailLookup.Slug || lookup == DetailLookup.V1) && title.id != id) {
                throw JSONException("Movie slug does not match the requested title")
            }
            title.copy(episodes = episodes).withLicensedArtwork(approvedArtwork[title.id])
        }

    suspend fun movieExtras(slug: String): MovieExtras = coroutineScope {
        val images = async { movieImages(slug) }
        val credits = async { optional { extra(slug, "peoples") { decodeMovieCredits(it, allowImages) } }.orEmpty() }
        val keywords = async { optional { extra(slug, "keywords", ::decodeMovieKeywords) }.orEmpty() }
        MovieExtras(images.await(), credits.await(), keywords.await())
    }

    suspend fun movieImages(slug: String): List<MovieImage> =
        if (allowImages) optional { extra(slug, "images", ::decodeMovieImages) }.orEmpty() else emptyList()

    private suspend fun <T> extra(slug: String, endpoint: String, decode: (JSONObject) -> T): T {
        val url = api.detailExtraUrl(slug, endpoint)
        val lock = extraLocks[(url.hashCode() and Int.MAX_VALUE) % extraLocks.size]
        // Share the normal Room cache between visible rails, hero, detail and gallery.
        return lock.withLock {
            extraRequests.withPermit {
                cached(url, false, 24 * 60 * 60_000L) { json, _ ->
                    val data = json.getJSONObject("data")
                    if (data.text("slug") != slug) throw JSONException("Artwork metadata slug mismatch")
                    decode(data)
                }
            }
        }
    }

    private suspend fun <T> optional(block: suspend () -> T): T? = try { block() } catch (_: IOException) { null }

    override suspend fun facets(country: Boolean) = cached(api.facetsUrl(country), false, 24 * 60 * 60_000L) { json, _ ->
        json.getJSONObject("data").getJSONArray("items").objects().mapNotNull {
            val slug = it.text("slug") ?: return@mapNotNull null
            val name = it.text("name") ?: return@mapNotNull null
            MovieFacet(slug, name)
        }.distinctBy(MovieFacet::slug)
    }

    override suspend fun years() = cached(api.facetsUrl(false).newBuilder().setPathSegment(0, "nam-phat-hanh").build(),
        false, 24 * 60 * 60_000L) { json, _ ->
        json.getJSONObject("data").getJSONArray("items").objects().mapNotNull { it.optInt("year").takeIf { value -> value > 0 } }
            .distinct().sortedDescending()
    }

    private suspend fun <T> cached(url: HttpUrl, force: Boolean, ttl: Long, decode: (JSONObject, Boolean) -> T): T = withContext(Dispatchers.IO) {
        val playbackKey = if (allowPlayback) "hls" else "facts"
        val key = "kkphim-$playbackKey-v1:${if (allowImages) "images" else "text"}:$url"
        val old = dao.cached(key)
        val now = System.currentTimeMillis()
        fun parse(value: String, stale: Boolean): T {
            val root = JSONObject(value)
            val status = root.opt("status")
            if (status != true && status != "success" && root.opt("success") != true) throw JSONException("Status")
            return decode(root, stale)
        }
        if (!force && old != null && now - old.savedAt in 0..ttl) {
            try { return@withContext parse(old.payload, false) } catch (_: JSONException) { /* Refresh damaged cache. */ }
        }
        try {
            val raw = api.get(url)
            val cacheable = JSONObject(raw)
            val data = cacheable.optJSONObject("data") ?: cacheable
            val movieNodes = listOfNotNull(data.optJSONObject("movie"), data.optJSONObject("item"))
            (data.optJSONArray("items").objects() + movieNodes).forEach { item ->
                item.remove("content")
                item.put("trailerDeclared", item.text("trailer_url") != null)
                item.remove("trailer_url")
                item.put("artworkDeclared", item.text("poster_url") != null || item.text("thumb_url") != null)
                if (!allowImages) {
                    item.remove("poster_url")
                    item.remove("thumb_url")
                }
            }
            (data.optJSONArray("episodes").objects() + movieNodes.flatMap { it.optJSONArray("episodes").objects() }).forEach { group ->
                group.optJSONArray("server_data").objects().forEach { entry ->
                    entry.put("hasDirectHls", entry.hasMediaUrl("link_m3u8"))
                    entry.put("hasEmbed", entry.hasMediaUrl("link_embed"))
                    entry.remove("link_embed")
                    if (!allowPlayback) entry.remove("link_m3u8")
                }
            }
            val payload = cacheable.toString()
            val parsed = parse(payload, false)
            dao.cache(MovieCache(key, payload, now))
            parsed
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            val failure = when (error) {
                is IOException -> error
                is JSONException -> MovieRequestError(cause = error)
                else -> throw error
            }
            if (old != null && now - old.savedAt in 0..(72 * 60 * 60_000L) && (failure as? MovieRequestError)?.httpStatus !in listOf(403, 404)) {
                try { return@withContext parse(old.payload, true) } catch (_: JSONException) { /* Keep the original failure. */ }
            }
            throw failure
        }
    }
}

private val MovieRequestError.isContractFailure get() = httpStatus == 404 || cause is JSONException

private fun JSONObject.hasMediaUrl(field: String) = text(field)?.toHttpUrlOrNull() != null

private fun movie(input: JSONObject, cdn: String?, images: Boolean): Title? {
    val slug = input.text("slug")?.takeIf { it.matches(Regex("[a-zA-Z0-9-]{1,256}")) } ?: return null
    val name = input.text("name") ?: return null
    fun names(key: String) = input.optJSONArray(key).objects().mapNotNull { it.text("name") }.joinToString(", ")
    fun image(key: String): String? {
        if (!images) return null
        return resolveMovieArtwork(input.text(key) ?: return null, cdn)
    }
    return Title(slug, name, input.text("origin_name") ?: name, input.optInt("year"), names("category"), names("country"),
        "",
        0, input.optJSONArray("actor").strings(), 0, 0, posterUrl = image("poster_url"), backdropUrl = image("thumb_url"),
        kind = input.text("type"), runtime = input.text("time"), quality = input.text("quality"), language = input.text("lang"),
        directors = input.optJSONArray("director").strings(), episodeTotal = input.text("episode_total"),
        episodeCurrent = input.text("episode_current"), publication = input.text("status"),
        tmdbId = input.optJSONObject("tmdb")?.text("id"), imdbId = input.optJSONObject("imdb")?.text("id"),
        artworkDeclared = input.opt("artworkDeclared") as? Boolean,
        trailerDeclared = input.opt("trailerDeclared") as? Boolean,
        tmdbRating = input.optJSONObject("tmdb")?.rating(), imdbRating = input.optJSONObject("imdb")?.rating())
}

internal fun resolveMovieArtwork(path: String, cdn: String?): String? {
    val root = cdn?.toHttpUrlOrNull()?.let { url ->
        if (url.encodedPath.endsWith('/')) url else url.newBuilder().addPathSegment("").build()
    }
    val explicit = path.toHttpUrlOrNull() ?: if (path.startsWith("//")) "https:$path".toHttpUrlOrNull() else null
    val url = explicit ?: root?.resolve(when {
        path.startsWith('/') || path.startsWith("uploads/") || path.startsWith("upload/") -> "/${path.trimStart('/')}"
        root.encodedPath != "/" -> path
        '/' in path -> "/$path"
        else -> "/uploads/movies/$path"
    }) ?: return null
    return url.takeIf { it.isHttps && it.host in KkArtworkHosts && it.username.isEmpty() && it.password.isEmpty() }?.toString()
}

internal val KkArtworkHosts = setOf("phimapi.com", "phimimg.com", "image.tmdb.org")

internal fun Title.withLicensedArtwork(artwork: LicensedArtwork?): Title = if (artwork == null) this else
    copy(posterUrl = artwork.poster ?: posterUrl, backdropUrl = artwork.backdrop ?: backdropUrl, licensedArtwork = artwork)

internal fun JSONObject.text(key: String): String? = opt(key)?.takeIf { it is String || it is Number }?.toString()?.trim()?.takeIf {
    it.isNotEmpty() && it != "null" && it != "0"
}
internal fun JSONArray?.objects(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull(::optJSONObject)
internal fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).mapNotNull { index ->
    (opt(index) as? String)?.trim()?.takeIf { it.isNotEmpty() }
}
