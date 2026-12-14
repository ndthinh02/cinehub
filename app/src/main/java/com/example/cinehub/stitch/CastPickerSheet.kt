package com.example.cinehub.stitch

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cinehub.R
import kotlinx.coroutines.delay

private const val CastSearchTimeoutMillis = 8_000L

@Immutable
internal data class CastPickerMedia(
    val title: String,
    val episode: String?,
    @param:DrawableRes val poster: Int,
    val posterUrl: String? = null,
    val fallbackUrl: String? = null,
)

internal enum class DiscoveryState { PermissionRequired, Searching, Empty, Devices }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CastPickerSheet(
    media: CastPickerMedia,
    repository: CastDeviceRepository,
    canCast: Boolean,
    casting: Boolean,
    pending: String?,
    snackbar: SnackbarHostState,
    onDismiss: () -> Unit,
    onPhone: () -> Unit,
    onSelect: (String) -> Unit,
    onRouteConnected: () -> Unit,
    onRouteLost: () -> Unit,
) {
    val context = LocalContext.current
    fun hasPermission() = Build.VERSION.SDK_INT < 37 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(hasPermission()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = hasPermission() }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    val routes = if (allowed) repository.routes.collectAsStateWithLifecycle().value else emptyList()
    var scan by remember { mutableIntStateOf(0) }
    var timedOut by remember { mutableStateOf(false) }
    var sawPendingRoute by remember(pending) { mutableStateOf(false) }
    LaunchedEffect(allowed, scan, routes.isEmpty()) {
        timedOut = false
        if (allowed && routes.isEmpty()) {
            delay(CastSearchTimeoutMillis)
            timedOut = true
        }
    }
    LaunchedEffect(pending, routes) {
        if (!allowed || pending == null) return@LaunchedEffect
        val route = routes.firstOrNull { it.id == pending }
        when {
            route?.connectionState == CastConnectionState.Connected -> onRouteConnected()
            route != null -> sawPendingRoute = true
            sawPendingRoute -> onRouteLost()
        }
    }
    val discovery = when {
        !allowed -> DiscoveryState.PermissionRequired
        routes.isNotEmpty() -> DiscoveryState.Devices
        timedOut -> DiscoveryState.Empty
        else -> DiscoveryState.Searching
    }
    val colors = LocalCinePalette.current.surfaces
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.primaryText,
        shape = CineSpace.hero,
        dragHandle = {
            Box(Modifier.padding(vertical = CineSpace.gutter).size(32.dp, 4.dp)
                .background(colors.tertiaryText, CineSpace.pill))
        },
    ) {
        Box(Modifier.fillMaxWidth()) {
            CastPickerContent(media, routes, discovery, canCast, casting, pending, onPhone, onSelect,
                onSearchAgain = {
                    timedOut = false
                    scan++
                    repository.searchAgain()
                },
                onPermission = { requestPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK) })
            CastSnackbar(snackbar, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
internal fun CastSnackbar(state: SnackbarHostState, modifier: Modifier = Modifier) {
    val colors = LocalCinePalette.current.surfaces
    SnackbarHost(state, modifier.padding(horizontal = CineSpace.margin)) { data ->
        Snackbar(shape = CineSpace.card, containerColor = colors.elevated, contentColor = colors.primaryText) {
            Text(data.visuals.message, CineType.body, colors.primaryText)
        }
    }
}

@Composable
internal fun CastPickerContent(
    media: CastPickerMedia,
    routes: List<CastRoute>,
    discovery: DiscoveryState,
    canCast: Boolean,
    casting: Boolean,
    pending: String?,
    onPhone: () -> Unit,
    onSelect: (String) -> Unit,
    onSearchAgain: () -> Unit,
    onPermission: () -> Unit,
) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val motion = LocalCineMotion.current
    val animateEntrance = motion.enabled && !LocalInspectionMode.current
    val revealed = remember { mutableSetOf<String>() }
    val connecting = pending != null || routes.any { it.connectionState == CastConnectionState.Connecting }
    val connected = casting || routes.any { it.isSelected && it.connectionState == CastConnectionState.Connected }
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = CineSpace.margin, end = CineSpace.margin, bottom = CineSpace.large),
        verticalArrangement = Arrangement.spacedBy(CineSpace.small),
    ) {
        item("header") {
            Column(Modifier.padding(bottom = CineSpace.small), verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                Text("Phát lên tivi", CineType.headline, colors.primaryText)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                    Artwork(media.poster, Modifier.size(40.dp, 60.dp).clip(CineSpace.tab), remote = media.posterUrl,
                        fallbackRemote = media.fallbackUrl, crossfade = true)
                    Column {
                        Text(media.title, CineType.title, colors.primaryText, lines = 2, localize = false)
                        media.episode?.let { Text(it, CineType.bodySmall, colors.secondaryText, lines = 2) }
                    }
                }
            }
        }
        item("phone") {
            CastRouteCard(R.drawable.ic_cast_phone, localizedUi("Điện thoại này"), null,
                selected = !connected && !connecting, connecting = false, enabled = true, onClick = onPhone)
        }
        if (!canCast) {
            item("unsupported") { Text("Không thể phát tập này trên TV", CineType.body, colors.secondaryText) }
        }
        itemsIndexed(routes, key = { _, route -> "cast:${route.id}" }) { index, route ->
            val routeConnecting = route.connectionState == CastConnectionState.Connecting ||
                (route.id == pending && route.connectionState != CastConnectionState.Connected)
            val routeConnected = !routeConnecting && (route.connectionState == CastConnectionState.Connected ||
                (casting && route.isSelected))
            val state = localizedUi(when {
                routeConnecting -> "Đang kết nối…"
                routeConnected -> "Đang phát trên TV"
                else -> "Sẵn sàng"
            })
            val visible = remember(route.id, animateEntrance) { MutableTransitionState(!animateEntrance || route.id in revealed) }
            LaunchedEffect(visible) { visible.targetState = true }
            LaunchedEffect(visible.currentState) { if (visible.currentState) revealed.add(route.id) }
            val stagger = index.coerceAtMost(4) * MotionTime.ListStagger
            AnimatedVisibility(visible,
                modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = motion.tweenSpec(MotionTime.Fast),
                    placementSpec = motion.settle()),
                enter = fadeIn(motion.tweenSpec(MotionTime.ListEntrance, stagger)) +
                    slideInVertically(motion.tweenSpec(MotionTime.ListEntrance, stagger)) { it / 3 },
            ) {
                CastRouteCard(R.drawable.ic_cast_tv, route.name, state, route.isSelected || routeConnecting,
                    routeConnecting, canCast && !connecting && !routeConnected, onClick = { onSelect(route.id) })
            }
        }
        if (discovery != DiscoveryState.Devices) {
            item("discovery") {
                Column(Modifier.padding(vertical = CineSpace.small), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    when (discovery) {
                        DiscoveryState.PermissionRequired -> {
                            Text("Cho phép truy cập mạng cục bộ để tìm TV.", CineType.body, colors.secondaryText)
                            Button("Cho phép truy cập", onPermission, filled = false)
                        }
                        DiscoveryState.Searching -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter),
                        ) {
                            CineSkeleton(Modifier.size(26.dp, CineSpace.small).clip(CineSpace.pill))
                            Text("Đang tìm TV…", CineType.body, colors.secondaryText)
                        }
                        DiscoveryState.Empty -> {
                            Text("Không tìm thấy TV", CineType.title, colors.primaryText)
                            Text("Kết nối điện thoại và TV vào cùng mạng Wi-Fi.", CineType.body, colors.secondaryText)
                            Button("Tìm lại", onSearchAgain, filled = false)
                        }
                        DiscoveryState.Devices -> Unit
                    }
                }
            }
        }
        if (connected) item("disconnect") {
            Button("Ngắt kết nối", onPhone, Modifier.fillMaxWidth(), filled = false)
        }
    }
}

