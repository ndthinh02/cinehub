package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import com.example.cinehub.R
import kotlin.math.roundToInt

internal val SearchPill = RoundedCornerShape(16.dp)

@Composable
internal fun SearchTheme(content: @Composable () -> Unit) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val scheme = if (palette.light) lightColorScheme() else darkColorScheme()
    MaterialTheme(
        colorScheme = scheme.copy(primary = palette.accent, onPrimary = palette.onAccent,
            background = colors.background, onBackground = colors.primaryText,
            surface = colors.surface, onSurface = colors.primaryText, onSurfaceVariant = colors.secondaryText),
        typography = Typography(headlineLarge = CineType.display.withInterfaceFont()
            .copy(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Bold), titleLarge = CineType.section.withInterfaceFont()),
        content = content,
    )
}

@Stable
internal class SearchHeaderState(initial: Float = 0f) : NestedScrollConnection {
    var fraction by mutableFloatStateOf(initial)
        private set
    var travelPx = 1f

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val previous = fraction
        fraction = (previous - available.y / travelPx).coerceIn(0f, 1f)
        return Offset(0f, (previous - fraction) * travelPx)
    }

    fun reset() { fraction = 0f }

    companion object {
        val Saver = Saver<SearchHeaderState, Float>({ it.fraction }, { SearchHeaderState(it) })
    }
}

@Composable
internal fun rememberSearchHeader(): SearchHeaderState =
    rememberSaveable(saver = SearchHeaderState.Saver) { SearchHeaderState() }

@Composable
internal fun SearchFrame(state: SearchHeaderState, profileName: String, openProfile: () -> Unit,
                         content: @Composable BoxScope.() -> Unit) {
    val colors = LocalCinePalette.current.surfaces
    val palette = LocalCinePalette.current
    val profileLabel = localizedUi("Hồ sơ")
    val titleStyle = MaterialTheme.typography.headlineLarge
    val titleHeight = searchTitleHeight(titleStyle)
    Box(Modifier.fillMaxSize().background(colors.background).nestedScroll(state)) {
        Column(Modifier.fillMaxSize()) {
            CollapsingSearchTitle(state, "Tìm kiếm", titleStyle, "search-display-title", endInset = CineSpace.touch)
            Box(Modifier.weight(1f).fillMaxWidth(), content = content)
        }
        Box(Modifier.align(Alignment.TopEnd).padding(end = CineSpace.margin)
            .graphicsLayer {
                val top = (titleHeight.toPx() - CineSpace.touch.toPx()) / 2f
                translationY = top * (1f - state.fraction)
            }.size(CineSpace.touch).testTag("search-profile")
            .semantics { contentDescription = profileLabel }
            .action(CineSpace.pill, onClick = openProfile), contentAlignment = Alignment.Center) {
            val photo = LocalAppearance.current.localAvatarUri
            if (photo != null) ProfileAvatar(profileName, photo, size = 36.dp)
            else Box(Modifier.size(36.dp).background(colors.elevated, CineSpace.pill), contentAlignment = Alignment.Center) {
                val initial = profileName.trim().firstOrNull()?.uppercase()
                if (initial != null) Text(initial, CineType.label, palette.accent)
                else Icon(R.drawable.ic_logo, palette.accent, Modifier.size(CineHubIcons.Small))
            }
        }
    }
}

@Composable
private fun searchTitleHeight(style: TextStyle) =
    with(LocalDensity.current) { style.lineHeight.toDp() } + CineSpace.large

@Composable
internal fun CollapsingSearchTitle(
    state: SearchHeaderState, title: String, style: TextStyle, tag: String, endInset: Dp = 0.dp, showTitle: Boolean = true,
) {
    val motion = LocalCineMotion.current
    val titleHeight = searchTitleHeight(style)
    val collapseTravel = if (motion.enabled) titleHeight + CineSpace.large else titleHeight
    state.travelPx = with(LocalDensity.current) { collapseTravel.toPx() }.coerceAtLeast(1f)
    val collapsed by remember(state) { derivedStateOf { state.fraction >= 1f } }
    Box(Modifier.fillMaxWidth().testTag(tag).clipToBounds()
        .layout { measurable, constraints ->
            val heading = measurable.measure(constraints)
            val height = (heading.height * (1f - state.fraction)).roundToInt()
            layout(heading.width, height) { heading.placeRelative(0, height - heading.height) }
        }.height(titleHeight).padding(horizontal = CineSpace.margin), contentAlignment = Alignment.CenterStart) {
        MaterialText(localizedUi(title), Modifier.padding(end = endInset).graphicsLayer {
            alpha = if (!showTitle) 0f else if (motion.enabled) 1f - scrollPhase(state.fraction, 0f, .45f) else 1f
        }.semantics { if (collapsed || !showTitle) hideFromAccessibility() else heading() },
            style = style, color = LocalCinePalette.current.surfaces.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun PinnedSearchBar(state: SearchHeaderState, query: String, update: (String) -> Unit, submit: () -> Unit,
                             modifier: Modifier = Modifier, placeholder: String = "Tìm phim, phim bộ, diễn viên…",
                             tag: String = "search-pinned-bar", reserveTrailing: Boolean = true) {
    val color = LocalCinePalette.current.surfaces.background
    val motion = LocalCineMotion.current
    Box(modifier.fillMaxWidth().testTag(tag)) {
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(color, color.copy(alpha = .89f)))))
        SearchField(query, update, submit, Modifier.fillMaxWidth().padding(horizontal = CineSpace.margin)
            .then(if (reserveTrailing) Modifier.layout { measurable, constraints ->
                val reserve = (CineSpace.touch.toPx() * scrollPhase(state.fraction, 0f, .45f)).roundToInt()
                val field = measurable.measure(constraints.offset(horizontal = -reserve))
                layout(field.width + reserve, field.height) { field.placeRelative(0, 0) }
            } else Modifier).padding(top = CineSpace.xs, bottom = CineSpace.small)
            .graphicsLayer {
                if (motion.enabled) alpha = 1f - .12f * scrollPhase(state.fraction, .52f, 1f)
            }, placeholder = placeholder,
            inset = false, searchChrome = true)
    }
}
