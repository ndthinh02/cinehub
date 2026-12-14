package com.example.cinehub.ui.design

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.cinehub.R

@Composable
internal fun CineSearchField(value: String, onChange: (String) -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalCineColors.current
    val motion = LocalCineMotion.current
    var focused by remember { mutableStateOf(false) }
    val outline by animateColorAsState(if (focused) colors.primary else colors.outlineVariant, motion.ease(180), label = "Viền tìm kiếm")
    BasicTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        textStyle = CineType.bodyMedium.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        decorationBox = { input ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 54.dp)
                    .background(if (focused) colors.surfaceVariant else colors.surface, Cuts.control)
                    .border(1.dp, outline, Cuts.control)
                    .padding(start = Space.lg, end = if (value.isEmpty()) Space.lg else Space.xs),
                horizontalArrangement = Arrangement.spacedBy(Space.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CineIcon(R.drawable.ic_search, tint = colors.onSurfaceVariant)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) CineText("Tên phim, thể loại, quốc gia", color = colors.onSurfaceVariant)
                    input()
                }
                if (value.isNotEmpty()) CineIconButton(R.drawable.ic_close, "Xóa từ khóa") { onChange("") }
            }
        },
    )
}

@Composable
internal fun CineSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = LocalCineColors.current
    val motion = LocalCineMotion.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val thumb by animateFloatAsState(if (checked) 1f else 0f, motion.ease(170), label = "Vị trí công tắc")
    Box(
        Modifier.size(width = 56.dp, height = Space.touch)
            .semantics {
                contentDescription = label
                toggleableState = ToggleableState(checked)
            }
            .cinePress({ onChange(!checked) }, label = label, role = Role.Switch),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(width = 36.dp, height = 18.dp)) {
            val corners = CornerRadius(size.height / 2)
            drawRoundRect(if (checked) colors.primary else colors.surfaceVariant, cornerRadius = corners)
            if (!checked) {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = colors.outline, topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(corners.x - stroke / 2), style = Stroke(stroke),
                )
            }
            val fraction = if (rtl) 1f - thumb else thumb
            drawCircle(
                color = if (checked) colors.onPrimary else colors.onSurfaceVariant,
                radius = 6.dp.toPx(),
                center = Offset(corners.x + (size.width - size.height) * fraction, corners.y),
            )
        }
    }
}

@Composable
internal fun CineChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalCineColors.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = Space.touch)
            .semantics { this.selected = selected }
            .cinePress(onClick, role = Role.RadioButton).padding(horizontal = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CineText(label, Modifier.weight(1f), color = if (selected) colors.primary else colors.onSurface)
        if (selected) CineIcon(R.drawable.ic_check, tint = colors.primary)
    }
}

@Composable
internal fun CineSettingRow(@DrawableRes icon: Int, title: String, subtitle: String?, action: () -> Unit) {
    val colors = LocalCineColors.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.sm).heightIn(min = 62.dp)
            .cinePress(action).padding(horizontal = Space.md, vertical = Space.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.md),
    ) {
        Box(Modifier.size(38.dp).background(colors.surface, Cuts.control), contentAlignment = Alignment.Center) {
            CineIcon(icon, tint = colors.primary)
        }
        Column(Modifier.weight(1f)) {
            CineText(title, style = CineType.titleMedium)
            if (subtitle != null) CineText(subtitle, color = colors.onSurfaceVariant)
        }
        CineIcon(R.drawable.ic_arrow, tint = colors.onSurfaceVariant)
    }
}

