package com.example.cinehub.stitch

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.example.cinehub.BuildConfig
import com.example.cinehub.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
internal fun LocalProfileScreen(
    appearance: Appearance, catalog: Catalog, saveError: Boolean,
    back: () -> Unit, open: OpenTitle, openLibrary: (LibrarySection) -> Unit, openFullProfile: () -> Unit,
) {
    val palette = LocalCinePalette.current
    val list = rememberLazyListState()
    var about by rememberSaveable { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    val motion = LocalCineMotion.current
    val surrounding = androidx.compose.animation.core.animateFloatAsState(
        if (dragging && motion.enabled) .78f else 1f,
        motion.tweenSpec(MotionTime.Fast),
        label = "Nội dung quanh thẻ hồ sơ",
    )
    val dragFeedback = Modifier.graphicsLayer {
        compositingStrategy = CompositingStrategy.ModulateAlpha
        alpha = surrounding.value
    }
    val name = appearance.localDisplayName

    SettingsPage(
        if (name.isBlank()) "Hồ sơ" else "Xin chào, $name",
        list,
        "local-profile",
        back,
        SettingsType.display
    ) { reveal ->
        revealItem(reveal, "profile-card") { ProfileMembershipCard(name, appearance.localAvatarUri, { dragging = it }, openFullProfile) }
        if (saveError) revealItem(reveal, "profile-save-error") {
            Text("Chưa lưu được hồ sơ. Vui lòng thử lại.", color = palette.accent)
        }
        revealItem(reveal, "watching-stats") {
            Box(dragFeedback) { WatchingStatsCard(catalog) }
        }
        revealItem(reveal, "library-shortcuts") {
            Column(dragFeedback, verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                SettingsLink(R.drawable.ic_heart, "Yêu thích", "${catalog.initialSaved.size} phim") {
                    openLibrary(
                        LibrarySection.Favorite
                    )
                }
                SettingsLink(R.drawable.ic_follow, "Danh sách xem", "${catalog.watchlist.size} phim") {
                    openLibrary(
                        LibrarySection.Saved
                    )
                }
            }
        }
        if (catalog.history.isNotEmpty()) revealItem(reveal, "recent-activity") {
            Box(dragFeedback) {
                PosterRail("Hoạt động xem gần đây", catalog.history.take(8).map { it.title }, open)
            }
        }
        revealItem(reveal, "version") {
            Box(dragFeedback) {
                SettingsLink(
                    R.drawable.ic_info,
                    "Thông tin ứng dụng",
                    "CINEHUB · ${BuildConfig.VERSION_NAME}"
                ) { about = true }
            }
        }
    }
    AppAboutSheet(about) { about = false }
}

@Composable
private fun ProfileMembershipCard(name: String, avatarUri: String?, onDrag: (Boolean) -> Unit, edit: () -> Unit) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val motion = LocalCineMotion.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val dragCallback by rememberUpdatedState(onDrag)
    var tilt by remember { mutableStateOf(Offset.Zero) }
    val fill = motionColor(if (pressed) colors.secondary else colors.elevated, "Nền thẻ hồ sơ")
    val gesture = if (motion.enabled) Modifier.pointerInput(motion) {
        coroutineScope {
            var release: Job? = null
            fun finish() {
                dragCallback(false)
                release = launch {
                    Animatable(tilt, Offset.VectorConverter).animateTo(Offset.Zero, motion.profileSpring()) {
                        tilt = value
                    }
                }
            }
            try {
                detectHorizontalDragGestures(
                    onDragStart = { release?.cancel(); dragCallback(true) },
                    onDragEnd = ::finish,
                    onDragCancel = ::finish,
                ) { change, _ ->
                    tilt = Offset(
                        (change.position.x * 2f / size.width.coerceAtLeast(1) - 1f).coerceIn(-1f, 1f),
                        (change.position.y * 2f / size.height.coerceAtLeast(1) - 1f).coerceIn(-1f, 1f),
                    )
                }
            } finally {
                tilt = Offset.Zero
                dragCallback(false)
            }
        }
    } else Modifier
    Box(
        Modifier
            .fillMaxWidth()
            .testTag("profile-membership")
            .then(gesture)
            .graphicsLayer {
                if (motion.enabled) {
                    cameraDistance = size.width.coerceAtLeast(1f) * 2f
                    rotationY = tilt.x * 10f
                    rotationX = -tilt.y * 8f
                    translationX = tilt.x * 24.dp.toPx()
                    translationY = tilt.y * 10.dp.toPx()
                    scaleX = 1f - .02f * maxOf(abs(tilt.x), abs(tilt.y))
                    scaleY = scaleX
                }
            }
            .pressMotion(pressed, minimum = .98f)
            .clip(ProfileCardShape)
            .action(ProfileCardShape, label = "Chỉnh sửa hồ sơ", interactionSource = source, onClick = edit)
    ) {
        Spacer(Modifier.matchParentSize().profileSharedBounds("surface", surface = true).background(fill, ProfileCardShape))
        Column(Modifier.padding(CineSpace.margin), verticalArrangement = Arrangement.spacedBy(CineSpace.margin)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CineSpace.small)
            ) {
                CineHubIcons.Glyph(R.drawable.ic_logo, colors.primaryText, size = CineHubIcons.Small)
                Text("CINEHUB", CineType.wordmark)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)
            ) {
                ProfileAvatar(name, avatarUri, size = 56.dp, modifier = Modifier.profileSharedBounds("avatar"))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
                    Text(name.ifBlank { localizedUi("Khách") }, SettingsType.name, modifier = Modifier.profileSharedBounds("name"),
                        lines = 1, localize = false, softWrap = false, overflow = TextOverflow.Clip)
                    Text("Chỉnh sửa hồ sơ", SettingsType.profileSecondary, palette.profileSecondaryText(),
                        Modifier.profileSharedBounds("edit"), lines = 1, softWrap = false, overflow = TextOverflow.Clip)
                }
                CineHubIcons.Glyph(R.drawable.ic_arrow, palette.mutedText, size = CineHubIcons.Small)
            }
        }
    }
}

