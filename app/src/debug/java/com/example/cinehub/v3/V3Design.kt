package com.example.cinehub.v3

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cinehub.Film
import com.example.cinehub.Look
import com.example.cinehub.Mode
import com.example.cinehub.R
import com.example.cinehub.Viewing
import com.example.cinehub.ui.design.*

internal typealias OpenV3Film = (Film, String) -> Unit
internal val Gutter = 22.dp
internal val V3PosterShape = RoundedCornerShape(7.dp)
internal val V3Ink = Color(0xFF0B0C0E)
internal val V3Solid = Color(0xFF16171A)
internal val V3Line = Color(0xFF303136)

internal object V3Type {
    val immersive = CineType.titleLarge.copy(fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-.9).sp)
    val glass = CineType.titleLarge.copy(fontSize = 27.sp, lineHeight = 33.sp, letterSpacing = (-.44).sp)
    val index = CineType.bodyMedium.copy(fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-.72).sp)
    val section = CineType.titleMedium.copy(fontSize = 17.sp, lineHeight = 24.sp, letterSpacing = (-.16).sp)
    val meta = CineType.bodyMedium.copy(fontSize = 12.sp, lineHeight = 18.sp)
    val emphasis = CineType.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun V3Theme(look: Look, mode: Concept, film: Film, content: @Composable () -> Unit) {
    CineTheme(look.copy(mode = Mode.Dark)) {
        val base = LocalCineColors.current
        val motion = LocalCineMotion.current
        val accent by animateColorAsState(
            if (!look.adaptive) Color(0xFFC4D4E4) else when (film.id) {
                "general" -> Color(0xFFC5D9EC)
                "metropolis" -> Color(0xFFC6CCEA)
                "sintel" -> Color(0xFFB0DACD)
                "vampires" -> Color(0xFFD4C4ED)
                "bunny" -> Color(0xFFD6DDB0)
                else -> Color(film.tint)
            },
            motion.ease(410), label = "Màu từ tác phẩm",
        )
        val colors = base.copy(
            primary = accent, onPrimary = V3Ink, background = V3Ink, surface = V3Solid,
            surfaceContainer = Color(0xFF1C1D21), surfaceContainerHigh = Color(0xFF25262A),
            outlineVariant = V3Line, onBackground = Color(0xFFF4F3F0), onSurface = Color(0xFFF4F3F0),
            onSurfaceVariant = if (mode == Concept.C) Color(0xFFADAFB4) else Color(0xFFB7BBC1),
        )
        CompositionLocalProvider(LocalCineColors provides colors, LocalCineInk provides colors.onBackground, content = content)
    }
}

@Composable
internal fun Modifier.v3Press(
    shape: Shape = RectangleShape, label: String? = null, action: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val motion = LocalCineMotion.current
    val accent = LocalCineColors.current.primary
    val scale by animateFloatAsState(if (pressed && !motion.reduced) .973f else 1f, motion.settle(), label = "Phản hồi chạm")
    return clickable(source, indication = null, onClickLabel = label, role = Role.Button, onClick = action)
        .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (pressed) .87f else 1f }
        .clip(shape).then(if (focused) Modifier.border(1.dp, accent, shape) else Modifier)
}

@Composable
internal fun V3Action(label: String, @DrawableRes icon: Int? = null, strong: Boolean = false, click: () -> Unit) {
    val colors = LocalCineColors.current
    val ink = if (strong) colors.onPrimary else colors.onSurface
    val radius = RoundedCornerShape(if (strong) 7.dp else 6.dp)
    Row(Modifier.heightIn(min = 48.dp).v3Press(radius, action = click)
        .background(if (strong) colors.primary else Color.White.copy(alpha = .09f)).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon != null) CineIcon(icon, tint = ink)
        CineText(label, style = V3Type.emphasis, color = ink)
    }
}

@Composable
internal fun V3Icon(@DrawableRes icon: Int, label: String, action: () -> Unit) {
    Box(Modifier.size(48.dp).v3Press(RoundedCornerShape(8.dp), label, action), contentAlignment = Alignment.Center) {
        CineIcon(icon, description = label)
    }
}

