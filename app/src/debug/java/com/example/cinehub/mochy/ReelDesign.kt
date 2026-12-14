package com.example.cinehub.mochy

import com.example.cinehub.stitch.CineHubIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

internal val Panel = RoundedCornerShape(17.dp)
internal val ArtworkShape = RoundedCornerShape(10.dp)
internal val Gutter = 18.dp
internal val LocalMember = compositionLocalOf { "Khách CineHub" }
internal val LocalFilmSheet = compositionLocalOf<String?> { null }

internal object ReelType {
    val heading = CineType.titleLarge.copy(fontSize = 29.sp, lineHeight = 35.sp, letterSpacing = (-.7).sp)
    val section = CineType.titleMedium.copy(fontSize = 17.sp, lineHeight = 23.sp, letterSpacing = (-.3).sp)
    val cell = CineType.titleSmall.copy(fontSize = 13.sp, lineHeight = 18.sp)
    val note = CineType.bodyMedium.copy(fontSize = 12.sp, lineHeight = 17.sp)
    val fine = CineType.labelMedium
}

@Composable
internal fun ReelTheme(look: Look, color: Color, content: @Composable () -> Unit) {
    CineTheme(look.copy(mode = Mode.Dark, accent = Accent.Mint)) {
        val base = LocalCineColors.current
        val accent by animateColorAsState(
            if (look.adaptive) color else Color(0xFFE1E5E8),
            LocalCineMotion.current.ease(420), label = "Màu theo ảnh phim",
        )
        val colors = base.copy(
            primary = accent, onPrimary = Color(0xFF101416),
            background = Color(0xFF0A0A0A), surface = Color(0xFF1B1B1B),
            surfaceContainer = Color(0xFF232323), surfaceContainerHigh = Color(0xFF313131),
            primaryContainer = Color(0xFF34383A), outlineVariant = Color(0xFF454545),
            onBackground = Color(0xFFF4F4F3), onSurface = Color(0xFFF4F4F3),
            onSurfaceVariant = Color(0xFFB0B0AE),
        )
        CompositionLocalProvider(LocalCineColors provides colors, LocalCineInk provides colors.onBackground, content = content)
    }
}

@Composable
internal fun Modifier.reelPress(label: String? = null, haptic: Boolean = false, role: Role = Role.Button, action: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val motion = LocalCineMotion.current
    val scale by animateFloatAsState(if (pressed && !motion.reduced) .96f else 1f, motion.settle(), label = "Spring khi chạm")
    val feedback = LocalHapticFeedback.current
    val enableHaptics = LocalLook.current.haptic
    return clickable(source, indication = null, onClickLabel = label, role = role) {
        if (haptic && enableHaptics) feedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }.graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (pressed) .84f else 1f }
}

@Composable
internal fun ReelIcon(icon: Int, label: String, action: () -> Unit) {
    Box(Modifier.size(CineHubIcons.Touch).reelPress(label, action = action), contentAlignment = Alignment.Center) {
        CineIcon(icon, description = label)
    }
}

@Composable
internal fun ReelTitle(text: String, profile: (() -> Unit)? = null, back: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 53.dp), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) ReelIcon(R.drawable.ic_back, "Quay lại", back)
        CineText(text, Modifier.weight(1f).semantics { heading() }, style = ReelType.heading)
        if (profile != null) Box(Modifier.size(CineHubIcons.Touch).reelPress("Mở hồ sơ", action = profile), contentAlignment = Alignment.Center) {
            MemberAvatar(31)
        }
    }
}

@Composable
internal fun MemberAvatar(size: Int, light: Boolean = false) {
    val accent = LocalCineColors.current.primary
    Box(Modifier.size(size.dp).clip(CircleShape).background(
        Brush.linearGradient(listOf(if (light) Color(0xFF515C62) else accent, Color(0xFF738189)))
    ), contentAlignment = Alignment.Center) {
        CineText(LocalMember.current.trim().take(2).uppercase(), style = CineType.labelSmall.copy(fontSize = (size * .32).sp),
            color = if (light) Color.White else Color(0xFF151A1D))
    }
}

@Composable
internal fun ReelField(value: String, change: (String) -> Unit, hint: String, submit: () -> Unit = {}) {
    val colors = LocalCineColors.current
    BasicTextField(value, change, Modifier.fillMaxWidth(), singleLine = true,
        textStyle = ReelType.note.copy(color = colors.onSurface), cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
        decorationBox = { input ->
            Row(Modifier.fillMaxWidth().heightIn(min = 45.dp).clip(CircleShape).background(colors.surface).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CineIcon(R.drawable.ic_search, tint = colors.onSurfaceVariant)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) CineText(hint, style = ReelType.note, color = colors.onSurfaceVariant)
                    input()
                }
                if (value.isNotEmpty()) ReelIcon(R.drawable.ic_close, "Xóa nội dung") { change("") }
            }
        })
}

