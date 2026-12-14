package com.example.cinehub.stitch

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.cinehub.R
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

private enum class PlaybackMenu(val title: String) {
    Audio("Âm thanh"), Subtitles("Phụ đề"), Speed("Tốc độ phát"), Quality("Chất lượng"), Source("Nguồn phát"),
}

@Composable
internal fun PlayerPreview(
    window: PlaybackWindow, session: PlaybackSession, title: Title,
    episodeNumber: Int, settings: PlayerSettings, back: () -> Unit, nextEpisode: ((Int) -> Unit)?,
    pictureInPicture: Boolean = false, openPictureInPicture: (() -> Unit)? = null,
    sources: List<PlaybackSource> = emptyList(), switchSource: (String) -> Unit = {},
    castPrevious: (() -> Unit)? = null, castNext: (() -> Unit)? = null,
    castDevices: CastDeviceRepository? = null, disconnectCast: () -> Unit = {},
) {
    val episode = title.episodes.firstOrNull { it.number == episodeNumber }
    val mediaEpisode = episode ?: title.episodes.singleOrNull()?.takeUnless { title.series }
    val embedOnly = mediaEpisode?.servers?.let { servers ->
        servers.any { it.hasEmbed } && servers.none { it.hasDirectHls || it.hlsUrl != null }
    } == true
    val next = title.episodes.firstOrNull { it.number == (episode?.number ?: if (title.series) 1 else 0) + 1 }
    val label = episode?.let { "${title.original} · Tập ${it.number}" } ?: title.original
    val currentPalette = LocalCinePalette.current
    val controlsPalette = if (currentPalette.mode == ThemeMode.Dark) currentPalette
        else paletteFor(ThemeMode.Dark, LocalAppearance.current.accent)
    val baseMotion = LocalCineMotion.current
    CompositionLocalProvider(LocalCinePalette provides controlsPalette,
        LocalCineHaptic provides settings.haptic,
        LocalCineMotion provides baseMotion.copy(enabled = baseMotion.enabled && !settings.reduceMotion)) {
        val advance = if (session.isCasting) castNext
            else if (next != null && nextEpisode != null) ({ nextEpisode(next.number) }) else null
        PlaybackScreen(window, session, title, label, advance, castPrevious, settings, back, pictureInPicture,
            openPictureInPicture.takeUnless { session.isCasting }, sources, switchSource, embedOnly,
            castDevices, disconnectCast, currentPalette,
            CastPickerMedia(title.name, mediaEpisode?.title, title.poster, title.posterUrl, title.backdropUrl))
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlaybackScreen(
    window: PlaybackWindow, session: PlaybackSession, title: Title, label: String, next: (() -> Unit)?,
    previous: (() -> Unit)?,
    settings: PlayerSettings, back: () -> Unit, pictureInPicture: Boolean, openPictureInPicture: (() -> Unit)?,
    sources: List<PlaybackSource>, switchSource: (String) -> Unit, embedOnly: Boolean,
    castDevices: CastDeviceRepository?, disconnectCast: () -> Unit, pickerPalette: CinePalette, castMedia: CastPickerMedia,
) {
    val motion = LocalCineMotion.current
    val accent = LocalCinePalette.current
    val feedback = rememberCineFeedback()
    val status = session.status
    val controlSpacing = playerControlSpacing(settings.style)
    val (controlForeground, controlFill) = playerControlColors(settings.style, accent)
    var menu by remember(session) { mutableStateOf<PlaybackMenu?>(null) }
    var displayedMenu by remember(session) { mutableStateOf<PlaybackMenu?>(null) }
    var hud by remember(session) { mutableStateOf<PlayerGestureHud?>(null) }
    var showHud by remember(session) { mutableStateOf(false) }
    var scrub by remember(session) { mutableStateOf<Long?>(null) }
    var interaction by remember(session) { mutableIntStateOf(0) }
    var pickerOpen by remember(session) { mutableStateOf(false) }
    var pendingCast by remember(session) { mutableStateOf<String?>(null) }
    val castSnackbar = remember(session) { SnackbarHostState() }
    val language = LocalAppearance.current.language

    LaunchedEffect(session.castDevice) {
        if (session.isCasting) pendingCast = null
    }
    LaunchedEffect(session.castIssue) {
        val issue = session.castIssue ?: return@LaunchedEffect
        pendingCast = null
        castSnackbar.showSnackbar(language.translate(when (issue) {
            CastIssue.ConnectionFailed -> "Không kết nối được với TV."
            CastIssue.DeviceLost -> "Mất kết nối với TV. Đã chuyển về điện thoại."
        }))
        if (session.castIssue == issue) session.castIssue = null
    }

    fun touch() { interaction++ }
    fun announce(value: PlayerGestureHud?) {
        if (value != null) hud = value
        showHud = value != null
        touch()
    }
    fun closeMenu() { menu = null; touch() }
    fun goBack() {
        if (session.fullscreen) {
            session.fullscreen = false
            session.controls = true
            touch()
        } else back()
    }
    val showControls = session.controls && !session.locked
    val enter = if (motion.enabled) fadeIn(motion.tweenSpec(MotionTime.Fast)) else EnterTransition.None
    val exit = if (motion.enabled) fadeOut(motion.tweenSpec(MotionTime.Fast)) else ExitTransition.None
    BackHandler(enabled = session.fullscreen, onBack = ::goBack)

    LaunchedEffect(session, status.ended, settings.autoNext, session.foreground, next != null) {
        if (session.foreground && status.ended && settings.autoNext) next?.invoke()
    }

    LaunchedEffect(session, session.foreground, status.playing, session.isCasting) {
        if (!session.isCasting && session.foreground && status.playing) while (true) {
            session.updatePosition()
            delay(220)
        }
    }
    LaunchedEffect(interaction, session.foreground, status.playing, showControls, menu, scrub != null, settings.autoHide, session.isCasting, pickerOpen) {
        if (!pickerOpen && !session.isCasting && settings.autoHide && session.foreground && status.playing && showControls && menu == null && scrub == null) {
            delay(3200)
            session.controls = false
        }
    }
    LaunchedEffect(interaction, showHud) {
        if (showHud) {
            delay(1000)
            showHud = false
        }
    }
    if (pictureInPicture) {
        PlayerSurface(session, Modifier.fillMaxSize(), showControls = false)
        return
    }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val leftEdge = maxOf(WindowInsets.systemGestures.getLeft(density, layoutDirection),
        WindowInsets.displayCutout.getLeft(density, layoutDirection), with(density) { 16.dp.roundToPx() })
    val rightEdge = maxOf(WindowInsets.systemGestures.getRight(density, layoutDirection),
        WindowInsets.displayCutout.getRight(density, layoutDirection), with(density) { 16.dp.roundToPx() })
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val landscape = maxWidth > maxHeight
        val preview = if (landscape && maxWidth / maxHeight >= 16f / 9) {
            Modifier.fillMaxHeight().aspectRatio(16f / 9, matchHeightConstraintsFirst = true)
        } else Modifier.fillMaxWidth().aspectRatio(16f / 9)
        if (!session.isCasting && session.localEngine != null && status.played) {
            PlayerSurface(session, Modifier.matchParentSize(), showControls)
        } else {
            Artwork(title.backdrop, preview.align(Alignment.Center), title.backdropUrl ?: title.posterUrl)
        }

        if (!session.locked && !status.error) {
            Box(
                Modifier.matchParentSize().semantics {
                    val labelAction = if (showControls) "Ẩn điều khiển" else "Hiện điều khiển"
                    contentDescription = labelAction
                    onClick(labelAction) {
                        session.controls = !session.controls
                        touch()
                        true
                    }
                }.playerGestures(
                    session, window, settings, menu == null && scrub == null,
                    leftEdge, rightEdge,
                    onTap = { session.controls = !session.controls; touch() },
                    onInteraction = ::touch, onHud = ::announce, onHaptic = feedback,
                ),
            )
        }
        AnimatedVisibility(showControls, enter = enter, exit = exit) {
            Column(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = .76f),
                        .29f to Color.Black.copy(alpha = .16f), .69f to Color.Black.copy(alpha = .08f),
                        1f to Color.Black.copy(alpha = .9f)))
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = CineSpace.small), verticalAlignment = Alignment.CenterVertically) {
                    IconAction(R.drawable.ic_back, "Quay lại", ::goBack, tint = Color.White)
                    Column(Modifier.weight(1f)) {
                        Text(label, CineType.title, Color.White, lines = 2)
                        if (session.isCasting) {
                            Text("${localizedUi("Đang phát trên")} ${session.castDevice ?: "TV"}",
                                CineType.labelSmall, Color.White, lines = 2)
                        }
                    }
                    if (session.showCastAction && castDevices != null) {
                        IconAction(if (session.isCasting) R.drawable.ic_cast_connected else R.drawable.ic_cast,
                            "Phát lên tivi", { pickerOpen = true; touch() },
                            tint = if (session.isCasting) accent.accent else Color.White)
                    }
                    if (!session.isCasting && session.engine != null && !status.error) {
                        IconAction(R.drawable.ic_lock, "Khóa điều khiển", {
                            session.locked = true
                            menu = null
                            showHud = false
                            feedback()
                        }, tint = Color.White)
                    }
                    if (!status.error) IconAction(
                        if (session.fullscreen) R.drawable.ic_minimize else R.drawable.ic_expand,
                        if (session.fullscreen) "Thoát toàn màn hình" else "Toàn màn hình",
                        { session.fullscreen = !session.fullscreen; touch(); feedback() }, tint = Color.White,
                        fill = Color.Black.copy(alpha = .64f),
                    )
                }
                if (embedOnly || (session.castRoutesAvailable && !session.canCast) || session.castCorsWarning) {
                    Text(if (session.castCorsWarning) "Nguồn này có thể không phát được trên TV."
                        else "Không thể phát tập này trên TV", CineType.labelSmall, Color.White,
                        Modifier.padding(horizontal = CineSpace.margin, vertical = CineSpace.xs))
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    when {
                        status.error -> Column(horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                            Text("Không phát được video", CineType.title, Color.White)
                            Button("Thử lại", { session.retry(); touch() })
                        }
                        else -> Row(horizontalArrangement = Arrangement.spacedBy(controlSpacing),
                            verticalAlignment = Alignment.CenterVertically) {
                            val interval = settings.seekSeconds * 1000L
                            SeekAction(settings.seekSeconds, false, status.seekable,
                                { session.seekTo(session.position - interval); touch() },
                            )
                            IconAction(
                                if (status.requestedPlay) R.drawable.ic_pause else R.drawable.ic_play,
                                when {
                                    session.engine == null -> "Chưa có nguồn phát"
                                    status.requestedPlay -> "Tạm dừng"
                                    !status.played && session.source?.testMedia == true -> "Phát video thử nghiệm"
                                    else -> "Phát"
                                },
                                { session.togglePlay(); touch(); feedback() }, tint = controlForeground,
                                fill = controlFill, enabled = session.engine != null, animateIcon = true,
                            )
                            SeekAction(settings.seekSeconds, true, status.seekable,
                                { session.seekTo(session.position + interval); touch() },
                            )
                        }
                    }
                }
                PlaybackFooter(
                    session, next, previous, scrub, { scrub = it; touch() },
                    onMenu = { displayedMenu = it; menu = it; touch() }, openPictureInPicture = openPictureInPicture,
                    multipleSources = sources.size > 1,
                    toggleFit = {
                        session.fill = !session.fill
                        announce(PlayerGestureHud(PlayerGestureKind.Zoom,
                            if (session.fill) "Lấp đầy · Fill" else "Vừa khung · Fit"))
                    },
                )
            }
        }
        if (session.locked) {
            Box(Modifier.matchParentSize().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            })
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(CineSpace.margin)) {
                IconAction(R.drawable.ic_unlock, "Mở khóa điều khiển", {
                    session.locked = false
                    session.controls = true
                    touch()
                    feedback()
                }, Modifier.align(Alignment.CenterStart), Color.White, Color.Black.copy(alpha = .76f))
            }
        }
        val lastHud = hud
        if (lastHud != null) {
            val anchor = when (lastHud.kind) {
                PlayerGestureKind.Brightness -> Alignment.CenterStart
                PlayerGestureKind.Volume -> Alignment.CenterEnd
                PlayerGestureKind.Jump, PlayerGestureKind.Seek, PlayerGestureKind.Zoom -> Alignment.TopCenter
            }
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = CineSpace.margin)) {
                AnimatedVisibility(showHud && !session.locked, Modifier.align(anchor).padding(
                    top = if (lastHud.level == null) if (landscape) CineSpace.gutter else 72.dp else 0.dp,
                ), enter = enter, exit = exit) { GestureHud(lastHud, session.source) }
            }
        }
        if (!pickerOpen) CastSnackbar(castSnackbar, Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(bottom = CineSpace.margin))
    }
    if (pickerOpen && castDevices != null) {
        CompositionLocalProvider(LocalCinePalette provides pickerPalette) {
            CastPickerSheet(castMedia, castDevices, session.canCast, session.isCasting, pendingCast, castSnackbar,
                onDismiss = { pickerOpen = false; touch() },
                onPhone = {
                    disconnectCast()
                    pendingCast = null
                    pickerOpen = false
                    touch()
                },
                onSelect = { id ->
                    if (castDevices.select(id)) pendingCast = id else session.castIssue = CastIssue.ConnectionFailed
                },
                onRouteConnected = { pendingCast = null },
                onRouteLost = {
                    if (!session.isCasting) disconnectCast()
                    session.castIssue = CastIssue.ConnectionFailed
                },
            )
        }
    }
    val activeMenu = displayedMenu
    if (activeMenu != null && (!status.error || activeMenu == PlaybackMenu.Source)) {
        Sheet(activeMenu.title, ::closeMenu, visible = menu != null) {
            Heading(activeMenu.title, modifier = Modifier.padding(vertical = CineSpace.gutter))
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                when (activeMenu) {
                    PlaybackMenu.Source -> sources.forEachIndexed { index, source ->
                        val selected = source.sourceId == session.source?.sourceId
                        ChoiceLine(source.serverLabel ?: "Nguồn ${index + 1}", selected) {
                            closeMenu()
                            if (!selected) switchSource(source.sourceId)
                        }
                    }
                    PlaybackMenu.Quality -> {
                        ChoiceLine("Tự động", session.engine?.trackSelectionParameters?.overrides?.values?.none { it.type == C.TRACK_TYPE_VIDEO } == true) {
                            session.selectVideo(null)
                            closeMenu()
                        }
                        session.tracks(C.TRACK_TYPE_VIDEO).distinctBy(MediaTrack::label).forEach { track ->
                            ChoiceLine(track.label, track.selected) { session.selectVideo(track); closeMenu() }
                        }
                    }
                    PlaybackMenu.Speed -> listOf(.5f, .75f, 1f, 1.25f, 1.5f, 2f).forEach { value ->
                        ChoiceLine("${value.toString().trimEnd('0').trimEnd('.').replace('.', ',')}×", value == status.speed) {
                            session.setSpeed(value)
                            closeMenu()
                        }
                    }
                    PlaybackMenu.Audio, PlaybackMenu.Subtitles -> {
                        val type = if (activeMenu == PlaybackMenu.Audio) C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
                        val tracks = session.tracks(type)
                        if (type == C.TRACK_TYPE_TEXT) ChoiceLine("Tắt phụ đề", tracks.none(MediaTrack::selected)) {
                            session.chooseTrack(type, null)
                            closeMenu()
                        }
                        tracks.forEach { track -> ChoiceLine(track.label, track.selected) {
                            session.chooseTrack(type, track)
                            closeMenu()
                        } }
                    }
                }
            }
        }
    }
}

