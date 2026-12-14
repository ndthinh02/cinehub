package com.example.cinehub.stitch

import android.content.res.AssetManager
import androidx.compose.runtime.staticCompositionLocalOf
import java.io.FileNotFoundException
import org.json.JSONObject

internal data class LicensedArtwork(val poster: String?, val backdrop: String?, val attribution: String, val license: String)

internal val LocalApprovedArtwork = staticCompositionLocalOf<Set<String>> { emptySet() }

internal fun loadApprovedArtwork(assets: AssetManager): Map<String, LicensedArtwork> = try {
    assets.open("approved-artwork.json").bufferedReader().use { parseApprovedArtwork(it.readText()) }
} catch (_: FileNotFoundException) { emptyMap() }

internal fun parseApprovedArtwork(text: String): Map<String, LicensedArtwork> {
    val root = JSONObject(text)
    require(root.getInt("version") == 1) { "Unsupported artwork catalog" }
    val entries = root.getJSONObject("titles")
    return buildMap {
        for (slug in entries.keys()) {
            val entry = entries.getJSONObject(slug)
            val poster = approvedHttps(entry.text("poster"))
            val backdrop = approvedHttps(entry.text("backdrop"))
            if (poster == null && backdrop == null) continue
            val credit = entry.text("attribution") ?: continue
            val license = approvedHttps(entry.text("license")) ?: continue
            put(slug, LicensedArtwork(poster, backdrop, credit, license))
        }
    }
}
