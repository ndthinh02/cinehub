package com.example.cinehub.stitch

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.cinehub.R
import kotlin.math.cos
import kotlin.math.sin

internal enum class MovieMenuArea { Browse, History, Resume }

internal data class MovieTarget(
    val title: Title, val origin: String? = null, val episode: Int? = null, val area: MovieMenuArea = MovieMenuArea.Browse,
)

internal data class MovieMenuRequest(val target: MovieTarget, val bounds: Rect)

internal val LocalMovieMenu = staticCompositionLocalOf<((MovieMenuRequest) -> Unit)?> { null }
internal val LocalFavoriteOrigin = staticCompositionLocalOf<((Offset) -> Unit)?> { null }

@Composable
internal fun movieItemInteraction(
    target: MovieTarget, interaction: MutableInteractionSource = remember { MutableInteractionSource() }, open: () -> Unit,
): Modifier {
    val show = LocalMovieMenu.current
    val bounds = remember(target.title.id) { mutableStateOf(Rect.Zero) }
    val feedback = rememberCineFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
    val openMenu: (() -> Unit)? = show?.let { request -> { feedback(); request(MovieMenuRequest(target, bounds.value)) } }
    val hovered = interaction.collectIsHoveredAsState()
    val hoverTint = LocalCinePalette.current.accent.copy(alpha = .12f)
    var modifier = Modifier.onGloballyPositioned { bounds.value = it.boundsInWindow() }
        .drawWithContent {
            drawContent()
            if (hovered.value) drawRoundRect(hoverTint, cornerRadius = CornerRadius(12.dp.toPx()))
        }
    if (openMenu != null) modifier = modifier.semantics {
        this[androidx.compose.ui.semantics.SemanticsActions.CustomActions] =
            listOf(CustomAccessibilityAction("Tùy chọn phim") { openMenu(); true })
    }
    return modifier.combinedClickable(
        interactionSource = interaction,
        indication = androidx.compose.foundation.LocalIndication.current,
        role = Role.Button,
        onClickLabel = "Mở phim",
        onLongClickLabel = "Tùy chọn phim",
        hapticFeedbackEnabled = false,
        onLongClick = openMenu,
        onClick = open,
    )
}

@Composable
internal fun FavoriteAnchor(content: @Composable (Modifier, () -> Unit) -> Unit) {
    val capture = LocalFavoriteOrigin.current
    var center by remember { mutableStateOf(Offset.Unspecified) }
    content(Modifier.onGloballyPositioned { center = it.boundsInWindow().center }) {
        if (center != Offset.Unspecified) capture?.invoke(center)
    }
}

internal data class FavoriteBurst(val center: Offset, val serial: Int)