internal fun playerControlSpacing(style: PlayerStyle) =
    if (style == PlayerStyle.Minimal) CineSpace.gutter else CineSpace.large

internal fun playerControlColors(style: PlayerStyle, palette: CinePalette): Pair<Color, Color> = when (style) {
    PlayerStyle.Cinematic -> palette.onAccent to palette.accentFill
    PlayerStyle.Minimal -> Color.White to Color.Transparent
    PlayerStyle.Classic -> Color.White to Color.Black.copy(alpha = .72f)
}

@Composable
private fun SeekAction(seconds: Int, forward: Boolean, enabled: Boolean, action: () -> Unit) {
    val ink = if (enabled) Color.White else Color.White.copy(alpha = .62f)
    val description = "${if (forward) "Tiến" else "Lùi"} $seconds giây"
    Box(Modifier.size(CineHubIcons.Touch).background(Color.Black.copy(alpha = .72f), CineSpace.pill)
        .action(CineSpace.pill, enabled = enabled, onClick = action)
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        CineHubIcons.SeekGlyph(seconds, forward, ink)
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun PlayerSurface(session: PlaybackSession, modifier: Modifier, showControls: Boolean) {
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                isFocusable = false
                isClickable = false
                setShutterBackgroundColor(android.graphics.Color.BLACK)
                player = session.localEngine
            }
        },
        modifier = modifier,
        onReset = null,
        onRelease = { it.player = null },
        update = { view ->
            if (!session.isReleased && view.player !== session.localEngine) view.player = session.localEngine
            view.resizeMode = if (session.fill) AspectRatioFrameLayout.RESIZE_MODE_ZOOM else AspectRatioFrameLayout.RESIZE_MODE_FIT
            view.keepScreenOn = session.status.requestedPlay && session.foreground
            view.subtitleView?.setBottomPaddingFraction(if (showControls) .23f else .08f)
        },
    )
}

