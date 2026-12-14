package com.example.cinehub.stitch

import android.content.Context
import androidx.room.Database
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "movie_cache")
internal data class MovieCache(@PrimaryKey val key: String, val payload: String, val savedAt: Long)

@Entity(tableName = "library_movies")
internal data class LibraryMovie(
    @PrimaryKey val id: String, val snapshot: String,
    val favoriteAt: Long = 0, val watchedAt: Long = 0, val episode: Int? = null, val episodeId: String? = null,
    val sourceId: String? = null, val positionMs: Long = 0, val durationMs: Long = 0, val completed: Boolean = false,
    val hiddenFromResume: Boolean = false,
    @ColumnInfo(defaultValue = "0") val watchlistAt: Long = 0,
    @ColumnInfo(defaultValue = "'[]'") val completedEpisodes: String = "[]",
    @ColumnInfo(defaultValue = "0") val activelyWatchedMs: Long = 0,
)

@Entity(tableName = "search_history")
internal data class SearchEntry(@PrimaryKey val key: String, val term: String, val searchedAt: Long)

@Dao
internal abstract class MovieDao {
    @Query("SELECT * FROM movie_cache WHERE `key` = :key") abstract suspend fun cached(key: String): MovieCache?
    @Upsert abstract suspend fun putCache(entry: MovieCache)
    @Query("DELETE FROM movie_cache WHERE `key` NOT IN (SELECT `key` FROM movie_cache ORDER BY savedAt DESC LIMIT 48)")
    protected abstract suspend fun pruneCache()
    @Transaction open suspend fun cache(entry: MovieCache) { putCache(entry); pruneCache() }
    @Query("DELETE FROM movie_cache") abstract suspend fun clearCache()

    @Query("SELECT * FROM library_movies") abstract fun library(): Flow<List<LibraryMovie>>
    @Query("SELECT * FROM library_movies WHERE id = :id") abstract suspend fun entry(id: String): LibraryMovie?
    @Upsert abstract suspend fun save(entry: LibraryMovie)
    @Query("DELETE FROM library_movies WHERE favoriteAt = 0 AND watchedAt = 0 AND watchlistAt = 0") protected abstract suspend fun pruneLibrary()
    @Query("UPDATE library_movies SET watchedAt = 0, episode = NULL, episodeId = NULL, sourceId = NULL, positionMs = 0, durationMs = 0, completed = 0, hiddenFromResume = 0, completedEpisodes = '[]', activelyWatchedMs = 0 WHERE (:id IS NULL OR id = :id)")
    protected abstract suspend fun resetHistory(id: String?)
    @Transaction open suspend fun clearHistory(id: String? = null) { resetHistory(id); pruneLibrary() }
    @Query("UPDATE library_movies SET hiddenFromResume = 1 WHERE id = :id") abstract suspend fun hideResume(id: String)

    @Transaction open suspend fun toggleFavorite(title: Title, addIfMissing: Boolean = true): Boolean {
        val old = entry(title.id) ?: LibraryMovie(title.id, title.snapshot())
        val saved = old.favoriteAt == 0L
        if (saved && !addIfMissing) return false
        save(old.copy(snapshot = title.snapshot(), favoriteAt = if (saved) System.currentTimeMillis() else 0))
        if (!saved) pruneLibrary()
        return saved
    }

    @Transaction open suspend fun toggleWatchlist(title: Title): Boolean {
        val old = entry(title.id) ?: LibraryMovie(title.id, title.snapshot())
        val added = old.watchlistAt == 0L
        save(old.copy(snapshot = title.snapshot(), watchlistAt = if (added) System.currentTimeMillis() else 0))
        if (!added) pruneLibrary()
        return added
    }

    @Transaction open suspend fun recordWatch(title: Title, episode: Int?, sourceId: String, progress: WatchProgress) {
        val old = entry(title.id) ?: LibraryMovie(title.id, title.snapshot())
        val episodeId = title.episodes.firstOrNull { it.number == episode }?.id
        val completedIds = if (progress.completed && episodeId != null) {
            JSONArray((old.completedEpisodeIds() + episodeId).toList()).toString()
        } else old.completedEpisodes
        save(old.copy(snapshot = title.snapshot(), watchedAt = System.currentTimeMillis(), episode = episode,
            episodeId = episodeId, sourceId = sourceId,
            positionMs = progress.position, durationMs = progress.duration, completed = progress.completed,
            hiddenFromResume = false, completedEpisodes = completedIds,
            activelyWatchedMs = old.activelyWatchedMs + progress.activeTimeMs))
    }

    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 20") abstract fun searchHistory(): Flow<List<SearchEntry>>
    @Upsert protected abstract suspend fun putSearch(entry: SearchEntry)
    @Query("DELETE FROM search_history WHERE `key` NOT IN (SELECT `key` FROM search_history ORDER BY searchedAt DESC LIMIT 20)")
    protected abstract suspend fun pruneSearch()
    @Transaction open suspend fun recordSearch(entry: SearchEntry) { putSearch(entry); pruneSearch() }
    @Query("DELETE FROM search_history WHERE (:key IS NULL OR `key` = :key)") abstract suspend fun clearSearch(key: String? = null)

