package com.example.cinehub.stitch

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import com.example.cinehub.R
import com.example.cinehub.searchKey
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Composable
internal fun LocalDataScreen(destination: SettingsDestination, dao: MovieDao, back: () -> Unit, clearCatalogPages: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<LibraryBackup?>(null) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    fun run(failure: String, action: suspend () -> String) {
        if (busy) return
        scope.launch {
            busy = true
            try { status = action() } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { status = failure }
            finally { busy = false }
        }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) run("Không ghi được tệp sao lưu.") { writeBackup(context.contentResolver, uri, dao.backup()); "Đã lưu bản sao thư viện." }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) run("Tệp sao lưu không hợp lệ hoặc không đọc được.") {
            pending = readBackup(context.contentResolver, uri)
            "Đã kiểm tra tệp. Xác nhận để thay thế thư viện hiện tại."
        }
    }
    val list = rememberLazyListState()
    SettingsPage(destination.title, list, "${destination.route}-list", back) { reveal ->
        if (destination == SettingsDestination.Storage) revealItem(reveal, "cache") {
            SettingsPanel {
                Column(Modifier.padding(CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    Heading("Bộ nhớ đệm", CineType.title)
                    Button("Xóa cache ảnh và danh mục", {
                        run("Không xóa được bộ nhớ đệm.") {
                            withContext(Dispatchers.IO) {
                                dao.clearCache()
                                val images = SingletonImageLoader.get(context)
                                images.memoryCache?.clear()
                                images.diskCache?.clear()
                            }
                            clearCatalogPages()
                            "Đã xóa bộ nhớ đệm."
                        }
                    }, Modifier.fillMaxWidth(), icon = R.drawable.ic_trash,
                        enabled = !busy, filled = false)
                }
            }
        }
        if (destination == SettingsDestination.Backup) revealItem(reveal, "backup") {
            SettingsPanel {
                Column(Modifier.padding(CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    Heading("Sao lưu thư viện", CineType.title)
                    Text("Bao gồm danh sách xem, tiến độ, lịch sử xem và lịch sử tìm kiếm.", CineType.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                        Button("Sao lưu", { save.launch("cinehub-thu-vien.json") }, Modifier.weight(1f), enabled = !busy)
                        Button("Khôi phục", { load.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                            Modifier.weight(1f), enabled = !busy, filled = false)
                    }
                }
            }
        }
        if (status.isNotBlank()) item("status") { Text(status, CineType.labelSmall) }
    }
    Sheet("Khôi phục thư viện", { pending = null }, visible = pending != null) {
        Heading("Khôi phục thư viện", modifier = Modifier.padding(vertical = CineSpace.gutter))
        Text("Nội dung trong tệp sẽ thay thế danh sách xem và lịch sử cục bộ trên thiết bị.")
        Row(Modifier.fillMaxWidth().padding(top = CineSpace.gutter), horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            Button("Hủy", { pending = null }, Modifier.weight(1f), filled = false)
            Button("Khôi phục", {
                val backup = pending
                pending = null
                if (backup != null) run("Không khôi phục được thư viện.") { dao.restore(backup); "Đã khôi phục thư viện." }
            }, Modifier.weight(1f), enabled = !busy)
        }
    }
}

private suspend fun writeBackup(resolver: ContentResolver, uri: Uri, backup: LibraryBackup) = withContext(Dispatchers.IO) {
    val titles = JSONArray(backup.titles.map { row ->
        JSONObject().put("id", row.id).put("snapshot", JSONObject(row.snapshot)).put("favoriteAt", row.favoriteAt)
            .put("watchedAt", row.watchedAt).put("episode", row.episode).put("episodeId", row.episodeId).put("sourceId", row.sourceId)
            .put("positionMs", row.positionMs).put("durationMs", row.durationMs).put("completed", row.completed)
            .put("hiddenFromResume", row.hiddenFromResume)
            .put("watchlistAt", row.watchlistAt).put("completedEpisodes", JSONArray(row.completedEpisodes))
            .put("activelyWatchedMs", row.activelyWatchedMs)
    })
    val history = JSONArray(backup.searches.map { JSONObject().put("term", it.term).put("at", it.searchedAt) })
    val data = JSONObject().put("version", 1).put("titles", titles).put("searches", history).toString()
    (resolver.openOutputStream(uri) ?: throw IOException()).bufferedWriter(Charsets.UTF_8).use { it.write(data) }
}

private suspend fun readBackup(resolver: ContentResolver, uri: Uri): LibraryBackup = withContext(Dispatchers.IO) {
    val limit = 2_000_000
    val text = (resolver.openInputStream(uri) ?: throw IOException()).bufferedReader(Charsets.UTF_8).use { input ->
        val result = StringBuilder()
        val buffer = CharArray(4096)
        while (true) {
            val size = input.read(buffer)
            if (size < 0) break
            require(result.length + size <= limit)
            result.append(buffer, 0, size)
        }
        result.toString()
    }
    val json = JSONObject(text)
    require(json.getInt("version") == 1)
    val rows = json.getJSONArray("titles")
    val terms = json.getJSONArray("searches")
    require(rows.length() <= 2000 && terms.length() <= 20)
    val titles = (0 until rows.length()).map { index ->
        val item = rows.getJSONObject(index)
        val id = item.getString("id")
        val snapshot = item.getJSONObject("snapshot")
        require(id.matches(Regex("[a-zA-Z0-9-]{1,256}")) && snapshot.getString("id") == id)
        val position = item.getLong("positionMs")
        val duration = item.getLong("durationMs")
        val favoriteAt = item.getLong("favoriteAt")
        val watchedAt = item.getLong("watchedAt")
        val watchlistAt = item.optLong("watchlistAt", favoriteAt)
        val completedEpisodes = item.optJSONArray("completedEpisodes") ?: JSONArray()
        require((0 until completedEpisodes.length()).all { completedEpisodes.opt(it) is String })
        require(position in 0..duration && favoriteAt >= 0 && watchedAt >= 0 && watchlistAt >= 0 &&
            (favoriteAt > 0 || watchedAt > 0 || watchlistAt > 0))
        LibraryMovie(id, snapshot.toString(), favoriteAt, watchedAt, item.optInt("episode").takeIf { it > 0 },
            item.text("episodeId"), item.text("sourceId"), position, duration, item.optBoolean("completed"),
            item.optBoolean("hiddenFromResume"), watchlistAt, completedEpisodes.toString(),
            item.optLong("activelyWatchedMs").coerceAtLeast(0))
            .also { require(it.title()?.name?.isNotBlank() == true) }
    }
    val search = (0 until terms.length()).map { index ->
        val item = terms.getJSONObject(index)
        val term = item.getString("term").trim()
        val key = searchKey(term)
        require(term.length in 1..150 && key.isNotBlank())
        SearchEntry(key, term, item.getLong("at").also { require(it >= 0) })
    }
    require(titles.distinctBy(LibraryMovie::id).size == titles.size && search.distinctBy(SearchEntry::key).size == search.size)
    LibraryBackup(titles, search)
}
