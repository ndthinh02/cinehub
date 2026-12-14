package com.example.cinehub.stitch

import android.content.res.AssetManager
import androidx.media3.common.MimeTypes
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONException
import org.json.JSONObject

internal interface PlaybackSourceProvider {
    suspend fun source(title: Title, episode: Int?): PlaybackSource?
    suspend fun choices(title: Title, episode: Int?): List<PlaybackSource>
}

internal class ApprovedPlaybackSources(assets: AssetManager) : PlaybackSourceProvider {
    private val catalog by lazy {
        try {
            assets.open("approved-playback.json").bufferedReader().use { parseApprovedPlaybackOptions(it.readText()) }
        } catch (_: IOException) {
            emptyMap()
        } catch (_: JSONException) {
            emptyMap()
        }
    }

    override suspend fun source(title: Title, episode: Int?): PlaybackSource? = choices(title, episode).firstOrNull()

    override suspend fun choices(title: Title, episode: Int?): List<PlaybackSource> {
        val key = if (episode == null) "movie" else title.episodes.firstOrNull { it.number == episode }?.id ?: return emptyList()
        return withContext(Dispatchers.IO) { catalog[title.id]?.get(key).orEmpty() }
    }
}

internal const val KkPhimSourcePrefix = "kkphim:"

internal class KkPhimDebugPlaybackSources(private val fallback: PlaybackSourceProvider) : PlaybackSourceProvider {
    override suspend fun source(title: Title, episode: Int?): PlaybackSource? = choices(title, episode).firstOrNull()

    override suspend fun choices(title: Title, episode: Int?): List<PlaybackSource> {
        val selected = when {
            episode != null -> title.episodes.firstOrNull { it.number == episode }
            title.series -> null
            else -> title.episodes.firstOrNull { it.id.equals("full", true) || it.id.equals("tap-full", true) }
                ?: title.episodes.singleOrNull()
        }
        val direct = selected?.let { kkPhimPlaybackOptions(title, it) }.orEmpty()
        return direct.ifEmpty { fallback.choices(title, episode) }
    }
}

internal fun kkPhimPlaybackOptions(title: Title, episode: Episode): List<PlaybackSource> =
    episode.servers.mapIndexedNotNull { index, server ->
        val url = kkPhimHlsUrl(server.hlsUrl) ?: return@mapIndexedNotNull null
        PlaybackSource(
            uri = url,
            sourceId = "$KkPhimSourcePrefix${title.id}:${episode.id}:$index",
            mimeType = MimeTypes.APPLICATION_M3U8,
            serverLabel = server.name,
        )
    }.distinctBy { it.serverLabel to it.uri }

internal fun kkPhimHlsUrl(value: String?): String? = approvedHttps(value)
    ?.takeIf { it.toHttpUrlOrNull()?.encodedPath?.endsWith(".m3u8", ignoreCase = true) == true }

internal fun parseApprovedPlayback(text: String): Map<String, Map<String, PlaybackSource>> =
    parseApprovedPlaybackOptions(text).mapValues { (_, episodes) -> episodes.mapValues { (_, options) -> options.first() } }

internal fun parseApprovedPlaybackOptions(text: String): Map<String, Map<String, List<PlaybackSource>>> {
    val root = JSONObject(text)
    if (root.has("version") && root.optInt("version") != 1) return emptyMap()
    val entries = if (root.has("version")) root.getJSONObject("titles") else root
    return buildMap {
        for (title in entries.keys()) {
            val group = entries.optJSONObject(title) ?: continue
            val sources = buildMap {
                for (episode in group.keys()) {
                    val items = group.optJSONArray(episode)?.objects() ?: listOfNotNull(group.optJSONObject(episode))
                    val options = items.mapNotNull { item ->
                    val id = item.text("id") ?: return@mapNotNull null
                    val url = approvedHttps(item.text("url")) ?: return@mapNotNull null
                    if (url.toHttpUrlOrNull()?.encodedPath?.substringAfterLast('.')?.lowercase() in setOf("html", "htm")) return@mapNotNull null
                    val mimeType = when (item.text("format")) {
                        "mp4" -> MimeTypes.VIDEO_MP4
                        "hls" -> MimeTypes.APPLICATION_M3U8
                        else -> return@mapNotNull null
                    }
                    val credit = item.text("attribution")
                    val license = approvedHttps(item.text("license"))
                    if (root.has("version") && (credit == null || license == null)) return@mapNotNull null
                    val captions = item.optJSONArray("subtitles").objects().mapNotNull { track ->
                        val uri = approvedHttps(track.text("url")) ?: return@mapNotNull null
                        val language = track.text("language") ?: return@mapNotNull null
                        SubtitleSource(uri, language, track.text("label") ?: language)
                    }
                    PlaybackSource(url, captions, sourceId = id, mimeType = mimeType, serverLabel = item.text("server"))
                    }.distinctBy(PlaybackSource::sourceId)
                    if (options.isNotEmpty()) put(episode, options)
                }
            }
            if (sources.isNotEmpty()) put(title, sources)
        }
    }
}

internal fun approvedHttps(value: String?): String? = value?.toHttpUrlOrNull()
    ?.takeIf { it.isHttps && it.username.isEmpty() && it.password.isEmpty() && it.fragment == null }?.toString()
