package com.example.cinehub.stitch

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.cinehub.R
import com.example.cinehub.BuildConfig
import coil3.compose.AsyncImage
import coil3.compose.rememberConstraintsSizeResolver
import coil3.BitmapImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
internal fun Text(
    value: String,
    style: TextStyle = CineType.body,
    color: Color = LocalCinePalette.current.surfaces.primaryText,
    modifier: Modifier = Modifier,
    lines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
    localize: Boolean = true,
    softWrap: Boolean = true,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(
        if (localize) localizedUi(value) else value, modifier,
        style.withInterfaceFont().copy(color = color, textAlign = align ?: TextAlign.Start),
        softWrap = softWrap, overflow = overflow, maxLines = lines,
    )
}

@Composable
internal fun Heading(value: String, style: TextStyle = CineType.section, modifier: Modifier = Modifier) {
    Text(value, style, modifier = modifier.semantics { heading() })
}

@Composable
internal fun MovieTitleText(
    title: Title,
    style: TextStyle = CineType.title,
    color: Color = LocalCinePalette.current.surfaces.primaryText,
    modifier: Modifier = Modifier,
    lines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
) {
    BasicText(
        title.name.ifBlank { title.original }, modifier,
        style.withInterfaceFont().copy(color = color, lineBreak = LineBreak.Heading,
            platformStyle = PlatformTextStyle(includeFontPadding = true)),
        maxLines = lines, minLines = minLines, overflow = if (lines < Int.MAX_VALUE) TextOverflow.Ellipsis else TextOverflow.Clip,
    )
}

