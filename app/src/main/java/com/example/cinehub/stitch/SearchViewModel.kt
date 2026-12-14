package com.example.cinehub.stitch

import androidx.compose.runtime.Immutable

import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
internal data class SearchUiState(
    val query: String = "",
    val kind: TitleKind = TitleKind.All,
    val order: Order = Order.Default,
    val genre: String = "",
    val country: String = "",
    val year: Int? = null,
    val yearEnd: Int? = null,
    val pageSize: Int = 24,
    val language: String = "",
    val filtersVisible: Boolean = false,
)

internal class SearchViewModel(private val saved: SavedStateHandle) : ViewModel() {
    private val mutableState = MutableStateFlow(saved.get<Bundle>("search")?.toSearchState() ?: SearchUiState())
    val state = mutableState.asStateFlow()

    fun update(change: (SearchUiState) -> SearchUiState) {
        val next = change(mutableState.value)
        if (next == mutableState.value) return
        saved["search"] = Bundle().apply {
            putString("query", next.query)
            putString("kind", next.kind.name)
            putString("order", next.order.name)
            putString("genre", next.genre)
            putString("country", next.country)
            next.year?.let { putInt("year", it) }
            next.yearEnd?.let { putInt("yearEnd", it) }
            putInt("pageSize", next.pageSize)
            putString("language", next.language)
            putBoolean("filtersVisible", next.filtersVisible)
        }
        mutableState.value = next
    }
}

private fun Bundle.toSearchState() = SearchUiState(
    query = getString("query").orEmpty(),
    kind = TitleKind.entries.firstOrNull { it.name == getString("kind") } ?: TitleKind.All,
    order = Order.entries.firstOrNull { it.name == getString("order") } ?: Order.Default,
    genre = getString("genre").orEmpty(),
    country = getString("country").orEmpty(),
    year = getInt("year").takeIf { it > 0 },
    yearEnd = getInt("yearEnd").takeIf { it > 0 },
    pageSize = getInt("pageSize", 24),
    language = getString("language").orEmpty(),
    filtersVisible = getBoolean("filtersVisible"),
)

internal suspend fun queryCatalog(query: () -> List<Title>): CatalogResult = try {
    val titles = withContext(Dispatchers.Default) { query() }
    CatalogResult(if (titles.isEmpty()) CatalogState.Empty else CatalogState.Results, titles)
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    CatalogResult(CatalogState.Error)
}

internal suspend fun projectSearchResults(base: CatalogResult, state: SearchUiState, remote: Boolean,
                                          licensed: List<Title>): CatalogResult = withContext(Dispatchers.Default) {
    val result = if (remote) base.copy(titles = base.titles.filter(state.kind::includes)) else base
    if (state.query.isBlank() || state.language.isNotBlank() ||
        (state.genre.isNotBlank() && state.genre != "hoat-hinh") ||
        (state.country.isNotBlank() && state.country != "ha-lan")
    ) return@withContext result
    val year = state.year
    val tokens = com.example.cinehub.searchKey(state.query).split(' ')
    val matches = licensed.filter { title ->
        state.kind.includes(title) && title.matchesTokens(tokens) &&
            (year == null || title.year in year..(state.yearEnd ?: year))
    }
    if (matches.isEmpty()) result else result.copy(state = CatalogState.Results,
        titles = (matches + result.titles).distinctBy(Title::id))
}
