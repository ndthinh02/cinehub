package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.cinehub.R
import com.example.cinehub.searchKey

private val numberedEpisode = Regex("^(?:(?:tap|episode|ep)[- ]*)?(\\d+)$", RegexOption.IGNORE_CASE)
private val releaseRatio = Regex("""(\d+)\s*/\s*(\d+)""")
private val releaseCount = Regex("""^(?:tập\s+)?(\d+)(?:\s+tập)?(?:\s*\([^)]*\))?$""", RegexOption.IGNORE_CASE)

internal enum class EpisodeLayout(val label: String) { Grid("Lưới"), List("Danh sách") }

internal val Title.detailTitle: String get() = name.ifBlank { original }

internal fun Title.releaseProgress(): String? {
    if (!series) return null
    val current = episodeCurrent.orEmpty().trim()
    val total = releaseCount.matchEntire(episodeTotal.orEmpty().trim())?.groupValues?.get(1)?.toIntOrNull()
    val ratio = releaseRatio.find(current)
    val released = (ratio?.groupValues?.get(1) ?: releaseCount.matchEntire(current)?.groupValues?.get(1))?.toIntOrNull()
    val maximum = ratio?.groupValues?.get(2)?.toIntOrNull() ?: total
    return when {
        released != null && maximum != null && maximum >= released && maximum > 0 -> "$released/$maximum tập"
        released != null -> "$released tập"
        total != null -> "$total tập"
        else -> episodes.count { it.displayNumber != null }.takeIf { it > 0 }?.let { "$it tập" }
    }
}

internal val Episode.displayNumber: Int?
    get() = numberedEpisode.matchEntire(searchKey(id).replace(' ', '-'))?.groupValues?.get(1)?.toIntOrNull()
        ?: numberedEpisode.matchEntire(searchKey(title).replace(' ', '-'))?.groupValues?.get(1)?.toIntOrNull()

internal val Episode.listTitle: String
    get() {
        val name = title.trim()
        val normalized = searchKey(name)
        val displayed = displayNumber
        if (name.isEmpty()) return displayed?.let { "Tập $it" } ?: "Tập $number"
        val titleNumber = numberedEpisode.matchEntire(normalized.replace(' ', '-'))?.groupValues?.get(1)
        if (titleNumber != null) return "Tập $titleNumber"
        val label = displayed?.let { "Tập $it" } ?: return name
        val prefix = searchKey(label)
        if (normalized.startsWith(prefix) && normalized.getOrNull(prefix.length)?.isLetterOrDigit() == false) return name
        return "$label: $name"
    }

internal data class EpisodeGroup(val episodes: List<Episode>) {
    fun label(index: Int): String {
        val numbers = episodes.mapNotNull(Episode::displayNumber)
        val first = numbers.firstOrNull() ?: return "Nhóm ${index + 1}"
        val last = numbers.last()
        return if (first == last) "Tập $first" else "Tập $first–$last"
    }
}

internal fun groupEpisodes(episodes: List<Episode>): List<EpisodeGroup> {
    val size = when (episodes.size) {
        in 0..50 -> 10
        in 51..100 -> 25
        else -> 50
    }
    val sorted = episodes.sortedWith(compareBy<Episode> { it.displayNumber ?: Int.MAX_VALUE }.thenBy(Episode::number))
    return sorted.chunked(size).map(::EpisodeGroup)
}

internal fun episodeGroupIndex(groups: List<EpisodeGroup>, preferredEpisode: Int?): Int {
    val preferred = groups.indexOfFirst { group -> group.episodes.any { it.number == preferredEpisode } }
    if (preferred >= 0) return preferred
    return groups.indexOfLast { group -> group.episodes.any { it.displayNumber != null } }
        .takeIf { it >= 0 } ?: groups.lastIndex.coerceAtLeast(0)
}

internal class EpisodeBrowser(
    val groups: List<EpisodeGroup>, val active: Int?, val completed: Set<String>, val latest: String?,
    val selected: MutableIntState, val query: MutableState<String>,
) {
    fun visible(): List<Episode> {
        if (query.value.isBlank()) return groups.getOrNull(selected.intValue)?.episodes.orEmpty()
        val term = searchKey(query.value)
        val number = term.removePrefix("tap ").toIntOrNull()
        return groups.flatMap(EpisodeGroup::episodes).filter {
            if (number != null) it.displayNumber == number else searchKey(it.title).contains(term)
        }
    }
}

