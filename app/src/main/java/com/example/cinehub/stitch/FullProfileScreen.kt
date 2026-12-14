package com.example.cinehub.stitch

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cinehub.R

internal const val FullProfileRoute = "profile_detail"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun Modifier.profileSharedBounds(key: String, surface: Boolean = false): Modifier {
    val shared = LocalCineSharedScope.current ?: return this
    val visibility = LocalCineVisibility.current ?: return this
    val motion = LocalCineMotion.current
    if (!motion.enabled) return this
    return with(shared) {
        val bounds = sharedBounds(
            rememberSharedContentState(key), visibility,
            boundsTransform = BoundsTransform { _, _ -> motion.tweenSpec<Rect>(MotionTime.ProfileShared) },
            resizeMode = if (key == "name") SharedTransitionScope.ResizeMode.scaleToBounds()
                else SharedTransitionScope.ResizeMode.RemeasureToBounds,
            zIndexInOverlay = if (surface) 0f else 1f,
        )
        if (key == "edit") bounds.skipToLookaheadSize() else bounds
    }
}

@Composable
internal fun FullProfileScreen(appearance: Appearance, catalog: Catalog, update: ChangeAppearance,
                               back: () -> Unit, open: OpenTitle, saveError: Boolean = false) {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val transition = LocalCineVisibility.current?.transition
    val landed = !motion.enabled || transition == null ||
        (transition.currentState == EnterExitState.Visible && transition.targetState == EnterExitState.Visible)
    val revealContent = transition == null || transition.targetState == EnterExitState.Visible
    var editing by rememberSaveable { mutableStateOf(false) }
    val name = appearance.localDisplayName
    val editFill = updateProfileEditFill(revealContent, motion)
    Box(Modifier.fillMaxSize().testTag("profile-detail")) {
        Spacer(Modifier.matchParentSize().profileSharedBounds("surface", surface = true)
            .background(palette.surfaces.background, ProfileCardShape))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = CineSpace.margin)
            .padding(top = CineSpace.touch, bottom = CineSpace.large + LocalBottomChromeInset.current),
            verticalArrangement = Arrangement.spacedBy(CineSpace.margin), horizontalAlignment = Alignment.CenterHorizontally) {
            var drag by remember { mutableFloatStateOf(0f) }
            val threshold = with(LocalDensity.current) { 72.dp.toPx() }
            Column(Modifier.fillMaxWidth().testTag("profile-detail-hero").draggable(rememberDraggableState { drag = (drag + it).coerceAtLeast(0f) },
                Orientation.Vertical, enabled = landed, onDragStarted = { drag = 0f },
                onDragStopped = { if (drag >= threshold) back(); drag = 0f }),
                verticalArrangement = Arrangement.spacedBy(CineSpace.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
                ProfileAvatar(name, appearance.localAvatarUri, size = 96.dp, modifier = Modifier.profileSharedBounds("avatar"))
                Text(name.ifBlank { localizedUi("Khách") }, SettingsType.display,
                    modifier = Modifier.profileSharedBounds("name"), align = TextAlign.Center, localize = false,
                    lines = 1, softWrap = false, overflow = TextOverflow.Clip)
            }
            Box(Modifier.profileSharedBounds("edit").heightIn(min = CineSpace.touch)
                .action(CineSpace.pill, enabled = landed) { editing = true },
                contentAlignment = Alignment.Center) {
                Spacer(Modifier.matchParentSize().graphicsLayer {
                    alpha = editFill.value
                    translationY = CineSpace.large.toPx() * (1f - editFill.value)
                }.background(palette.surfaces.elevated, CineSpace.pill))
                Text("Chỉnh sửa hồ sơ", SettingsType.profileSecondary, palette.profileSecondaryText(),
                    Modifier.padding(horizontal = CineSpace.margin), lines = 1, softWrap = false, overflow = TextOverflow.Clip)
            }
            if (saveError) Text("Chưa lưu được hồ sơ. Vui lòng thử lại.", color = palette.accent)
            ProfileReveal(revealContent, 1) { Divider() }
            ProfileReveal(revealContent, 2) { ProfileStats(catalog) }
            ProfileReveal(revealContent, 3) {
                if (catalog.history.isNotEmpty()) PosterRail("Xem gần đây", catalog.history.take(8).map { it.title }, open)
                else Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    Heading("Xem gần đây", SettingsType.card)
                    Text("Chưa có lịch sử xem", SettingsType.description, palette.mutedText)
                }
            }
        }
        if (landed) IconAction(R.drawable.ic_back, "Quay lại", back, Modifier.align(Alignment.TopStart))
    }
    EditProfileSheet(name, appearance.localAvatarUri, visible = editing, close = { editing = false }) { next, photo ->
        update { it.copy(localDisplayName = next, localAvatarUri = photo) }
        editing = false
    }
}

@Composable
private fun updateProfileEditFill(visible: Boolean, motion: CineMotion): State<Float> {
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    val transition = rememberTransition(state, label = "Profile edit pill")
    return transition.animateFloat(transitionSpec = {
        if (!motion.enabled) androidx.compose.animation.core.snap()
        else if (targetState) profileTween(MotionTime.ProfileReveal, MotionTime.ProfileStagger)
        else profileTween(MotionTime.ProfileExit)
    }, label = "Profile edit pill opacity") { if (it) 1f else 0f }
}

@Composable
private fun ProfileReveal(visible: Boolean, index: Int, content: @Composable () -> Unit) {
    val motion = LocalCineMotion.current
    AnimatedVisibility(
        visible, Modifier.fillMaxWidth(),
        enter = if (motion.enabled) {
            val duration = MotionTime.ProfileReveal
            val delay = (index + 1) * MotionTime.ProfileStagger
            val distance = with(LocalDensity.current) { CineSpace.large.roundToPx() }
            fadeIn(profileTween(duration, delay)) +
                slideInVertically(profileTween(duration, delay)) { distance }
        } else EnterTransition.None,
        exit = if (motion.enabled) fadeOut(profileTween(MotionTime.ProfileExit)) else ExitTransition.None,
    ) { content() }
}

@Composable
private fun ProfileStats(catalog: Catalog) {
    val movies = remember(catalog.history) {
        catalog.history.asSequence().filterNot { it.title.series }.distinctBy { it.title.id }.count()
    }
    val episodes = remember(catalog.completedEpisodes) { catalog.completedEpisodes.values.sumOf(Set<String>::size) }
    val minutes = catalog.viewingTimeMs / 60_000
    val watchTime = when {
        minutes >= 60 -> "${minutes / 60}h ${minutes % 60}m"
        minutes > 0 -> "${minutes}m"
        catalog.viewingTimeMs > 0L -> "<1m"
        else -> "0m"
    }
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        ProfileStat(watchTime, "Tổng thời gian xem", Modifier.weight(1f).fillMaxHeight())
        ProfileStat(movies.toString(), "phim đã xem", Modifier.weight(1f).fillMaxHeight())
        ProfileStat(episodes.toString(), "tập đã hoàn thành", Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun ProfileStat(value: String, label: String, modifier: Modifier) {
    SettingsPanel(modifier) {
        Column(Modifier.padding(CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
            Text(value, SettingsType.name)
            Text(label, SettingsType.profileSecondary, LocalCinePalette.current.profileSecondaryText())
        }
    }
}