@Composable
internal fun ReelAction(text: String, strong: Boolean = false, action: () -> Unit) {
    val colors = LocalCineColors.current
    Box(Modifier.heightIn(min = 44.dp).reelPress(text, haptic = strong, action = action).clip(RoundedCornerShape(13.dp))
        .background(if (strong) colors.primary else colors.surfaceContainerHigh).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center) {
        CineText(text, style = ReelType.cell, color = if (strong) colors.onPrimary else colors.onSurface)
    }
}

@Composable
internal fun ReelRow(title: String, description: String? = null, icon: Int, action: () -> Unit) {
    val colors = LocalCineColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 53.dp).reelPress(title, action = action).clip(Panel)
        .background(colors.surface).padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Box(Modifier.size(33.dp).clip(CircleShape).background(colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            CineIcon(icon)
        }
        Column(Modifier.weight(1f)) {
            CineText(title, style = ReelType.cell)
            if (description != null) CineText(description, style = ReelType.fine, color = colors.onSurfaceVariant)
        }
        CineIcon(R.drawable.ic_arrow, tint = colors.onSurfaceVariant)
    }
}

@Composable
internal fun Poster(film: Film, key: String, modifier: Modifier = Modifier) {
    // Keep its layout slot occupied when the matched artwork moves into the sheet.
    Box(modifier) {
        androidx.compose.animation.AnimatedVisibility(visible = LocalFilmSheet.current != key) {
            Art(movieArt(film), Modifier.fillMaxSize().artMorph(key).clip(ArtworkShape), film.title)
        }
    }
}

internal fun movieArt(film: Film) = if (film.id == "nosferatu") R.drawable.v3_nosferatu_frame else film.poster

@Composable
internal fun FilmLine(film: Film, key: String, subtitle: String = "${film.genre} · ${film.year}", action: () -> Unit) {
    val colors = LocalCineColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 63.dp).reelPress(film.title, action = action)
        .clip(ArtworkShape).background(colors.surface).padding(6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Poster(film, key, Modifier.size(39.dp, 52.dp))
        Column(Modifier.weight(1f)) {
            CineText(film.title, style = ReelType.cell, maxLines = 1, overflow = TextOverflow.Ellipsis)
            CineText(subtitle, style = ReelType.fine, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        CineIcon(R.drawable.ic_arrow, tint = colors.onSurfaceVariant)
        Spacer(Modifier.width(3.dp))
    }
}

internal enum class ReelTab(val label: String, val icon: Int) {
    Home("Trang chủ", R.drawable.ic_home), Search("Tìm kiếm", R.drawable.ic_search),
    Library("Thư viện", R.drawable.ic_library), Profile("Hồ sơ", R.drawable.ic_film);
}

@Composable
internal fun ReelNav(tab: ReelTab, profileSettings: Boolean, backdrop: CineGlassBackdrop?, onTab: (ReelTab) -> Unit) {
    val colors = LocalCineColors.current
    val strength = LocalLook.current.blur
    var position by remember { mutableStateOf(Offset.Zero) }
    val chrome = if (backdrop == null) Color(0xFF202020) else Color(0xC9222222)
    val shift by animateDpAsState((tab.ordinal * 59 + 2).dp, LocalCineMotion.current.settle(), label = "Chỉ báo điều hướng")
    Box(Modifier.clip(CircleShape).onGloballyPositioned { position = it.positionInRoot() }) {
        if (backdrop != null) Box(with(backdrop) { Modifier.matchParentSize().blur((6f + 17f * strength).dp).sample { position } })
        Box(Modifier.background(chrome).padding(4.dp)) {
            Box(Modifier.offset(x = shift).size(55.dp, 43.dp).clip(CircleShape)
                .background(colors.primary.copy(alpha = .16f)))
            Row {
                ReelTab.entries.forEach { item ->
                    val selected = tab == item
                    Box(Modifier.size(59.dp, 43.dp).semantics { this.selected = selected }.reelPress(item.label, haptic = true, role = Role.Tab) { onTab(item) },
                        contentAlignment = Alignment.Center) {
                        CineIcon(if (selected && profileSettings) R.drawable.ic_settings else item.icon, item.label,
                            if (selected) colors.primary else colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
