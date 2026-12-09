package com.example.cinehub.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

@Composable
internal fun PlayerScreen(state: PrototypeState, onMinimize: () -> Unit, onClose: () -> Unit) {
    val item = state.active ?: return
    CineTheme(state.look.copy(mode = Mode.Dark, accent = Accent.Copper)) {
        PlayerControls(state, item, onMinimize, onClose)
    }
}

@Composable
private fun PlayerControls(state: PrototypeState, item: Viewing, onMinimize: () -> Unit, onClose: () -> Unit) {
    var locked by rememberSaveable { mutableStateOf(false) }
    var option by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled = locked && option.isEmpty()) { locked = false }
    val duration = state.duration()
    val display = if (state.trailer) "Trailer mô phỏng" else if (item.film.episodes > 1) "Mô phỏng · Tập ${item.episode}" else "Trình phát mô phỏng"
    Box(Modifier.fillMaxSize().background(Color(0xFF120F18))) {
        Backdrop(item.film, Modifier.matchParentSize().artMorph("player-${item.film.id}"), forceDark = true)
        Box(Modifier.matchParentSize().background(Color(0x920F0D16)))
        if (locked) {
            CinePanel(Modifier.align(Alignment.CenterEnd).padding(Space.lg), shape = Cuts.control, color = Color(0xD91A1622)) {
                CineIconButton(R.drawable.ic_unlock, "Mở khóa điều khiển") { locked = false }
            }
        } else {
            Column(Modifier.fillMaxSize().displayCutoutPadding().padding(horizontal = 18.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CineIconButton(R.drawable.ic_minus, "Thu nhỏ trình phát", onClick = onMinimize)
                    Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        CineText(item.film.title, style = CineType.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        CineText(display, color = LocalCineColors.current.onSurfaceVariant, style = CineType.labelMedium)
                    }
                    CineIconButton(R.drawable.ic_lock, "Khóa điều khiển") { locked = true }
                    CineIconButton(R.drawable.ic_close, "Đóng trình phát", onClick = onClose)
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        CineIconButton(R.drawable.ic_rewind, "Lùi 10 giây") { state.seek(item.position - 10f) }
                        CineButton(if (state.playing) "Tạm dừng" else "Phát", icon = if (state.playing) R.drawable.ic_pause else R.drawable.ic_play,
                            shape = CircleShape, onClick = state::togglePlay)
                        CineIconButton(R.drawable.ic_forward, "Tiến 10 giây") { state.seek(item.position + 10f) }
                    }
                }
                CineSlider("Tiến trình phát", item.position.coerceIn(0f, duration.toFloat()), state::seek,
                    range = 0f..duration.toFloat())
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CineText("${clockLabel(item.position.toInt())} / ${clockLabel(duration)}",
                        Modifier.weight(1f), style = CineType.labelMedium)
                    if (!state.trailer && item.film.episodes > 1) CineButton("Tập", variant = CineButtonStyle.Plain) { option = "Tập" }
                    CineButton(state.quality, variant = CineButtonStyle.Plain) { option = "Chất lượng" }
                    CineButton(speedLabel(state.speed), variant = CineButtonStyle.Plain) { option = "Tốc độ" }
                    CineIconButton(R.drawable.ic_settings, "Tùy chọn phát") { option = "Tùy chọn phát" }
                }
            }
        }
    }
    if (option.isNotEmpty()) {
        val current = option
        val parent = "Tùy chọn phát"
        val nested = current != parent
        val canChooseEpisode = !state.trailer && item.film.episodes > 1
        val options = if (canChooseEpisode) listOf("Tập", "Chất lượng", "Tốc độ") else listOf("Chất lượng", "Tốc độ")
        val childDismiss: () -> Unit = { option = parent }
        if (!nested || current in options) {
            CineSheet(parent, { option = "" }) {
                options.forEach { title ->
                    CineChoiceRow(title, false) { option = title }
                }
            }
        }
        if (nested && current in options) CineSheet(current, childDismiss) {
            LazyColumn(Modifier.heightIn(max = 200.dp)) {
                when (current) {
                    "Tập" -> items(item.film.episodes) { index ->
                        CineChoiceRow("Tập ${index + 1}", index + 1 == item.episode) {
                            state.selectEpisode(index + 1)
                            option = ""
                        }
                    }
                    "Chất lượng" -> items(playbackQualities) { quality ->
                        CineChoiceRow(quality, state.quality == quality) { state.quality = quality; option = "" }
                    }
                    else -> items(listOf(.5f, .75f, 1f, 1.25f, 1.5f, 2f)) { speed ->
                        CineChoiceRow(speedLabel(speed), state.speed == speed) { state.speed = speed; option = "" }
                    }
                }
            }
        }
    }
}

internal val playbackQualities = listOf("Tự động", "1080p", "720p", "480p")
private fun speedLabel(speed: Float) = "${speed.toString().removeSuffix(".0").replace('.', ',')}×"
private fun clockLabel(total: Int): String {
    val hours = total / 3600
    val minutes = (total / 60 % 60).toString().padStart(2, '0')
    val seconds = (total % 60).toString().padStart(2, '0')
    return if (hours == 0) "$minutes:$seconds" else "$hours:$minutes:$seconds"
}

@Composable
internal fun MiniPlayer(item: Viewing, playing: Boolean, toggle: () -> Unit, close: () -> Unit, expand: () -> Unit) {
    CinePanel(Modifier.fillMaxWidth().artMorph("player-${item.film.id}"), color = Color.Transparent) {
        Row(Modifier.fillMaxWidth().cineChromeBackground().padding(start = 7.dp, end = 3.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).cinePress(expand, label = "Mở trình phát")
                .padding(end = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Art(item.film.poster, Modifier.size(42.dp).clip(CircleShape))
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    CineText(item.film.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = CineType.titleSmall)
                    CineText("Mô phỏng", style = CineType.labelMedium, color = LocalCineColors.current.onSurfaceVariant)
                }
            }
            CineIconButton(if (playing) R.drawable.ic_pause else R.drawable.ic_play, if (playing) "Tạm dừng" else "Phát", onClick = toggle)
            CineIconButton(R.drawable.ic_close, "Đóng trình phát thu nhỏ", onClick = close)
        }
    }
}