@Composable
internal fun MovieCardMetadata(title: Title, alignRows: Boolean = false) {
    val palette = LocalCinePalette.current
    val fontPadding = PlatformTextStyle(includeFontPadding = true)
    val lines = if (alignRows) 1 else Int.MAX_VALUE
    val overflow = if (alignRows) TextOverflow.Ellipsis else TextOverflow.Clip
    Column(Modifier.fillMaxWidth()) {
        if (title.year > 0 || alignRows) {
            BasicText(title.year.takeIf { it > 0 }?.toString().orEmpty(), Modifier.fillMaxWidth(),
                CineType.label.withInterfaceFont().copy(color = palette.surfaces.secondaryText, platformStyle = fontPadding),
                maxLines = lines, overflow = overflow)
        }
        val genres = if (alignRows) libraryGenres(title.genre) else title.genre
        if (genres.isNotBlank() || alignRows) {
            BasicText(genres, Modifier.fillMaxWidth(),
                CineType.labelSmall.withInterfaceFont().copy(color = palette.mutedText, platformStyle = fontPadding),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun Icon(
    @DrawableRes resource: Int,
    color: Color = LocalCinePalette.current.surfaces.primaryText,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    CineHubIcons.Glyph(resource, color, modifier, description)
}

@Composable
internal fun Modifier.action(
    shape: Shape = CineSpace.card,
    enabled: Boolean = true,
    role: Role? = Role.Button,
    label: String? = null,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit,
): Modifier {
    val interactions = interactionSource ?: remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val border = if (focused) Modifier.border(2.dp, LocalCinePalette.current.accent, shape) else Modifier
    val accessibilityLabel = label?.let { localizedUi(it) }
    return this.then(border).clip(shape).clickable(
        interactionSource = interactions, indication = androidx.compose.foundation.LocalIndication.current,
        enabled = enabled, role = role, onClickLabel = accessibilityLabel, onClick = onClick,
    )
}

@Composable
internal fun IconAction(
    @DrawableRes resource: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalCinePalette.current.surfaces.primaryText,
    fill: Color = Color.Transparent,
    enabled: Boolean = true,
    animateIcon: Boolean = false,
    iconSize: Dp = CineHubIcons.Default,
) {
    val interactions = remember { MutableInteractionSource() }
    val description = localizedUi(label)
    val iconModifier = if (LocalCineMotion.current.enabled && enabled) {
        val pressed by interactions.collectIsPressedAsState()
        Modifier.pressMotion(pressed, minimum = .94f)
    } else Modifier
    Box(
        modifier.size(CineHubIcons.Touch).background(fill, CineSpace.pill)
            .semantics { contentDescription = description }
            .action(CineSpace.pill, enabled = enabled, interactionSource = interactions, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (animateIcon) CineHubIcons.AnimatedGlyph(resource, tint, iconModifier, size = iconSize)
        else CineHubIcons.Glyph(resource, tint, iconModifier, size = iconSize)
    }
}

@Composable
internal fun Button(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    filled: Boolean = true,
    enabled: Boolean = true,
    onImage: Boolean = false,
    animateIcon: Boolean = false,
) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val foreground = when {
        !enabled -> palette.mutedText
        filled -> palette.onAccent
        onImage -> Color.White
        else -> colors.primaryText
    }
    val background = when {
        !enabled -> colors.secondary
        filled -> palette.accentFill
        onImage -> Color.Black.copy(alpha = .64f)
        else -> colors.elevated
    }
    val outline = if (onImage && !filled) {
        Modifier.border(CineSpace.line, Color.White.copy(alpha = .28f), CineSpace.card)
    } else Modifier
    Row(
        modifier.defaultMinSize(minWidth = CineSpace.touch, minHeight = CineSpace.touch)
            .background(background, CineSpace.card)
            .then(outline)
            .action(enabled = enabled, onClick = onClick)
            .padding(horizontal = CineSpace.gutter, vertical = CineSpace.small),
        horizontalArrangement = Arrangement.spacedBy(CineSpace.small, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            val motion = LocalCineMotion.current
            if (animateIcon && motion.enabled) {
                AnimatedContent(icon, Modifier.size(CineHubIcons.Small), label = "Biểu tượng danh sách",
                    transitionSpec = {
                        (fadeIn(motion.tweenSpec()) + scaleIn(motion.settle(), initialScale = .8f))
                            .togetherWith(fadeOut(motion.tweenSpec(MotionTime.Instant)))
                    }) { resource -> CineHubIcons.Glyph(resource, foreground, size = CineHubIcons.Small) }
            } else CineHubIcons.Glyph(icon, foreground, size = CineHubIcons.Small)
        }
        Text(label, CineType.labelSmall, foreground, align = TextAlign.Center)
    }
}

@Composable
internal fun TopBar(title: String, back: (() -> Unit)? = null, wordmark: Boolean = false,
                    action: @Composable RowScope.() -> Unit = {}) {
    val palette = LocalCinePalette.current
    val scroll = LocalCineScroll.current
    val motion = LocalCineMotion.current
    val direction = LocalLayoutDirection.current
    val titleMotion = if (!motion.enabled || scroll == null) Modifier else Modifier.graphicsLayer {
        val progress = scroll.fraction
        val scale = 1f - progress * .09f
        transformOrigin = TransformOrigin(if (direction == LayoutDirection.Ltr) 0f else 1f, .5f)
        scaleX = scale
        scaleY = scale
        translationY = -2.dp.toPx() * progress
    }
    Row(
        Modifier.fillMaxWidth().headerSurface({ scroll?.fraction ?: 0f }, palette.surfaces.border) {
            androidx.compose.ui.graphics.lerp(palette.surfaces.background, palette.surfaces.secondary, it)
        }.heightIn(min = CineHeaderHeight).padding(horizontal = if (back == null) CineSpace.margin else CineSpace.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (back != null) IconAction(R.drawable.ic_back, "Quay lại", back)
        if (wordmark || back == null) {
            Icon(R.drawable.ic_logo, palette.accent, Modifier.size(22.dp).then(titleMotion))
            Spacer(Modifier.width(CineSpace.small))
        }
        Heading(title, if (wordmark) CineType.wordmark else CineType.section, Modifier.weight(1f).then(titleMotion))
        action()
    }
}

internal enum class Tab(val path: String, val title: String, @param:DrawableRes val icon: Int) {
    Home("home", "Trang chủ", R.drawable.ic_home),
    Search("search", "Tìm kiếm", R.drawable.ic_search),
    Library("library", "Thư viện", R.drawable.ic_library),
    Settings("settings", "Cài đặt", R.drawable.ic_settings),
}

@Composable
internal fun BottomNav(selected: Tab, onTab: (Tab) -> Unit, floating: Boolean = false,
                       modifier: Modifier = Modifier, backdrop: FrostedBackdrop? = null, searchStyle: Boolean = false,
                       settingsStyle: Boolean = false) {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val denseTint = LocalAppearance.current.denseNavigationTint
    val barShape = when {
        settingsStyle -> RoundedCornerShape(32.dp)
        searchStyle -> RoundedCornerShape(28.dp)
        else -> CineSpace.hero
    }
    val selection = if (settingsStyle) palette.surfaces.border else palette.navSelectionFill
    val floatingInset = if (settingsStyle) CineSpace.margin else CineSpace.gutter
    val target = selected.ordinal.toFloat()
    val leading = remember { Animatable(target) }
    val trailing = remember { Animatable(target) }
    var displayedTab by remember { mutableStateOf(selected) }
    var reselections by remember { mutableIntStateOf(0) }
    val inactiveInk = motionColor(palette.mutedText, "Nhãn tab chưa chọn", MotionTime.Normal)
    LaunchedEffect(selected, motion) {
        if (motion.enabled) {
            coroutineScope {
                launch { leading.animateTo(target, motion.indicatorSpring(leadingEdge = true)) }
                launch { trailing.animateTo(target, motion.indicatorSpring()) }
                snapshotFlow { abs(trailing.value - target) < .15f }.first { it }
                displayedTab = selected
            }
        } else {
            leading.snapTo(target)
            trailing.snapTo(target)
            displayedTab = selected
        }
    }
    Column(modifier.fillMaxWidth().then(if (backdrop == null && !settingsStyle)
        Modifier.background(palette.surfaces.secondary) else Modifier)
        .testTag("cine-bottom-navigation")) {
        if (!floating) Divider()
        val surface = if (floating) Modifier.padding(horizontal = floatingInset, vertical = CineSpace.xs)
            .clip(barShape)
            .then(if (backdrop != null) Modifier.frostedSurface(backdrop, palette.surfaces.elevated,
                blurRadius = 18.dp, tintOpacity = if (denseTint) .96f else .88f,
                downsample = if (settingsStyle) 1f / 3f else .5f)
            else Modifier.background(Brush.verticalGradient(listOf(
                palette.surfaces.elevated.copy(alpha = .91f), palette.surfaces.surface.copy(alpha = .95f),
            ))))
        else Modifier
        Row(
            Modifier.fillMaxWidth().then(surface).selectableGroup().padding(CineSpace.xs).drawBehind {
                if (searchStyle) return@drawBehind
                val gap = CineSpace.xs.toPx()
                val cell = ((size.width - gap * (Tab.entries.size - 1)) / Tab.entries.size).coerceAtLeast(0f)
                val stride = cell + gap
                val front = if (motion.enabled) leading.value else target
                val tail = if (motion.enabled) trailing.value else target
                val width = (cell * .9f + (abs(front - tail) * stride).coerceAtMost(cell * .3f))
                    .coerceAtMost(size.width)
                val height = size.height * .85f
                val center = cell / 2f + (front + tail) * .5f * stride
                val left = (center - width / 2f).coerceIn(0f, size.width - width)
                val offset = if (layoutDirection == LayoutDirection.Ltr) left else size.width - width - left
                val top = (size.height - height) / 2f
                val radius = height / 2f
                drawRoundRect(selection, topLeft = Offset(offset, top),
                    size = Size(width, height), cornerRadius = CornerRadius(radius))
                val line = CineSpace.line.toPx()
                if (!settingsStyle && width > line && height > line) {
                    val inset = line / 2f
                    drawRoundRect(palette.navSelectionBorder, topLeft = Offset(offset + inset, top + inset),
                        size = Size(width - line, height - line), cornerRadius = CornerRadius(radius - inset),
                        style = Stroke(line))
                }
            },
            horizontalArrangement = Arrangement.spacedBy(CineSpace.xs),
        ) {
            Tab.entries.forEach { tab ->
                val active = tab == selected
                val highlighted = tab == if (motion.enabled) displayedTab else selected
                val color = if (active && settingsStyle) palette.surfaces.primaryText
                    else if (active) palette.navSelectionInk else inactiveInk
                val scale = remember { Animatable(1f) }
                LaunchedEffect(highlighted, reselections, motion) {
                    if (highlighted && motion.enabled) {
                        scale.snapTo(.89f)
                        scale.animateTo(1f, motion.settle())
                    } else scale.snapTo(1f)
                }
                Column(
                    Modifier.weight(1f).heightIn(min = 52.dp).clip(CineSpace.tab)
                        .selectable(active, role = Role.Tab) {
                            if (active) reselections++
                            onTab(tab)
                        }
                        .padding(horizontal = 2.dp, vertical = CineSpace.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    Box(if (searchStyle) Modifier.size(32.dp).background(
                        if (active) palette.navSelectionFill else Color.Transparent, CineSpace.pill,
                    ) else Modifier, contentAlignment = Alignment.Center) {
                        CineHubIcons.AnimatedGlyph(
                            CineHubIcons.selected(tab.icon, highlighted), color,
                            Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
                            size = CineHubIcons.Small,
                        )
                    }
                    Text(tab.title, CineType.micro, color, lines = 2, align = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(palette.surfaces.secondary))
    }
}

@Composable
internal fun Divider(modifier: Modifier = Modifier) {
    val color = LocalCinePalette.current.surfaces.border.copy(alpha = .6f)
    Spacer(modifier.fillMaxWidth().height(CineSpace.line).background(color))
}

@Composable
internal fun Chip(label: String, selected: Boolean, @DrawableRes icon: Int? = null, lines: Int = Int.MAX_VALUE,
                  onClick: () -> Unit) {
    val palette = LocalCinePalette.current
    val ink = motionColor(if (selected) palette.accent else palette.surfaces.primaryText, "Nhãn bộ lọc")
    val outline = motionColor(if (selected) palette.accent else palette.accent.copy(alpha = 0f), "Viền bộ lọc")
    val fill = if (palette.light) palette.surfaces.elevated else palette.surfaces.surface
    Box(
        Modifier.defaultMinSize(CineSpace.touch, CineSpace.touch).clip(CineSpace.pill)
            .selectable(selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val surface = Modifier.background(fill, CineSpace.pill)
            .border(CineSpace.line, outline, CineSpace.pill)
            .padding(horizontal = CineSpace.gutter, vertical = CineSpace.small)
        if (icon == null) {
            Text(label, CineType.labelSmall, ink, surface, lines = lines)
        } else {
            Row(surface, verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
                CineHubIcons.Glyph(CineHubIcons.selected(icon, selected), ink, size = CineHubIcons.ExtraSmall)
                Text(label, CineType.labelSmall, ink, lines = lines)
            }
        }
    }
}

@Composable
internal fun Tag(label: String, modifier: Modifier = Modifier, onImage: Boolean = false, lines: Int = Int.MAX_VALUE) {
    val palette = LocalCinePalette.current
    Text(
        label, CineType.micro, if (onImage) Color.White else palette.accent,
        modifier.background(if (onImage) Color.Black.copy(alpha = .72f) else palette.surfaces.elevated, CineSpace.pill)
            .padding(horizontal = CineSpace.small, vertical = CineSpace.xs),
        lines = lines,
    )
}

@Composable
internal fun SampleLabel(modifier: Modifier = Modifier, onImage: Boolean = false) {
    Text(
        "Dữ liệu thử nghiệm", CineType.micro,
        if (onImage) Color.White else LocalCinePalette.current.mutedText, modifier,
    )
}

@Composable
internal fun Artwork(@DrawableRes resource: Int, modifier: Modifier = Modifier, remote: String? = null,
                     alignment: Alignment = Alignment.Center, fallbackRemote: String? = null,
                     contentScale: ContentScale = ContentScale.Crop, description: String? = null, crossfade: Boolean = false,
                     decodeSize: IntSize? = null,
                     onBitmap: ((android.graphics.Bitmap) -> Unit)? = null) {
    val licensed = LocalApprovedArtwork.current
    var failed by remember(remote, fallbackRemote) { mutableStateOf(false) }
    val source = if (failed) fallbackRemote else remote
    val approved = remember(source, licensed) {
        source?.toHttpUrlOrNull()?.takeIf { it.isHttps && it.username.isEmpty() && it.password.isEmpty() &&
            (it.toString() in licensed || (BuildConfig.KKPHIM_IMAGES_APPROVED && it.host in KkArtworkHosts)) }
    }
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    when {
        resource != 0 -> Image(painterResource(resource), description, modifier, alignment = alignment, contentScale = contentScale)
        approved != null -> {
            val context = LocalContext.current
            val resolver = rememberConstraintsSizeResolver()
            val fade = if (crossfade && motion.enabled) motion.scaledDuration(MotionTime.Fast) else 0
            val model = remember(approved, context, onBitmap != null, fade, decodeSize, resolver) {
                ImageRequest.Builder(context).data(approved.toString())
                    .allowHardware(onBitmap == null)
                    .crossfade(fade)
                    .apply { if (decodeSize != null) size(decodeSize.width, decodeSize.height) else size(resolver) }
                    .build()
            }
            val sized = if (decodeSize == null) modifier.then(resolver) else modifier
            AsyncImage(model, description, sized.background(palette.surfaces.secondary),
                error = painterResource(R.drawable.ic_film), alignment = alignment, contentScale = contentScale,
                onSuccess = { state -> (state.result.image as? BitmapImage)?.bitmap?.let { onBitmap?.invoke(it) } },
                onError = { if (fallbackRemote != null && fallbackRemote != remote) failed = true })
        }
        else -> Box(modifier.background(palette.surfaces.secondary), contentAlignment = Alignment.Center) {
            Icon(R.drawable.ic_film, palette.mutedText)
        }
    }
}

@Composable
internal fun Poster(title: Title, open: OpenTitle, modifier: Modifier = Modifier, section: String = "grid",
                    editorial: Boolean = false, alignLabels: Boolean = false, landscape: Boolean = false) {
    val origin = "${LocalPosterArea.current}/$section/${title.id}"
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val item = movieItemInteraction(MovieTarget(title, origin), interactions) { open(title, origin) }
    Column(
        modifier.then(item),
        verticalArrangement = Arrangement.spacedBy(CineSpace.xs),
    ) {
        val frame = Modifier.fillMaxWidth().aspectRatio(if (landscape) 16f / 9 else 2f / 3)
        Box(frame) {
            val asset = if (landscape && title.backdrop != 0) title.backdrop else title.poster
            val url = if (landscape) title.backdropUrl ?: title.posterUrl else title.posterUrl
            Artwork(asset, Modifier.matchParentSize().then(
                if (title.poster != 0 || title.posterUrl != null) Modifier.posterContinuity(origin).pressMotion(pressed) else Modifier
            ).clip(posterCorners()), url)
        }
        MovieTitleText(title, if (editorial) CineType.body else CineType.title,
            lines = if (alignLabels) 2 else Int.MAX_VALUE, minLines = if (alignLabels) 2 else 1)
        MovieCardMetadata(title, alignRows = alignLabels)
    }
}

@Composable
internal fun SectionHeader(title: String, more: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = if (more == null) 32.dp else 48.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Heading(title, CineType.title, Modifier.weight(1f))
        if (more != null) {
            Box(Modifier.defaultMinSize(48.dp, 48.dp).action(onClick = more).padding(horizontal = CineSpace.xs),
                contentAlignment = Alignment.Center) {
                Text("Xem tất cả", CineType.labelSmall, LocalCinePalette.current.mutedText)
            }
        }
    }
}

@Composable
internal fun PosterRail(label: String, titles: List<Title>, open: OpenTitle, more: (() -> Unit)? = null) {
    if (titles.isEmpty()) return
    val width = LocalAppearance.current.density.railWidth.dp
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    val reveal = rememberListReveal(list, label, horizontal = true)
    Column(Modifier.fillMaxWidth()) {
        SectionHeader(label, more)
        LazyRow(state = list, horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
            items(titles, key = Title::id, contentType = { "poster" }) { title ->
                Poster(title, open, Modifier.width(width).then(reveal.modifier(title.id)), section = label)
            }
        }
    }
}

@Composable
internal fun Progress(progress: Float, modifier: Modifier = Modifier) {
    val palette = LocalCinePalette.current
    Box(modifier.height(2.dp).clip(CineSpace.pill).background(palette.surfaces.border)) {
        Spacer(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(palette.accentFill))
    }
}

@Composable
internal fun EmptyState(icon: Int, title: String, message: String, modifier: Modifier = Modifier,
                        actionLabel: String? = null, action: () -> Unit = {}) {
    val palette = LocalCinePalette.current
    Column(
        modifier.fillMaxWidth().padding(CineSpace.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CineSpace.gutter, Alignment.CenterVertically),
    ) {
        Box(Modifier.size(CineHubIcons.Empty).background(palette.surfaces.elevated, CineSpace.pill),
            contentAlignment = Alignment.Center) {
            CineHubIcons.Glyph(icon, palette.accent, size = CineHubIcons.Large)
        }
        Text(title, CineType.title, align = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(message, CineType.body, palette.surfaces.secondaryText, align = TextAlign.Center)
        if (actionLabel != null) Button(actionLabel, action)
    }
}

@Composable
internal fun Sheet(title: String, close: () -> Unit, visible: Boolean = true, animate: Boolean = true,
                   body: @Composable ColumnScope.() -> Unit) {
    val colors = LocalCinePalette.current.surfaces
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val baseMotion = LocalCineMotion.current
    val motion = baseMotion.copy(enabled = baseMotion.enabled && animate)
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = visible
    if (!visible && !visibility.currentState && visibility.isIdle) return
    val pane = localizedUi(title)
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        AnimatedVisibility(visibility, Modifier.fillMaxSize(), enter = EnterTransition.None, exit = ExitTransition.None) {
            Box(Modifier.fillMaxSize()) {
                val dismissLabel = localizedUi("Đóng bảng tùy chọn")
                Box(Modifier.matchParentSize().animateEnterExit(
                    enter = if (motion.enabled) fadeIn(motion.tweenSpec(MotionTime.BottomSheet)) else EnterTransition.None,
                    exit = if (motion.enabled) fadeOut(motion.tweenSpec(MotionTime.Sheet)) else ExitTransition.None)
                    .background(Color.Black.copy(alpha = .52f))
                    .clickable(remember { MutableInteractionSource() }, indication = null, enabled = visible,
                        onClickLabel = dismissLabel, onClick = close))
                Box(Modifier.align(Alignment.BottomCenter).imePadding().statusBarsPadding()) {
                    var drag by remember { mutableFloatStateOf(0f) }
                    var displaced by remember { mutableFloatStateOf(0f) }
                    val threshold = with(androidx.compose.ui.platform.LocalDensity.current) { CineSpace.touch.toPx() }
                    val dragState = rememberDraggableState { delta ->
                        drag = (drag + delta).coerceAtLeast(0f)
                        displaced = drag
                    }
                    Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().animateEnterExit(
                        enter = if (motion.enabled) slideInVertically(motion.tweenSpec(MotionTime.BottomSheet)) { it }
                            else EnterTransition.None,
                        exit = if (motion.enabled) slideOutVertically(motion.tweenSpec(MotionTime.Sheet)) { it }
                            else ExitTransition.None)
                        .graphicsLayer { translationY = displaced }
                        .background(colors.elevated, shape).navigationBarsPadding()
                        .semantics { paneTitle = pane }.testTag("cine-bottom-sheet")
                        .padding(horizontal = CineSpace.margin).padding(bottom = CineSpace.margin)) {
                        Box(Modifier.fillMaxWidth().height(24.dp).draggable(dragState, Orientation.Vertical, enabled = visible,
                            onDragStopped = { velocity ->
                                if (drag >= threshold || velocity > threshold * 14) close()
                                else Animatable(displaced).animateTo(0f, motion.settle()) { displaced = value }
                                drag = 0f
                            }), contentAlignment = Alignment.Center) {
                            Spacer(Modifier.width(36.dp).height(3.dp)
                                .background(LocalCinePalette.current.mutedText, CineSpace.pill))
                        }
                        body()
                    }
                }
            }
        }
    }
}

@Composable
internal fun UnavailableNotifications() {
    val palette = LocalCinePalette.current
    IconAction(R.drawable.ic_bell, "Thông báo chưa khả dụng", {}, tint = palette.mutedText, enabled = false)
}

internal fun columnsFor(width: Dp, density: PosterDensity): Int =
    if (width >= 600.dp) density.compactColumns + 2 else density.compactColumns