@Composable
internal fun ResumeFilmStrip(item: Viewing, playing: Boolean, toggle: () -> Unit, close: () -> Unit, expand: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(V3Solid).padding(start = 8.dp, end = 3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).heightIn(min = 54.dp).v3Press(label = "Mở lại trình phát", action = expand),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            V3Still(item.film, Modifier.size(56.dp, 34.dp).clip(V3PosterShape))
            Column(Modifier.weight(1f)) {
                CineText(item.film.title, style = V3Type.emphasis, maxLines = 1, overflow = TextOverflow.Ellipsis)
                CineProgress(item.progress, Modifier.padding(top = 4.dp).fillMaxWidth())
            }
        }
        V3Icon(if (playing) R.drawable.ic_pause else R.drawable.ic_play, if (playing) "Tạm dừng" else "Phát", toggle)
        V3Icon(R.drawable.ic_close, "Đóng trình phát thu nhỏ", close)
    }
}

@Composable
internal fun Brand() {
    val accent = LocalCineColors.current.primary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Canvas(Modifier.size(27.dp, 24.dp)) {
            val x = size.width / 108
            val y = size.height / 108
            val frame = Path().apply {
                moveTo(11*x, 35*y); lineTo(36*x, 35*y); lineTo(45*x, 18*y); lineTo(97*x, 18*y)
                lineTo(97*x, 64*y); lineTo(69*x, 64*y); lineTo(59*x, 86*y); lineTo(11*x, 86*y); close()
            }
            drawPath(frame, accent, style = Stroke(width = 1.5.dp.toPx()))
            val beam = Path().apply {
                moveTo(32*x, 58*y); lineTo(72*x, 42*y); lineTo(72*x, 61*y); lineTo(32*x, 65*y); close()
            }
            drawPath(beam, accent)
        }
        CineText("CineHub", style = V3Type.section)
    }
}

@Composable
internal fun BrandBar(modifier: Modifier = Modifier, switch: () -> Unit, explore: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(start = Gutter, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { Brand() }
        if (explore != null) V3Icon(R.drawable.ic_search, "Tìm phim", explore)
        V3Icon(R.drawable.ic_shelf, "Đổi concept", switch)
    }
}

@Composable
internal fun V3Header(title: String, subtitle: String? = null, end: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(start = Gutter, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            CineText(title, Modifier.semantics { heading() }, style = V3Type.glass)
            if (subtitle != null) CineText(subtitle, style = V3Type.meta, color = LocalCineColors.current.onSurfaceVariant)
        }
        end()
    }
}

@Composable
internal fun V3Back(title: String? = null, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        V3Icon(R.drawable.ic_back, "Quay lại", back)
        if (title != null) CineText(title, style = V3Type.emphasis)
    }
}

@Composable
internal fun V3Still(film: Film, modifier: Modifier = Modifier) {
    val resource = when (film.id) {
        "general" -> R.drawable.v3_general_frame
        "metropolis" -> R.drawable.art_metropolis_backdrop
        "nosferatu" -> R.drawable.v3_nosferatu_frame
        else -> null
    }
    if (resource != null) Image(painterResource(resource), null, modifier, contentScale = ContentScale.Crop)
    else Box(modifier.background(V3Solid), contentAlignment = Alignment.Center) {
        Image(painterResource(film.poster), null, Modifier.fillMaxSize().padding(16.dp), contentScale = ContentScale.Fit)
    }
}