@Composable
private fun PlaybackFooter(
    session: PlaybackSession, next: (() -> Unit)?, previous: (() -> Unit)?, scrub: Long?, setScrub: (Long?) -> Unit,
    onMenu: (PlaybackMenu) -> Unit, openPictureInPicture: (() -> Unit)?, multipleSources: Boolean, toggleFit: () -> Unit,
) {
    val status = session.status
    val position = scrub ?: session.position
    Column(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .75f))
        .padding(horizontal = CineSpace.margin, vertical = CineSpace.xs),
        verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
        if (status.buffering && !status.error) {
            CineSkeleton(Modifier.fillMaxWidth().height(4.dp))
            Text("Đang tải video", CineType.micro, Color.White)
        } else if (status.seekable) {
            PlayerSeekbar(position, status.duration, setScrub, session::seekTo)
        } else Progress(0f, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("${playerTime(position)} / ${if (status.duration > 0) playerTime(status.duration) else "--:--"}",
                CineType.labelSmall, Color.White, Modifier.weight(1f))
            val sourceLabel = when {
                session.source == null -> "Chưa có nguồn phát được cấp phép"
                session.source.testMedia -> "Video thử nghiệm"
                else -> status.resolution.orEmpty()
            }
            if (sourceLabel.isNotEmpty()) Text(sourceLabel, CineType.labelSmall, Color.White,
                Modifier.weight(2f), align = TextAlign.End)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            if (multipleSources) item("source") { Button("Nguồn phát", { onMenu(PlaybackMenu.Source) }, filled = false) }
            if (openPictureInPicture != null && status.playing) item("pip") {
                Button("Cửa sổ nổi", openPictureInPicture, icon = R.drawable.ic_pip, filled = false)
            }
            if (previous != null) item("previous") { Button("Tập trước", previous, filled = false) }
            if (next != null) item("next") { Button("Tập tiếp theo", next, icon = R.drawable.ic_arrow, filled = false) }
            if (!session.isCasting && session.tracks(C.TRACK_TYPE_VIDEO).map(MediaTrack::label).distinct().size > 1) {
                item("quality") { Button(status.resolution ?: "Chất lượng", { onMenu(PlaybackMenu.Quality) }, filled = false) }
            }
            if (!session.isCasting && status.tracks.containsType(C.TRACK_TYPE_TEXT) && !status.error) item("subtitles") {
                Button("Phụ đề", { onMenu(PlaybackMenu.Subtitles) }, icon = R.drawable.ic_subtitles, filled = false)
            }
            if (!session.isCasting && session.engine != null && !status.error) item("speed") { Button("Tốc độ", { onMenu(PlaybackMenu.Speed) }, filled = false) }
            if (!session.isCasting && session.engine != null) {
                if (status.tracks.containsType(C.TRACK_TYPE_AUDIO) && !status.error) {
                    item("audio") { Button("Âm thanh", { onMenu(PlaybackMenu.Audio) }, icon = R.drawable.ic_volume, filled = false) }
                }
                item("fit") { Button(if (session.fill) "Lấp đầy" else "Vừa khung", toggleFit, filled = false, enabled = status.played) }
            }
        }
    }
}

