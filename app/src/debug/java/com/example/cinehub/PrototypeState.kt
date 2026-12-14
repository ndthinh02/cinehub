package com.example.cinehub

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray

internal enum class Mode(val label: String) { Dark("Tối"), Light("Sáng"), System("Hệ thống") }
internal enum class Accent(val label: String, val dark: Long, val light: Long) {
    Copper("Đồng", 0xFFF0B583, 0xFF84471D), Mint("Bạc hà", 0xFFA6DBC6, 0xFF215F4C),
    Lilac("Tử đinh hương", 0xFFCDB8F5, 0xFF63428D)
}
internal data class Look(
    val mode: Mode = Mode.Dark, val accent: Accent = Accent.Copper, val adaptive: Boolean = true,
    val motion: Float = 1f, val blur: Float = .45f, val haptic: Boolean = true, val reduced: Boolean = false
)

internal data class Viewing(val film: Film, val episode: Int = 1, val position: Float = 0f) {
    val duration get() = film.minutes * 60
    val progress get() = (position / duration).coerceIn(0f, 1f)
}

internal data class FilmNotice(val id: String, val film: Film, val title: String, val text: String, val whenLabel: String)

internal class PrototypeState(private val preferences: SharedPreferences? = null) {
    var look by mutableStateOf(readLook())
        private set
    var favorites by mutableStateOf(readList("favorites"))
        private set
    var following by mutableStateOf(readList("following"))
        private set
    var searches by mutableStateOf(readList("searches"))
        private set
    var read by mutableStateOf(readList("read"))
        private set
    var noticesEnabled by mutableStateOf(preferences?.getBoolean("notice", true) ?: true)
        private set
    var defaultQuality by mutableStateOf(preferences?.getString("quality", "Tự động") ?: "Tự động")
        private set
    var history by mutableStateOf(readHistory())
        private set
    var active by mutableStateOf<Viewing?>(null)
        private set
    var playing by mutableStateOf(false)
        private set
    var collapsed by mutableStateOf(false)
        private set
    var trailer by mutableStateOf(false)
        private set
    var quality by mutableStateOf(defaultQuality)
    var speed by mutableStateOf(1f)
    val notices = listOf(
        FilmNotice("premiere", MockCatalog.films[0], "Phim mới trong tuyển tập", "Thành phố tương lai đã có trong tuyển tập điện ảnh.", "Hôm nay"),
        FilmNotice("episode", MockCatalog.films.last(), "Tập mới vừa cập nhật", "Băng đảng bóng đêm · Tập 3", "Hôm qua"),
    )

    fun updateLook(value: Look) {
        look = value
        preferences?.edit()?.putString("mode", value.mode.name)?.putString("accent", value.accent.name)
            ?.putBoolean("adaptive", value.adaptive)?.putFloat("motion", value.motion)?.putFloat("blur", value.blur)
            ?.putBoolean("haptic", value.haptic)?.putBoolean("reduced", value.reduced)?.apply()
    }
    fun toggleFavorite(film: Film) {
        favorites = toggle(favorites, film.id)
        save("favorites", favorites)
    }
    fun toggleFollow(film: Film) {
        following = toggle(following, film.id)
        save("following", following)
    }
    fun record(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        searches = (listOf(clean) + searches.filterNot { searchKey(it) == searchKey(clean) }).take(8)
        save("searches", searches)
    }
    fun clearSearches() {
        searches = emptyList()
        save("searches", searches)
    }
    fun markRead(ids: List<String>) {
        read = (read + ids).distinct()
        save("read", read)
    }
    fun setNotifications(enabled: Boolean) {
        noticesEnabled = enabled
        preferences?.edit()?.putBoolean("notice", enabled)?.apply()
    }
    fun setPreferredQuality(value: String) {
        defaultQuality = value
        preferences?.edit()?.putString("quality", value)?.apply()
    }

    fun open(film: Film, episode: Int? = null, isTrailer: Boolean = false) {
        commit()
        val previous = history.firstOrNull { it.film == film }
        active = if (!isTrailer && previous != null && (episode == null || episode == previous.episode)) previous
        else Viewing(film, episode ?: 1)
        trailer = isTrailer
        playing = false
        collapsed = false
        quality = defaultQuality
    }
    fun togglePlay() {
        if (active == null) return
        if (!playing && (active?.position ?: 0f) >= duration()) seek(0f)
        playing = !playing
    }
    fun duration() = if (trailer) 90 else active?.duration ?: 1
    fun seek(value: Float) {
        val item = active ?: return
        active = item.copy(position = value.coerceIn(0f, duration().toFloat()))
        if (value >= duration()) playing = false
    }
    fun selectEpisode(episode: Int) {
        val item = active ?: return
        if (episode !in 1..item.film.episodes || episode == item.episode) return
        active = item.copy(episode = episode, position = 0f)
        commit()
    }
    fun minimize() {
        if (active != null) {
            collapsed = true
            commit()
        }
    }
    fun expand() { collapsed = false }
    fun close() {
        commit()
        playing = false
        collapsed = false
        active = null
    }
    fun commit() {
        val item = active ?: return
        if (trailer || item.position == 0f && history.firstOrNull { it.film == item.film } == item) return
        history = listOf(item) + history.filterNot { it.film == item.film }
        saveHistory()
    }
    fun removeHistory(film: Film) {
        history = history.filterNot { it.film == film }
        if (active?.film == film) {
            active = null
            collapsed = false
            playing = false
        }
        saveHistory()
    }
    fun clearHistory() {
        active = null
        collapsed = false
        playing = false
        history = emptyList()
        saveHistory()
    }

    private fun saveHistory() = save("history", history.map { "${it.film.id}:${it.episode}:${it.position}" })
    private fun save(key: String, list: List<String>) {
        preferences?.edit()?.putString(key, JSONArray(list).toString())?.apply()
    }
    private fun readList(key: String): List<String> = runCatching {
        val values = JSONArray(preferences?.getString(key, "[]") ?: "[]")
        List(values.length()) { values.getString(it) }
    }.getOrDefault(emptyList())
    private fun readHistory(): List<Viewing> =
        if (preferences?.contains("history") != true) listOf(Viewing(MockCatalog.films.last(), 2, 830f))
        else readList("history").mapNotNull {
            val fields = it.split(':')
            val film = MockCatalog.byId(fields[0]) ?: return@mapNotNull null
            Viewing(film, fields.getOrNull(1)?.toIntOrNull()?.coerceIn(1, film.episodes) ?: 1,
                fields.getOrNull(2)?.toFloatOrNull()?.coerceIn(0f, film.minutes * 60f) ?: 0f)
        }
    private fun readLook() = Look(
        mode = Mode.entries.firstOrNull { it.name == preferences?.getString("mode", null) } ?: Mode.Dark,
        accent = Accent.entries.firstOrNull { it.name == preferences?.getString("accent", null) } ?: Accent.Copper,
        adaptive = preferences?.getBoolean("adaptive", true) ?: true,
        motion = preferences?.getFloat("motion", 1f) ?: 1f,
        blur = preferences?.getFloat("blur", .45f) ?: .45f,
        haptic = preferences?.getBoolean("haptic", true) ?: true,
        reduced = preferences?.getBoolean("reduced", false) ?: false,
    )
    private fun toggle(list: List<String>, id: String) = if (id in list) list - id else listOf(id) + list
}

