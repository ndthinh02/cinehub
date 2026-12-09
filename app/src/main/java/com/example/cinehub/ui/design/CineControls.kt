package com.example.cinehub.ui.design

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cinehub.R

@Composable
internal fun CineText(
    text: String, modifier: Modifier = Modifier, style: TextStyle = CineType.bodyMedium,
    color: Color = LocalCineInk.current, maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip, textAlign: TextAlign = TextAlign.Unspecified,
) {
    BasicText(text, modifier, style.copy(color = color, textAlign = textAlign), overflow = overflow, maxLines = maxLines)
}

@Composable
internal fun CineIcon(@DrawableRes icon: Int, description: String? = null, tint: Color = LocalCineInk.current) {
    Image(painterResource(icon), description, Modifier.size(21.dp), colorFilter = ColorFilter.tint(tint))
}

@Composable
internal fun Modifier.cinePress(
    onClick: () -> Unit,
    shape: Shape = Cuts.control,
    color: Color = Color.Transparent,
    edge: Color = Color.Transparent,
    contentColor: Color = LocalCineInk.current,
    label: String? = null,
    role: Role = Role.Button,
    enabled: Boolean = true,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val motion = LocalCineMotion.current
    val primary = LocalCineColors.current.primary
    val scale by animateFloatAsState(if (pressed && !motion.reduced) .97f else 1f, motion.ease(125), label = "Cine press")
    val fill by animateColorAsState(
        if (!pressed) color else if (color == Color.Transparent) contentColor.copy(alpha = .13f)
        else lerp(color, contentColor, .13f),
        motion.ease(125), label = "Cine press color",
    )
    val stroke = if (focused) primary else edge
    return this
        .clickable(interaction, indication = null, enabled = enabled, onClickLabel = label, role = role, onClick = onClick)
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clip(shape)
        .background(fill)
        .then(if (stroke == Color.Transparent) Modifier else Modifier.border(1.dp, stroke, shape))
}

internal enum class CineButtonStyle { Primary, Tonal, Outlined, Plain }

@Composable
internal fun CineButton(
    label: String, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null,
    variant: CineButtonStyle = CineButtonStyle.Primary, onImage: Boolean = false, enabled: Boolean = true,
    shape: Shape = Cuts.control,
    pressHaptic: Boolean = variant == CineButtonStyle.Primary || variant == CineButtonStyle.Tonal,
    onClick: () -> Unit,
) {
    val colors = LocalCineColors.current
    val ink = if (onImage) Color(0xFFFFF2E6) else colors.onSurface
    val fill = when (variant) {
        CineButtonStyle.Primary -> colors.primary
        CineButtonStyle.Tonal -> if (onImage) Color.White.copy(alpha = .14f) else colors.surfaceContainerHigh
        CineButtonStyle.Outlined -> if (onImage) Color(0x76171121) else Color.Transparent
        CineButtonStyle.Plain -> Color.Transparent
    }
    val contentColor = when {
        !enabled -> colors.onSurfaceVariant.copy(alpha = .58f)
        variant == CineButtonStyle.Primary -> colors.onPrimary
        variant == CineButtonStyle.Plain -> colors.primary
        else -> ink
    }
    val edge = if (variant != CineButtonStyle.Outlined) Color.Transparent
    else if (onImage) Color(0x83FFF2E6) else colors.outline
    val haptics = LocalHapticFeedback.current
    val haptic = LocalLook.current.haptic
    Row(
        modifier.heightIn(min = Space.touch).cinePress(
            shape = shape, color = fill, edge = edge, contentColor = contentColor, enabled = enabled,
            onClick = {
                if (haptic && pressHaptic) haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onClick()
            },
        ).padding(horizontal = Space.lg, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.sm, Alignment.CenterHorizontally),
    ) {
        if (icon != null) CineIcon(icon, tint = contentColor)
        CineText(label, style = CineType.labelLarge, color = contentColor)
    }
}

@Composable
internal fun CineIconButton(
    @DrawableRes icon: Int, label: String, tint: Color = LocalCineInk.current,
    surface: Color = Color.Transparent, onClick: () -> Unit,
) {
    Box(Modifier.size(Space.touch).cinePress(onClick, color = surface, contentColor = tint, label = label),
        contentAlignment = Alignment.Center) { CineIcon(icon, label, tint) }
}

@Composable
internal fun CineChip(
    label: String, selected: Boolean, @DrawableRes icon: Int? = null, role: Role = Role.Checkbox,
    @DrawableRes trailingIcon: Int? = null, swatch: Color? = null, onClick: () -> Unit,
) {
    val colors = LocalCineColors.current
    val ink = if (selected) colors.primary else colors.onSurfaceVariant
    val fill = if (selected) colors.primary.copy(alpha = .12f) else Color.Transparent
    val line = if (selected) colors.primary.copy(alpha = .30f) else colors.outlineVariant.copy(alpha = .8f)
    Row(
        Modifier.heightIn(min = 36.dp).semantics { this.selected = selected }
            .cinePress(onClick, shape = CircleShape, color = fill, edge = line, contentColor = ink, role = role)
            .padding(horizontal = Space.md, vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        if (icon != null) CineIcon(icon, tint = ink)
        if (swatch != null) Box(Modifier.size(12.dp).background(swatch, CircleShape))
        CineText(label, style = CineType.labelLarge, color = ink)
        if (trailingIcon != null) CineIcon(trailingIcon, tint = ink)
    }
}

@Composable
internal fun CineTopBar(
    title: String? = null, modifier: Modifier = Modifier, subtitle: String? = null,
    back: (() -> Unit)? = null, onImage: Boolean = false, trailing: @Composable RowScope.() -> Unit = {},
) {
    val colors = LocalCineColors.current
    Row(modifier.fillMaxWidth().padding(start = if (back == null) Space.edge else Space.sm,
        end = Space.md, top = Space.sm, bottom = Space.md), verticalAlignment = Alignment.CenterVertically) {
        if (back != null) {
            CineIconButton(R.drawable.ic_back, "Quay lại",
                tint = if (onImage) Color.White else colors.onBackground,
                surface = if (onImage) Color(0xD91A1622) else Color.Transparent, onClick = back)
        }
        Column(Modifier.weight(1f)) {
            if (title != null) CineText(title, style = CineType.headlineMedium)
            else if (back == null) CineWordmark()
            if (subtitle != null) CineText(subtitle, color = colors.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
internal fun CineWordmark(modifier: Modifier = Modifier) {
    val colors = LocalCineColors.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Space.sm), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).background(colors.primaryContainer, Cuts.control), contentAlignment = Alignment.Center) {
            CineIcon(R.drawable.ic_logo, tint = colors.primary)
        }
        CineText("CineHub", style = CineType.titleLarge)
    }
}

@Composable
internal fun CinePanel(
    modifier: Modifier = Modifier, shape: Shape = Cuts.panel,
    color: Color = LocalCineColors.current.surface, content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.clip(shape).background(color), content = content)
}

@Composable
internal fun CineEmpty(@DrawableRes icon: Int, title: String, description: String) {
    val colors = LocalCineColors.current
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = 54.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.sm)) {
        Box(Modifier.size(52.dp).background(colors.surfaceVariant, CircleShape), contentAlignment = Alignment.Center) {
            CineIcon(icon, tint = colors.primary)
        }
        CineText(title, style = CineType.titleLarge, textAlign = TextAlign.Center)
        CineText(description, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