@Composable
private fun PlayerSeekbar(position: Long, duration: Long, scrub: (Long?) -> Unit, commit: (Long) -> Unit) {
    val ratio = (position.toFloat() / duration).coerceIn(0f, 1f)
    val palette = LocalCinePalette.current
    val onScrub by rememberUpdatedState(scrub)
    val onCommit by rememberUpdatedState(commit)
    Box(
        Modifier.fillMaxWidth().heightIn(min = CineSpace.touch).semantics {
            contentDescription = "Thanh tua video"
            progressBarRangeInfo = ProgressBarRangeInfo(ratio, 0f..1f)
            setProgress { fraction ->
                commit((fraction.coerceIn(0f, 1f) * duration).roundToLong())
                true
            }
        }.pointerInput(duration) {
            awaitEachGesture {
                val down = awaitFirstDown()
                fun target(x: Float) = (x.div(size.width.coerceAtLeast(1)).coerceIn(0f, 1f) * duration).roundToLong()
                down.consume()
                onScrub(target(down.position.x))
                try {
                    while (true) {
                        val contact = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (contact.isConsumed) break
                        contact.consume()
                        val at = target(contact.position.x)
                        if (!contact.pressed) {
                            onCommit(at)
                            break
                        }
                        onScrub(at)
                    }
                } finally {
                    onScrub(null)
                }
            }
        }, contentAlignment = Alignment.Center,
    ) {
        Progress(ratio, Modifier.fillMaxWidth())
        BoxWithConstraints(Modifier.fillMaxWidth().height(12.dp)) {
            Box(Modifier.offset(x = (maxWidth - 12.dp) * ratio).size(12.dp)
                .background(palette.accentFill, CineSpace.pill))
        }
    }
}

