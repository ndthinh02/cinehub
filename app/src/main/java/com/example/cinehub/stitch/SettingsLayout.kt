package com.example.cinehub.stitch

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cinehub.R

internal val SettingsCardShape = RoundedCornerShape(18.dp)
internal val ProfileCardShape = RoundedCornerShape(24.dp)

internal object SettingsType {
    val display = CineType.display.copy(fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-1.6).sp)
    val page = CineType.display.copy(fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-.8).sp)
    val name = CineType.display.copy(letterSpacing = (-.9).sp)
    val card = CineType.title.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold,
        letterSpacing = (-.4).sp)
    val item = CineType.label.copy(letterSpacing = (-.2).sp)
    val description = CineType.body.copy(fontSize = 12.sp, lineHeight = 17.sp)
    val profileSecondary = description.copy(fontWeight = FontWeight.Medium)
    val number = display.copy(fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-1.3).sp, fontFeatureSettings = "tnum")
}

private val SettingsDarkCard = Color(0xFF121212)
private val SettingsDarkElevated = Color(0xFF1C1C1E)
private val SettingsDarkInteractive = Color(0xFF252527)
private val SettingsDarkDivider = Color(0xFF242426)
private val SettingsDarkInk = Color(0xFFF5F5F5)
private val SettingsDarkSecondary = Color(0xFFA1A1AA)

@Composable
internal fun SettingsPalette(content: @Composable () -> Unit) {
    val palette = LocalCinePalette.current
    val monochrome = palette.mode == ThemeMode.Dark || palette.mode == ThemeMode.Amoled
    val settings = if (monochrome) palette.copy(surfaces = palette.surfaces.copy(
        surface = SettingsDarkCard, elevated = SettingsDarkElevated, secondary = SettingsDarkInteractive,
        border = SettingsDarkDivider, primaryText = SettingsDarkInk, secondaryText = SettingsDarkSecondary,
    )) else palette
    androidx.compose.runtime.CompositionLocalProvider(LocalCinePalette provides settings, content = content)
}

private val LocalSettingsHeadingVisible = compositionLocalOf { true }

@Composable
internal fun SettingsScaffold(titleScope: AnimatedVisibilityScope? = null, content: @Composable () -> Unit) {
    val showHeading = titleScope == null || titleScope.transition.targetState == EnterExitState.Visible
    CompositionLocalProvider(LocalSettingsHeadingVisible provides showHeading) {
        SettingsPalette { CineScreenScaffold(Tab.Settings, content = content) }
    }
}

internal fun CinePalette.profileSecondaryText(): Color = if (light) surfaces.primaryText else surfaces.secondaryText

internal fun CinePalette.settingsSurface(): Color =
    if (light) surfaces.elevated else surfaces.surface

@Composable
internal fun SettingsSearchPage(
    list: LazyListState, query: String, update: (String) -> Unit, back: (() -> Unit)?,
    content: LazyListScope.(ListReveal) -> Unit,
) {
    val header = rememberSearchHeader()
    val focus = LocalFocusManager.current
    val reveal = rememberListReveal(list, revealOnScroll = false)
    val showHeading = LocalSettingsHeadingVisible.current
    ScrollTabToStart(Tab.Settings) { animated ->
        header.reset()
        if (animated) list.animateScrollToItem(0) else list.scrollToItem(0)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize().nestedScroll(header)) {
            CollapsingSearchTitle(header, "Cài đặt", SettingsType.display.withInterfaceFont(), "settings-display-title",
                showTitle = showHeading)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (back != null) IconAction(R.drawable.ic_back, "Quay lại", back)
                PinnedSearchBar(header, query, update, { focus.clearFocus() }, Modifier.weight(1f),
                    placeholder = "Tìm cài đặt", tag = "settings-pinned-search", reserveTrailing = false)
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("settings-list"), state = list,
                contentPadding = PaddingValues(start = CineSpace.margin, end = CineSpace.margin,
                    bottom = CineSpace.large + LocalBottomChromeInset.current),
                verticalArrangement = Arrangement.spacedBy(CineSpace.small)) { content(reveal) }
        }
    }
}