@Composable
internal fun rememberEpisodeBrowser(title: Title, catalog: Catalog, initialGroup: Int? = null): EpisodeBrowser {
    val groups = remember(title.episodes) { groupEpisodes(title.episodes) }
    val active = catalog.resume.firstOrNull { it.title.id == title.id && !it.nextEpisode }?.episode
    val latest = remember(title.episodes) {
        title.episodes.filter { it.displayNumber != null }.maxByOrNull { it.displayNumber ?: 0 }?.id
    }
    val currentGroup = remember(groups, active) { episodeGroupIndex(groups, active) }
    val selected = rememberSaveable(title.id) { mutableIntStateOf(initialGroup?.takeIf { it in groups.indices } ?: currentGroup) }
    var previousEpisode by rememberSaveable(title.id) { mutableStateOf(active) }
    var hadGroups by rememberSaveable(title.id) { mutableStateOf(groups.isNotEmpty()) }
    LaunchedEffect(active, groups.size) {
        if (!hadGroups || active != previousEpisode || selected.intValue !in groups.indices) {
            selected.intValue = if (hadGroups) currentGroup else initialGroup?.takeIf { it in groups.indices } ?: currentGroup
        }
        hadGroups = groups.isNotEmpty()
        previousEpisode = active
    }
    return EpisodeBrowser(groups, active, catalog.completedEpisodes[title.id].orEmpty(), latest,
        selected, rememberSaveable(title.id) { mutableStateOf("") })
}

@Composable
internal fun rememberEpisodeReveal(list: LazyListState, title: Title, browser: EpisodeBrowser, layout: EpisodeLayout): ListReveal =
    rememberListReveal(list, listOf(title.id, browser.selected.intValue, searchKey(browser.query.value), layout),
        acceptKey = { it.startsWith("episode-row/") }, staggerEntrance = true)