    @Query("SELECT * FROM library_movies") protected abstract suspend fun librarySnapshot(): List<LibraryMovie>
    @Query("SELECT * FROM search_history") protected abstract suspend fun searchSnapshot(): List<SearchEntry>
    @Query("DELETE FROM library_movies") protected abstract suspend fun deleteLibrary()
    @Insert(onConflict = OnConflictStrategy.ABORT) protected abstract suspend fun insertLibrary(rows: List<LibraryMovie>)
    @Insert(onConflict = OnConflictStrategy.ABORT) protected abstract suspend fun insertSearch(rows: List<SearchEntry>)
    @Transaction open suspend fun backup() = LibraryBackup(librarySnapshot(), searchSnapshot())
    @Transaction open suspend fun restore(backup: LibraryBackup) {
        deleteLibrary()
        clearSearch()
        insertLibrary(backup.titles)
        insertSearch(backup.searches)
    }
}

@Database(entities = [MovieCache::class, LibraryMovie::class, SearchEntry::class], version = 3, exportSchema = false)
internal abstract class MovieDatabase : RoomDatabase() {
    abstract fun movies(): MovieDao
    companion object {
        val libraryMigration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE library_movies ADD COLUMN watchlistAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE library_movies ADD COLUMN completedEpisodes TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("UPDATE library_movies SET watchlistAt = favoriteAt")
            }
        }
        val watchTimeMigration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE library_movies ADD COLUMN activelyWatchedMs INTEGER NOT NULL DEFAULT 0")
            }
        }
        @Volatile private var instance: MovieDatabase? = null
        fun get(context: Context): MovieDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, MovieDatabase::class.java, "cinehub_movies.db")
                .addMigrations(libraryMigration, watchTimeMigration).build().also { instance = it }
        }
    }
}

internal data class WatchProgress(val position: Long, val duration: Long, val completed: Boolean, val activeTimeMs: Long = 0)
internal data class LibraryBackup(val titles: List<LibraryMovie>, val searches: List<SearchEntry>)

internal fun LibraryMovie.completedEpisodeIds(): Set<String> {
    val ids = JSONArray(completedEpisodes)
    return buildSet {
        for (index in 0 until ids.length()) add(ids.getString(index))
        if (completed) episodeId?.let(::add)
    }
}

internal fun Title.snapshot(): String = JSONObject().apply {
    put("id", id).put("name", name).put("original", original).put("year", year).put("genre", genre)
    put("country", country).put("synopsis", synopsis).put("minutes", minutes).put("poster", posterUrl).put("backdrop", backdropUrl)
    put("kind", kind).put("runtime", runtime).put("quality", quality).put("language", language)
    put("current", episodeCurrent).put("total", episodeTotal).put("publication", publication)
    put("cast", JSONArray(cast)).put("directors", JSONArray(directors))
    put("tmdb", tmdbId).put("imdb", imdbId).put("tmdbRating", tmdbRating).put("imdbRating", imdbRating)
    put("trailerDeclared", trailerDeclared)
    put("artworkDeclared", artworkDeclared).put("keywords", JSONArray(keywords))
    put("episodes", JSONArray(episodes.map { episode ->
        JSONObject().put("n", episode.number).put("id", episode.id).put("label", episode.title)
            .put("servers", JSONArray(episode.servers.map {
                JSONObject().put("name", it.name).put("filename", it.filename).put("hasDirectHls", it.hasDirectHls).put("hasEmbed", it.hasEmbed)
            }))
    }))
}.toString()

internal fun LibraryMovie.title(): Title? = runCatching {
    val json = JSONObject(snapshot)
    val name = json.getString("name")
    Title(id, name, json.text("original") ?: name, json.optInt("year"), json.text("genre").orEmpty(),
        json.text("country").orEmpty(), json.text("synopsis").orEmpty(), json.optInt("minutes"), json.optJSONArray("cast").strings(), 0, 0,
        episodes = json.optJSONArray("episodes").objects().mapNotNull { episode ->
            val number = episode.optInt("n").takeIf { it > 0 } ?: return@mapNotNull null
            Episode(number, episode.getString("label"), "", "", episode.getString("id"), episode.optJSONArray("servers").objects()
                .map { EpisodeServer(it.text("name"), it.text("filename"), it.optBoolean("hasDirectHls"), it.optBoolean("hasEmbed")) })
        }, posterUrl = json.text("poster"), backdropUrl = json.text("backdrop"), kind = json.text("kind"), runtime = json.text("runtime"),
        quality = json.text("quality"), language = json.text("language"), directors = json.optJSONArray("directors").strings(),
        episodeCurrent = json.text("current"), episodeTotal = json.text("total"), publication = json.text("publication"),
        tmdbId = json.text("tmdb"), imdbId = json.text("imdb"), tmdbRating = json.optDouble("tmdbRating").takeIf(Double::isFinite),
        artworkDeclared = json.opt("artworkDeclared") as? Boolean, trailerDeclared = json.opt("trailerDeclared") as? Boolean,
        keywords = json.optJSONArray("keywords").strings(), imdbRating = json.optDouble("imdbRating").takeIf(Double::isFinite))
}.getOrNull()