@Composable
internal fun MovieInteractionHost(
    saved: List<String>, watchlist: List<String>, burst: FavoriteBurst?,
    play: (MovieTarget) -> Unit, open: (MovieTarget) -> Unit, toggleFavorite: (Title, Offset?) -> Unit,
    toggleWatchlist: (Title) -> Unit, clearHistory: (String) -> Unit, hideResume: (String) -> Unit,
    content: @Composable () -> Unit,
) {
    val motion = LocalCineMotion.current
    val preferences = LocalAppearance.current.motionOptions
    val context = LocalContext.current
    val palette = LocalCinePalette.current
    var visible by remember { mutableStateOf(false) }
    var request by remember { mutableStateOf<MovieMenuRequest?>(null) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val show: (MovieMenuRequest) -> Unit = {
        request = it
        visible = true
    }
    fun dismiss() { visible = false }
    Box(Modifier.fillMaxSize().onGloballyPositioned { rootOrigin = it.positionInWindow() }) {
        CompositionLocalProvider(LocalMovieMenu provides show, content = content)
        request?.let { menu ->
            Sheet("Tùy chọn phim", ::dismiss, visible, animate = preferences.contextMenu) {
                val title = menu.target.title
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    Row(Modifier.fillMaxWidth().padding(bottom = CineSpace.small), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                        Artwork(title.poster, Modifier.width(56.dp).aspectRatio(2f / 3).clip(CineSpace.tab), title.posterUrl)
                        MovieTitleText(title, modifier = Modifier.weight(1f))
                        IconAction(R.drawable.ic_close, "Đóng tùy chọn", ::dismiss)
                    }
                    MovieMenuEntry("Xem phim", R.drawable.ic_play) { dismiss(); play(menu.target) }
                    MovieMenuEntry("Xem chi tiết", R.drawable.ic_arrow) { dismiss(); open(menu.target) }
                    MovieMenuEntry(if (title.id in saved) "Bỏ yêu thích" else "Thêm yêu thích",
                        CineHubIcons.selected(R.drawable.ic_heart, title.id in saved)) {
                        dismiss(); toggleFavorite(title, menu.bounds.center)
                    }
                    MovieMenuEntry(if (title.id in watchlist) "Bỏ khỏi danh sách xem" else "Thêm vào danh sách xem",
                        CineHubIcons.selected(R.drawable.ic_follow, title.id in watchlist)) {
                        dismiss(); toggleWatchlist(title)
                    }
                    MovieMenuEntry("Chia sẻ phim", R.drawable.ic_share) {
                        dismiss()
                        val message = listOf(title.name, title.metadata).filter(String::isNotBlank).joinToString("\n")
                        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message)
                        context.startActivity(Intent.createChooser(intent, "Chia sẻ phim"))
                    }
                    if (menu.target.area == MovieMenuArea.History) MovieMenuEntry("Xóa khỏi lịch sử", R.drawable.ic_trash) {
                        dismiss(); clearHistory(title.id)
                    }
                    if (menu.target.area == MovieMenuArea.Resume) MovieMenuEntry("Bỏ khỏi xem tiếp", R.drawable.ic_close) {
                        dismiss(); hideResume(title.id)
                    }
                }
            }
        }
        if (motion.enabled && preferences.favorite) FavoriteHeart(burst, rootOrigin, palette.accent, preferences.preset == MotionPreset.Full)
    }
}

@Composable
private fun MovieMenuEntry(label: String, icon: Int, open: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = CineSpace.touch).action(onClick = open)
        .padding(horizontal = CineSpace.small), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
        CineHubIcons.Glyph(icon, LocalCinePalette.current.accent, size = CineHubIcons.Small)
        Text(label, CineType.body.copy(fontWeight = FontWeight.Medium))
    }
}
@Composable
private fun FavoriteHeart(burst: FavoriteBurst?, rootOrigin: Offset, tint: Color, full: Boolean) {
    val motion = LocalCineMotion.current
    val progress = remember { Animatable(1f) }
    LaunchedEffect(burst) {
        if (burst != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, motion.favoriteBurst())
        }
    }
    if (burst == null) return
    val heart = painterResource(R.drawable.ic_heart_filled)
    val heartTint = remember(tint) { ColorFilter.tint(tint) }
    Canvas(Modifier.fillMaxSize()) {
        val time = progress.value
        if (time >= 1f) return@Canvas
        val t = scrollPhase(time, 0f, .68f)
        val start = burst.center - rootOrigin
        val middle = Offset(size.width * .46f, minOf(start.y, size.height * .31f))
        val end = Offset(size.width / 2, size.height * .42f)
        val location = start * ((1 - t) * (1 - t)) + middle * (2 * (1 - t) * t) + end * (t * t)
        val opacity = 1f - scrollPhase(time, .66f, 1f)
        val radius = 16.dp.toPx()
        val bounce = sin((time * 13).toDouble()).toFloat() * .1f * (1f - time)
        drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = opacity * .31f), Color.Transparent), location, radius * 3f),
            radius = radius * 3f, center = location)
        translate(location.x, location.y) {
            rotate(-14f * (1f - t), Offset.Zero) {
                val diameter = CineHubIcons.ExtraLarge.toPx() * (.63f + t * 1.42f + bounce)
                translate(-diameter / 2, -diameter / 2) {
                    with(heart) { draw(Size(diameter, diameter), alpha = opacity, colorFilter = heartTint) }
                }
            }
        }
        val scatter = scrollPhase(time, .45f, 1f)
        if (scatter > 0f) repeat(if (full) 10 else 6) { index ->
            val angle = index * Math.PI * 2 / (if (full) 10 else 6)
            val dot = Offset(cos(angle).toFloat(), sin(angle).toFloat()) * radius * (1.2f + scatter * 3f)
            drawCircle(tint.copy(alpha = opacity * .72f), radius * (.15f - .08f * scatter), location + dot)
        }
    }
}