@Composable
private fun ChoiceLine(label: String, selected: Boolean, choose: () -> Unit) {
    val palette = LocalCinePalette.current
    Row(Modifier.fillMaxWidth().heightIn(min = CineSpace.touch).action(onClick = choose)
        .padding(horizontal = CineSpace.small),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, CineType.label, if (selected) palette.accent else palette.surfaces.primaryText)
        if (selected) Icon(R.drawable.ic_check, palette.accent, Modifier.size(18.dp), "Đang chọn")
    }
    Divider()
}

@Composable
private fun GestureHud(hud: PlayerGestureHud, source: PlaybackSource?) {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val icon = when (hud.kind) {
        PlayerGestureKind.Brightness -> R.drawable.ic_brightness
        PlayerGestureKind.Volume -> if (hud.level == 0f) R.drawable.ic_volume_off else R.drawable.ic_volume
        PlayerGestureKind.Seek, PlayerGestureKind.Jump -> if (hud.detail.startsWith("−")) R.drawable.ic_seek_back else R.drawable.ic_seek_forward
        PlayerGestureKind.Zoom -> R.drawable.ic_expand
    }
    val thumbnail = rememberSeekThumbnail(source, hud.previewPosition)
    Column(
        Modifier.clip(CineSpace.hero).background(Color.Black.copy(alpha = .8f))
            .semantics { liveRegion = LiveRegionMode.Polite }.padding(CineSpace.gutter),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(CineSpace.xs),
    ) {
        if (thumbnail != null) {
            Image(thumbnail.asImageBitmap(), null, Modifier.width(120.dp).aspectRatio(16f / 9)
                .clip(CineSpace.tab), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.size(CineHubIcons.ExtraLarge), contentAlignment = Alignment.Center) {
                if (hud.kind == PlayerGestureKind.Jump && motion.enabled) {
                    val pulse = remember(hud) { Animatable(0f) }
                    LaunchedEffect(pulse) { pulse.animateTo(1f, motion.tweenSpec()) }
                    Box(Modifier.matchParentSize().graphicsLayer {
                        scaleX = .76f + pulse.value * .62f
                        scaleY = scaleX
                        alpha = .9f - pulse.value * .8f
                    }.background(palette.accent.copy(alpha = .28f), CineSpace.pill))
                }
                if (hud.kind == PlayerGestureKind.Volume) {
                    CineHubIcons.AnimatedGlyph(icon, palette.accent, size = CineHubIcons.Small)
                } else {
                    CineHubIcons.Glyph(icon, palette.accent, size = CineHubIcons.Small)
                }
            }
        }
        hud.level?.let { value ->
            Box(Modifier.width(4.dp).height(48.dp).clip(CineSpace.pill)
                .background(Color.White.copy(alpha = .23f))) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(value.coerceIn(0f, 1f))
                    .background(palette.accentFill))
            }
        }
        Text(hud.title, CineType.labelSmall, Color.White)
        if (hud.detail.isNotEmpty()) Text(hud.detail, CineType.labelSmall, palette.accent)
    }
}