@Composable
internal fun SettingsPage(
    title: String, state: LazyListState, tag: String, back: (() -> Unit)? = null,
    titleStyle: TextStyle = SettingsType.page,
    content: LazyListScope.(ListReveal) -> Unit,
) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val motion = LocalCineMotion.current
    val showHeading = LocalSettingsHeadingVisible.current
    val reveal = rememberListReveal(state, revealOnScroll = false)
    val distance = with(LocalDensity.current) { CineHeaderHeight.toPx() }
    val progress = rememberScrollHeaderProgress(state) { distance }
    val solidTitle by remember(progress, motion) {
        derivedStateOf { if (motion.enabled) progress.value >= .6f else progress.value == 1f }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = 720.dp).fillMaxSize().testTag(tag), state = state,
            contentPadding = PaddingValues(start = CineSpace.margin, end = CineSpace.margin, top = CineHeaderHeight,
                bottom = CineSpace.large + LocalBottomChromeInset.current),
                verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            item("settings-page-title") {
                Heading(title, titleStyle, Modifier.padding(bottom = CineSpace.small)
                    .then(if (showHeading) Modifier else Modifier.graphicsLayer { alpha = 0f }
                        .semantics { hideFromAccessibility() }))
            }
            content(reveal)
        }
        Row(
            Modifier.widthIn(max = 720.dp).fillMaxWidth().heightIn(min = CineHeaderHeight)
                .headerSurface({ progress.value }, colors.border) { amount ->
                    colors.background.copy(alpha = scrollPhase(amount, 0f, .22f) * .97f)
                }
                .padding(horizontal = if (back == null) CineSpace.margin else CineSpace.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (back != null) {
                IconAction(R.drawable.ic_back, "Quay lại", back)
            } else {
                Icon(R.drawable.ic_logo, palette.accent, Modifier.size(CineHubIcons.Small))
                Spacer(Modifier.width(CineSpace.gutter))
            }
            Text(title, SettingsType.card, lines = 1, modifier = Modifier
                .then(if (solidTitle && showHeading) Modifier else Modifier.semantics { hideFromAccessibility() })
                .graphicsLayer {
                    val fraction = if (motion.enabled) scrollPhase(progress.value, .2f, .9f) else if (solidTitle) 1f else 0f
                    alpha = if (showHeading) fraction else 0f
                    if (motion.enabled) translationY = 6.dp.toPx() * (1f - fraction)
                })
        }
    }
}

@Composable
internal fun SettingsLink(
    @DrawableRes icon: Int, title: String, detail: String? = null, onClick: () -> Unit,
) {
    val palette = LocalCinePalette.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val fill = motionColor(if (pressed) palette.surfaces.elevated else palette.settingsSurface(), "Nền mục cài đặt")
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)
        .pressMotion(pressed, minimum = .97f).background(fill, SettingsCardShape)
        .action(SettingsCardShape, interactionSource = source, onClick = onClick).padding(horizontal = CineSpace.margin, vertical = CineSpace.small),
        horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).background(palette.surfaces.elevated, CineSpace.pill), contentAlignment = Alignment.Center) {
            CineHubIcons.Glyph(icon, palette.surfaces.primaryText, size = CineHubIcons.Small)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, SettingsType.item)
            if (detail != null) Text(detail, SettingsType.description, palette.surfaces.secondaryText)
        }
        CineHubIcons.Glyph(R.drawable.ic_arrow, palette.mutedText, size = CineHubIcons.ExtraSmall)
    }
}

@Composable
internal fun SettingsPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val fill = LocalCinePalette.current.settingsSurface()
    Column(modifier.fillMaxWidth().clip(SettingsCardShape).background(fill), content = content)
}

@Composable
internal fun SettingsBentoPair(left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 280.dp && fontScale <= 1.4f) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                left(Modifier.weight(1f).fillMaxHeight())
                right(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                left(Modifier.fillMaxWidth())
                right(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
internal fun SettingsBentoTile(
    @DrawableRes icon: Int, title: String, detail: String, modifier: Modifier = Modifier, prominent: Boolean = false,
    action: (() -> Unit)? = null, extra: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val surface = palette.settingsSurface()
    val fill = if (prominent) lerp(surface, palette.accentFill, .1f) else surface
    val actionModifier = if (action == null) Modifier.semantics(mergeDescendants = true) {}
        else Modifier.pressMotion(pressed).action(SettingsCardShape, interactionSource = interactions, onClick = action)
    Column(modifier.fillMaxWidth().then(actionModifier).clip(SettingsCardShape).background(fill).padding(CineSpace.margin),
        verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).background(lerp(colors.elevated, palette.accentFill, .12f), CineSpace.tab),
                contentAlignment = Alignment.Center) {
                CineHubIcons.Glyph(icon, palette.accent, size = CineHubIcons.Small)
            }
            if (action != null) {
                Spacer(Modifier.weight(1f))
                CineHubIcons.Glyph(R.drawable.ic_arrow, palette.mutedText, size = CineHubIcons.ExtraSmall)
            }
        }
        Text(title, if (prominent) CineType.section else CineType.label)
        Text(detail, CineType.labelSmall, palette.mutedText)
        extra?.invoke(this)
    }
}