internal fun LazyListScope.episodeItems(
    browser: EpisodeBrowser, list: LazyListState, layout: EpisodeLayout, changeLayout: (EpisodeLayout) -> Unit,
    reveal: ListReveal, sectionEnd: Boolean = false,
    play: (Int) -> Unit, episodeRow: @Composable (Episode, Modifier, Boolean, Boolean, () -> Unit) -> Unit,
) {
    stickyHeader("episode-controls", contentType = "episode-controls") {
        val restartIfPinned = {
            val header = list.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "episode-controls" }
            if (header != null && header.offset <= list.layoutInfo.viewportStartOffset) list.requestScrollToItem(header.index)
        }
        EpisodeControls(browser, layout, changeLayout, restartIfPinned)
    }
    val episodes = browser.visible()
    if (episodes.isEmpty()) item("episode-empty") {
        Text("Không tìm thấy tập.", modifier = Modifier.padding(CineSpace.margin))
    }
    val columns = if (layout == EpisodeLayout.Grid) 5 else 1
    items(episodes.chunked(columns), key = { "episode-row/${it.first().id}" }, contentType = { layout }) { row ->
        val rowKey = "episode-row/${row.first().id}"
        Row(Modifier.fillMaxWidth().padding(horizontal = CineSpace.margin, vertical = CineSpace.xs),
            horizontalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
            row.forEachIndexed { column, episode ->
                key(episode.id) {
                    val modifier = Modifier.weight(1f).then(reveal.modifier(rowKey, itemDelay = column * MotionTime.Stagger))
                    val playing = episode.number == browser.active
                    val watched = episode.id in browser.completed
                    val open = { play(episode.number) }
                    if (layout == EpisodeLayout.Grid) EpisodeTile(episode, modifier, playing, watched,
                        latest = episode.id == browser.latest && !playing && !watched, play = open)
                    else episodeRow(episode, modifier, playing, watched, open)
                }
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (sectionEnd) stickyHeader("episode-controls-end") { Spacer(Modifier.height(0.dp)) }
}

@Composable
private fun EpisodeControls(browser: EpisodeBrowser, layout: EpisodeLayout, changeLayout: (EpisodeLayout) -> Unit,
                            restartIfPinned: () -> Unit) {
    val background = LocalCinePalette.current.surfaces.background
    Column(Modifier.fillMaxWidth().drawWithCache {
        val fadeHeight = CineSpace.small.toPx()
        val fade = Brush.verticalGradient(
            listOf(background, background.copy(alpha = 0f)), startY = size.height, endY = size.height + fadeHeight,
        )
        onDrawWithContent {
            drawRect(background)
            drawContent()
            drawRect(fade, topLeft = Offset(0f, size.height), size = Size(size.width, fadeHeight))
        }
    }.padding(top = CineSpace.small, bottom = CineSpace.gutter),
        verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = CineSpace.margin).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            EpisodeLayout.entries.forEach { option ->
                val icon = if (option == EpisodeLayout.Grid) R.drawable.ic_grid else R.drawable.ic_list
                Chip(option.label, option == layout, icon) {
                    if (option != layout) {
                        restartIfPinned()
                        changeLayout(option)
                    }
                }
            }
        }
        if (browser.groups.size > 1) {
            val state = rememberLazyListState(browser.selected.intValue.coerceIn(browser.groups.indices))
            val motion = LocalCineMotion.current
            LaunchedEffect(browser.selected.intValue, browser.groups.size) {
                val index = browser.selected.intValue
                val info = state.layoutInfo
                val fullyVisible = info.visibleItemsInfo.any { it.index == index &&
                    it.offset >= info.viewportStartOffset && it.offset + it.size <= info.viewportEndOffset }
                if (index in browser.groups.indices && !fullyVisible) {
                    if (motion.enabled) state.animateScrollToItem(index) else state.scrollToItem(index)
                }
            }
            LazyRow(Modifier.fillMaxWidth().selectableGroup().drawWithCache {
                val width = CineSpace.margin.toPx()
                val rtl = layoutDirection == LayoutDirection.Rtl
                val edge = if (rtl) 0f else size.width - width
                val colors = if (rtl) listOf(background, Color.Transparent) else listOf(Color.Transparent, background)
                val fade = Brush.horizontalGradient(colors, startX = edge, endX = edge + width)
                onDrawWithContent {
                    drawContent()
                    if (state.canScrollForward) drawRect(fade, topLeft = Offset(edge, 0f), size = Size(width, size.height))
                }
            }, state = state, contentPadding = PaddingValues(horizontal = CineSpace.margin),
                horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                itemsIndexed(browser.groups, key = { _, group -> group.episodes.first().id }) { index, group ->
                    Chip(group.label(index), browser.selected.intValue == index && browser.query.value.isBlank(), lines = 1) {
                        if (browser.selected.intValue != index || browser.query.value.isNotBlank()) {
                            browser.query.value = ""
                            browser.selected.intValue = index
                            restartIfPinned()
                        }
                    }
                }
            }
        }
        LocalField(browser.query.value, { term ->
            if (searchKey(browser.query.value) != searchKey(term)) restartIfPinned()
            browser.query.value = term
        }, "Tìm tập", Modifier.fillMaxWidth().padding(horizontal = CineSpace.margin), inSharedContainer = true)
    }
}

@Composable
private fun EpisodeTile(episode: Episode, modifier: Modifier, playing: Boolean, watched: Boolean, latest: Boolean,
                        play: () -> Unit) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val number = episode.displayNumber
    val label = number?.let { "Tập $it" } ?: episode.title.ifBlank { "Tập đặc biệt" }
    val status = when {
        playing -> "Đang xem"
        watched -> "Đã xem"
        latest -> "Tập mới nhất"
        else -> null
    }
    Box(modifier.heightIn(min = CineSpace.touch).clip(CineSpace.tab)
        .background(if (playing) palette.accent.copy(alpha = .13f) else colors.surface)
        .then(if (playing) Modifier.border(CineSpace.line, palette.accent, CineSpace.tab) else Modifier)
        .action(CineSpace.tab, label = "Mở $label", onClick = play).semantics {
            if (status != null) stateDescription = status
        }.padding(vertical = CineSpace.xs),
        contentAlignment = Alignment.Center) {
        Text(number?.toString() ?: episode.title.ifBlank { "Đặc biệt" }, CineType.labelSmall,
            if (playing) palette.accent else if (watched) palette.mutedText else colors.primaryText,
            modifier = Modifier.padding(horizontal = CineSpace.xs), lines = 2,
            align = androidx.compose.ui.text.style.TextAlign.Center)
        val corner = Modifier.align(Alignment.TopEnd).padding(end = CineSpace.xs)
        if (watched && !playing) {
            Icon(R.drawable.ic_check, palette.mutedText, corner.size(CineSpace.gutter))
        } else if (latest) {
            Box(corner.size(6.dp).background(palette.accent, CineSpace.pill))
        }
    }
}