@Composable
internal fun ProfileAvatar(name: String, avatarUri: String?, size: Dp = 52.dp, modifier: Modifier = Modifier) {
    val colors = LocalCinePalette.current.surfaces
    Box(modifier
        .size(size)
        .background(colors.secondary, CineSpace.pill), contentAlignment = Alignment.Center) {
        if (name.isBlank()) CineHubIcons.Glyph(R.drawable.ic_library, colors.primaryText, size = CineHubIcons.Large)
        else Text(name.first().uppercase(), if (size >= 96.dp) SettingsType.display else SettingsType.card, localize = false)
        if (avatarUri != null) {
            AsyncImage(Uri.parse(avatarUri), localizedUi("Ảnh hồ sơ"),
                Modifier.matchParentSize().clip(CineSpace.pill), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
private fun WatchingStatsCard(catalog: Catalog) {
    val palette = LocalCinePalette.current
    val completed = remember(catalog.completedEpisodes) { catalog.completedEpisodes.values.sumOf(Set<String>::size) }
    val movies = remember(catalog.history) {
        catalog.history.asSequence().filterNot { it.title.series }.distinctBy { it.title.id }.count()
    }
    val minutes = catalog.viewingTimeMs / 60_000
    SettingsPanel {
        Column(Modifier.padding(CineSpace.margin), verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
            Heading("Thống kê xem phim", SettingsType.card)
            when {
                catalog.libraryLoading -> CineSkeleton(Modifier
                    .fillMaxWidth()
                    .height(CineSpace.touch))
                catalog.viewingTimeMs <= 0L && catalog.history.isEmpty() && completed == 0 ->
                    Text("Chưa có hoạt động xem trên thiết bị này.", SettingsType.item, palette.surfaces.secondaryText)

                else -> {
                    Text("Tổng thời gian xem", SettingsType.description, palette.surfaces.secondaryText)
                    if (minutes == 0L) {
                        Text(if (catalog.viewingTimeMs > 0L) "Dưới 1 phút" else "Chưa ghi nhận", SettingsType.item)
                    } else Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                        if (minutes >= 60) StatisticNumber(minutes / 60, "giờ", inlineUnit = true)
                        StatisticNumber(minutes % 60, "phút", inlineUnit = true)
                    }
                    Divider()
                    Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.margin)) {
                        StatisticNumber(movies.toLong(), "phim đã xem")
                        StatisticNumber(completed.toLong(), "tập đã hoàn thành")
                    }
                    catalog.mostWatchedGenre?.let {
                        Text("Xem nhiều nhất · $it", SettingsType.description, palette.surfaces.secondaryText)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticNumber(number: Long, unit: String, inlineUnit: Boolean = false) {
    val palette = LocalCinePalette.current
    var lastTarget by rememberSaveable { mutableLongStateOf(0L) }
    val animated = remember { Animatable(lastTarget.toFloat()) }
    val motion = LocalCineMotion.current
    LaunchedEffect(number, motion) {
        lastTarget = number
        if (motion.enabled) animated.animateTo(number.toFloat(), motion.tweenSpec(MotionTime.Normal))
        else animated.snapTo(number.toFloat())
    }
    val value = if (motion.enabled) animated.value.toLong().toString() else number.toString()
    if (inlineUnit) {
        Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
            Text(value, SettingsType.number, modifier = Modifier.alignByBaseline())
            Text(unit, SettingsType.profileSecondary, palette.profileSecondaryText(), Modifier.alignByBaseline())
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, SettingsType.number)
            Text(unit, SettingsType.profileSecondary, palette.profileSecondaryText())
        }
    }
}

@Composable
internal fun EditProfileSheet(name: String, avatarUri: String?, visible: Boolean, close: () -> Unit, save: (String, String?) -> Unit) {
    Sheet("Chỉnh sửa hồ sơ", close, visible) {
        val palette = LocalCinePalette.current
        var draft by rememberSaveable(name) { mutableStateOf(name) }
        var photo by rememberSaveable(avatarUri) { mutableStateOf(avatarUri) }
        var photoError by rememberSaveable { mutableStateOf(false) }
        val resolver = LocalContext.current.contentResolver
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                photo = uri.toString()
                photoError = false
            }
        }
        val focus = LocalFocusManager.current
        val changed = draft.trim() != name || photo != avatarUri
        val submit = {
            if (changed) {
                val selected = photo
                val canPersist = selected == null || selected == avatarUri || runCatching {
                    resolver.takePersistableUriPermission(Uri.parse(selected), Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }.isSuccess
                focus.clearFocus()
                if (canPersist) save(draft.trim(), selected) else photoError = true
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Heading("Chỉnh sửa hồ sơ", SettingsType.page, Modifier.weight(1f))
                IconAction(R.drawable.ic_close, "Đóng", close)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter), verticalAlignment = Alignment.CenterVertically) {
                ProfileAvatar(draft.trim(), photo)
                Button("Chọn ảnh", { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    Modifier.weight(1f), filled = false)
                if (photo != null) IconAction(R.drawable.ic_close, "Xóa ảnh hồ sơ", { photo = null; photoError = false })
            }
            if (photoError) Text("Không lưu được ảnh này. Vui lòng chọn ảnh khác.", color = palette.accent)
            LocalField(
                draft,
                { draft = it.take(48) },
                "Tên hiển thị",
                Modifier.fillMaxWidth(),
                inSharedContainer = true,
                onDone = submit
            )
            Button("Lưu hồ sơ", submit, Modifier.fillMaxWidth(), enabled = changed)
        }
    }
}