@Composable
private fun rememberSeekThumbnail(source: PlaybackSource?, position: Long?): Bitmap? {
    val asset = source?.uri?.takeIf { it.startsWith("asset:///") }?.removePrefix("asset:///")
    val preview = source?.seekPreview
    val interval = preview?.intervalSeconds ?: 1
    val second = position?.let { it / 1000 / interval * interval }
    val context = LocalContext.current.applicationContext
    val cached = remember(source) { android.util.LruCache<Long, Bitmap>(4) }
    return produceState<Bitmap?>(null, source, second) {
        if (second == null) {
            value = null
            return@produceState
        }
        cached.get(second)?.let { value = it; return@produceState }
        if (preview == null) delay(140)
        value = withContext(Dispatchers.IO) {
            val frame = when {
                preview != null -> try {
                    context.assets.open("${preview.assetDirectory}/$second.jpg").use { BitmapFactory.decodeStream(it) }
                } catch (_: IOException) { null }
                asset != null && Build.VERSION.SDK_INT >= 27 -> {
                    val retriever = MediaMetadataRetriever()
                    try {
                        context.assets.openFd(asset).use { descriptor ->
                            retriever.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                            retriever.getScaledFrameAtTime(second * 1_000_000L,
                                MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 160, 90)
                        }
                    } catch (_: Exception) {
                        null
                    } finally {
                        retriever.release()
                    }
                }
                else -> null
            }
            frame?.also { cached.put(second, it) }
        }
    }.value
}

