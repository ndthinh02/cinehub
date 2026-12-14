package com.example.cinehub.stitch

import androidx.compose.runtime.Immutable

import org.json.JSONObject

internal enum class MovieImageKind(val apiName: String, val label: String) {
    Backdrop("backdrop", "Ảnh nền"), Poster("poster", "Poster"),
}

@Immutable
internal data class MovieImage(
    val path: String, val kind: MovieImageKind, val width: Int, val height: Int,
    val language: String?, val variants: Map<Int, String>, val original: String?,
) {
    fun urlFor(targetWidth: Int, allowOriginal: Boolean = false): String? {
        val maximum = variants.keys.maxOrNull()
        if (allowOriginal && original != null && (maximum == null || (targetWidth > maximum && width > maximum))) {
            return original
        }
        val requestedWidth = targetWidth.coerceIn(1, width)
        val size = variants.keys.filter { it >= requestedWidth }.minOrNull() ?: maximum
        return variants[size]
    }
}

@Immutable
internal data class MovieCredit(
    val key: String, val name: String, val character: String?, val department: String, val avatar: String?,
)

@Immutable
internal data class MovieExtras(
    val images: List<MovieImage> = emptyList(),
    val credits: List<MovieCredit> = emptyList(),
    val keywords: List<String> = emptyList(),
)

private val tmdbFilePath = Regex("""/[a-zA-Z0-9_-]+\.(jpg|jpeg|png|webp)""", RegexOption.IGNORE_CASE)

private fun mediaUrl(base: String?, path: String): String? =
    base?.let { resolveMovieArtwork(it.trimEnd('/') + path, null) }

internal fun decodeMovieImages(data: JSONObject): List<MovieImage> {
    val imageSizes = data.optJSONObject("image_sizes")
    return data.optJSONArray("images").objects().mapNotNull { item ->
        val kind = MovieImageKind.entries.firstOrNull { it.apiName == item.text("type") } ?: return@mapNotNull null
        val path = item.text("file_path")?.takeIf(tmdbFilePath::matches) ?: return@mapNotNull null
        val width = item.optInt("width").takeIf { it > 0 } ?: return@mapNotNull null
        val height = item.optInt("height").takeIf { it > 0 } ?: return@mapNotNull null
        val sizes = imageSizes?.optJSONObject(kind.apiName) ?: return@mapNotNull null
        val variants = sizes.keys().asSequence().filter { it.startsWith("w") }.mapNotNull { size ->
            val pixels = size.drop(1).toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            mediaUrl(sizes.text(size), path)?.let { pixels to it }
        }.toMap()
        if (variants.isEmpty()) return@mapNotNull null
        MovieImage(path, kind, width, height, item.text("iso_639_1"), variants, mediaUrl(sizes.text("original"), path))
    }.distinctBy { it.kind to it.path }.sortedWith(compareBy<MovieImage> { it.kind }
        .thenBy { image ->
            when (image.kind) {
                MovieImageKind.Backdrop -> if (image.language == null) 0 else 1
                MovieImageKind.Poster -> when (image.language) { "vi" -> 0; "en" -> 1; null -> 2; else -> 3 }
            }
        }.thenByDescending(MovieImage::width))
}

internal fun decodeMovieCredits(data: JSONObject, allowImages: Boolean): List<MovieCredit> {
    val sizes = data.optJSONObject("profile_sizes")
    val avatarBase = if (allowImages) sizes?.text("w185") ?: sizes?.text("w45") else null
    return data.optJSONArray("peoples").objects().mapNotNull { item ->
        val department = item.text("known_for_department")?.takeIf { it == "Acting" || it == "Directing" }
            ?: return@mapNotNull null
        val name = item.text("name") ?: item.text("original_name") ?: return@mapNotNull null
        val role = item.text("character")
        val avatar = item.text("profile_path")?.takeIf(tmdbFilePath::matches)?.let { mediaUrl(avatarBase, it) }
        MovieCredit("${item.text("tmdb_people_id") ?: name}/$department/${role.orEmpty()}", name, role, department, avatar)
    }.distinctBy(MovieCredit::key)
}

internal fun decodeMovieKeywords(data: JSONObject): List<String> =
    data.optJSONArray("keywords").objects().mapNotNull { it.text("name_vn") ?: it.text("name") }
        .distinctBy(String::lowercase)

internal fun JSONObject.rating() = optDouble("vote_average").takeIf { it.isFinite() && it > 0 && it <= 10 }