@Composable
private fun CastRouteCard(
    @DrawableRes icon: Int,
    name: String,
    state: String?,
    selected: Boolean,
    connecting: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalCinePalette.current
    val colors = palette.surfaces
    val border = if (selected) Modifier.border(CineSpace.line, palette.accent, CineSpace.card) else Modifier
    Row(Modifier.fillMaxWidth().heightIn(min = CineSpace.touch)
        .background(colors.elevated, CineSpace.card).then(border)
        .semantics { this.selected = selected }
        .action(CineSpace.card, enabled = enabled, role = Role.Button, onClick = onClick)
        .padding(horizontal = CineSpace.gutter, vertical = CineSpace.small),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter),
    ) {
        CineHubIcons.Glyph(icon, if (selected) palette.accent else colors.secondaryText)
        Column(Modifier.weight(1f)) {
            Text(name, CineType.body, colors.primaryText, lines = 2, localize = false)
            state?.let { Text(it, CineType.labelSmall, colors.secondaryText, localize = false) }
        }
        if (connecting) CastProgress()
    }
}

@Composable
private fun CastProgress() {
    val color = LocalCinePalette.current.accent
    if (LocalCineMotion.current.enabled) {
        CircularProgressIndicator(Modifier.size(CineHubIcons.ExtraSmall), color = color, strokeWidth = 2.dp)
    } else {
        Box(Modifier.size(CineSpace.small).background(color, CineSpace.pill))
    }
}