@Composable
internal fun V3Poster(film: Film, key: String?, modifier: Modifier = Modifier, click: (() -> Unit)? = null) {
    val shape = V3PosterShape
    val touch = if (click != null) Modifier.v3Press(shape, film.title, click) else Modifier.clip(shape)
    Box(modifier.artMorph(key).then(touch).background(V3Solid)) {
        val artwork = if (film.id == "nosferatu") R.drawable.v3_nosferatu_frame else film.poster
        Image(painterResource(artwork), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
    }
}

internal fun posterKey(source: String, film: Film) = "v3-$source-${film.id}"
internal fun Film.shortMeta() = "$year  ·  $genre"

@Composable
internal fun FilmLabel(film: Film, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        CineText(film.title, style = V3Type.emphasis, maxLines = 2, overflow = TextOverflow.Ellipsis)
        CineText(film.shortMeta(), style = V3Type.meta, color = LocalCineColors.current.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun V3BottomNav(concept: Concept, selected: String, backdrop: CineGlassBackdrop?, navigate: (String) -> Unit) {
    val colors = LocalCineColors.current
    val motion = LocalCineMotion.current
    val glass = concept == Concept.B
    val radius = RoundedCornerShape(if (glass) 17.dp else 0.dp)
    val selectedWidth = if (glass) 120.dp else 62.dp
    val tabs = listOf("home" to "Trang chủ", "explore" to "Khám phá")
    val indicator by animateDpAsState(if (selected == "home") 0.dp else selectedWidth, motion.settle(), label = "Chỉ báo điều hướng")
    val blur = LocalLook.current.blur
    var position by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxWidth().padding(horizontal = if (glass) 16.dp else 0.dp, vertical = if (glass) 8.dp else 0.dp),
        contentAlignment = Alignment.Center) {
        Box(
            Modifier.width(if (glass) 252.dp else 600.dp).clip(radius)
                .onGloballyPositioned { position = it.positionInRoot() }
                .then(if (glass) Modifier.border(1.dp, Color.White.copy(alpha = .12f), radius) else Modifier),
        ) {
            if (glass && backdrop != null) {
                Box(with(backdrop) { Modifier.matchParentSize().blur((10f + 16f * blur).dp).sample { position } })
            }
            Box(Modifier.fillMaxWidth().background(if (glass) V3Solid.copy(alpha = .78f) else V3Ink.copy(alpha = .98f)),
                contentAlignment = Alignment.Center) {
                if (!glass) Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(1.dp).background(V3Line))
                if (glass) {
                    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
                    Box(Modifier.align(Alignment.CenterStart).padding(start = 6.dp)
                        .graphicsLayer { translationX = indicator.toPx() * direction }
                        .size(width = 120.dp, height = 43.dp)
                        .background(colors.primary.copy(alpha = .17f), RoundedCornerShape(12.dp)))
                }
                Row(Modifier.selectableGroup().padding(horizontal = if (glass) 6.dp else 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (glass) 0.dp else 35.dp)) {
                    tabs.forEachIndexed { index, (key, title) ->
                        val active = selected == key
                        val color = if (active) colors.primary else colors.onSurfaceVariant
                        Row(Modifier.width(if (glass) 120.dp else 100.dp).height(52.dp)
                            .selectable(active, interactionSource = null, indication = null, role = Role.Tab) { navigate(key) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                            CineIcon(if (index == 0) R.drawable.ic_home else R.drawable.ic_compass, tint = color)
                            CineText(title, style = CineType.labelMedium, color = color)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun IndexNav(route: String, navigate: (String) -> Unit, switch: () -> Unit) {
    val colors = LocalCineColors.current
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        BrandBar(switch = switch)
        Row(Modifier.fillMaxWidth().padding(horizontal = Gutter).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            listOf("home" to "Trang chủ", "explore" to "Khám phá").forEach { (id, title) ->
                val selected = route == id
                Box(Modifier.height(48.dp).selectable(selected, interactionSource = null, indication = null, role = Role.Tab) { navigate(id) }) {
                    CineText(title, Modifier.align(Alignment.Center), style = V3Type.emphasis,
                        color = if (selected) colors.onSurface else colors.onSurfaceVariant)
                    if (selected) Box(Modifier.align(Alignment.BottomStart).width(24.dp).height(2.dp).background(colors.primary))
                }
            }
        }
    }
}

@Composable
internal fun Rule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(V3Line))
}

internal fun Modifier.v3TextShade(): Modifier = background(
    Brush.verticalGradient(0f to V3Ink.copy(alpha = .68f), .31f to Color.Transparent,
        .59f to V3Ink.copy(alpha = .46f), .83f to V3Ink.copy(alpha = .91f), 1f to V3Ink)
)

