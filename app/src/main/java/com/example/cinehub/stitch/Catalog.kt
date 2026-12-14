package com.example.cinehub.stitch

import androidx.compose.runtime.Immutable

import androidx.annotation.DrawableRes
import com.example.cinehub.searchKey

@Immutable
internal data class Episode(val number: Int, val title: String, val duration: String, val synopsis: String,
                            val id: String = number.toString(), val servers: List<EpisodeServer> = emptyList())

@Immutable
internal data class EpisodeServer(
    val name: String?, val filename: String?, val hasDirectHls: Boolean = false, val hasEmbed: Boolean = false,
    val hlsUrl: String? = null,
)

@Immutable
internal data class Title(
    val id: String,
    val name: String,
    val original: String,
    val year: Int,
    val genre: String,
    val country: String,
    val synopsis: String,
    val minutes: Int,
    val cast: List<String>,
    @param:DrawableRes val poster: Int,
    @param:DrawableRes val backdrop: Int,
    val episodes: List<Episode> = emptyList(),
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val kind: String? = null,
    val runtime: String? = null,
    val quality: String? = null,
    val language: String? = null,
    val directors: List<String> = emptyList(),
    val episodeTotal: String? = null,
    val episodeCurrent: String? = null,
    val publication: String? = null,
    val tmdbId: String? = null,
    val imdbId: String? = null,
    val artworkDeclared: Boolean? = null,
    val keywords: List<String> = emptyList(),
    val licensedArtwork: LicensedArtwork? = null,
    val trailerDeclared: Boolean? = null,
    val tmdbRating: Double? = null,
    val imdbRating: Double? = null,
) {
    val series get() = kind != "single" && (kind == "series" || kind == "tvshows" || episodes.size > 1 ||
        (kind == "hoathinh" && (episodeTotal?.toIntOrNull() ?: 0) > 1) || (kind == null && episodes.isNotEmpty()))
    val metadata get() = listOfNotNull(year.takeIf { it > 0 }?.toString(), genre.takeIf(String::isNotBlank)).joinToString("  ·  ")
    val durationLabel get() = runtime ?: minutes.takeIf { it > 0 }?.let { "$it phút" }

    private val searchable = searchKey("$name $original $genre $country $year ${cast.joinToString(" ")}")

    fun matches(query: String): Boolean = matchesTokens(searchKey(query).split(' '))
    fun matchesTokens(tokens: List<String>): Boolean = tokens.all { it in searchable }
}

@Immutable
internal data class WatchSample(val title: Title, val progress: Float, val label: String, val episode: Int? = null,
                                val positionMs: Long = 0, val durationMs: Long = 0,
                                val watchedAt: Long = 0, val nextEpisode: Boolean = false)

internal data class Catalog(
    val titles: List<Title> = emptyList(),
    val resume: List<WatchSample> = emptyList(),
    val initialSaved: List<String> = emptyList(),
    val sample: Boolean = false,
    val previewMedia: PlaybackSource? = null,
    val history: List<WatchSample> = resume,
    val knownTitles: List<Title> = emptyList(),
    val sections: Map<MovieGroup, CatalogShelf> = emptyMap(),
    val genresFromProvider: List<MovieFacet> = emptyList(),
    val countriesFromProvider: List<MovieFacet> = emptyList(),
    val licensedFilms: List<Title> = emptyList(),
    val watchlist: List<String> = initialSaved,
    val completedEpisodes: Map<String, Set<String>> = emptyMap(),
    val libraryLoading: Boolean = false,
    val viewingTimeMs: Long = 0,
    val mostWatchedGenre: String? = null,
) {
    private val byId = (titles + knownTitles + licensedFilms).associateBy(Title::id)
    val featured = (sections[MovieGroup.Featured]?.titles?.takeIf { it.isNotEmpty() }
        ?: sections[MovieGroup.Recent]?.titles ?: titles).take(3)
    val recent = titles.sortedByDescending(Title::year)
    val genres = titles.map(Title::genre).distinct()
    val countries = titles.map(Title::country).distinct()

    operator fun get(id: String?) = byId[id]
}
