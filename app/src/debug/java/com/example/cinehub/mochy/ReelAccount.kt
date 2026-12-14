package com.example.cinehub.mochy

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*

internal class ReelData(private val prefs: SharedPreferences) {
    var name by mutableStateOf(prefs.getString("member", "Khách CineHub") ?: "Khách CineHub")
        private set
    var collection by mutableStateOf(prefs.getStringSet("collection", emptySet()).orEmpty().toSet())
        private set

    fun rename(value: String) {
        name = value.trim().take(28).ifBlank { "Khách CineHub" }
        prefs.edit().putString("member", name).apply()
    }

    fun toggle(film: Film) {
        collection = if (film.id in collection) collection - film.id else collection + film.id
        prefs.edit().putStringSet("collection", collection).apply()
    }
}

@Composable
internal fun ReelProfile(state: PrototypeState, edit: () -> Unit, settings: () -> Unit, about: () -> Unit, genre: () -> Unit) {
    val colors = LocalCineColors.current
    val watched = state.history.sumOf { it.position.toInt() } / 60
    val favGenre = MockCatalog.films.filter { it.id in state.favorites }.groupingBy { it.genre }.eachCount()
        .maxByOrNull { it.value }?.key
        ?: state.history.groupBy { it.film.genre }.maxByOrNull { (_, entries) -> entries.sumOf { it.position.toDouble() } }?.key
        ?: "Chưa có"
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            CineText("Hồ sơ", style = ReelType.heading)
            Muted("Chào lại, ${LocalMember.current}")
        }
        ReelIcon(R.drawable.ic_settings, "Mở cài đặt", settings)
    }
    Spacer(Modifier.height(2.dp))
    Column(Modifier.fillMaxWidth().heightIn(min = 163.dp).reelPress("Sửa thẻ thành viên", haptic = true, action = edit)
        .clip(Panel).background(Brush.linearGradient(listOf(Color(0xFFC9D4D8), Color(0xFF8D9EA9), Color(0xFFCFD7DB))))
        .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CineIcon(R.drawable.ic_film, tint = Color(0xFF172028))
            CineText("CINEHUB  /  THẺ THÀNH VIÊN", Modifier.weight(1f).padding(start = 6.dp),
                style = CineType.labelSmall.copy(letterSpacing = 1.sp), color = Color(0xFF25313A))
        }
        Spacer(Modifier.height(15.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            MemberAvatar(46, light = true)
            Column(Modifier.weight(1f)) {
                CineText(LocalMember.current, style = ReelType.section, color = Color(0xFF18242C), maxLines = 1, overflow = TextOverflow.Ellipsis)
                CineText("Hồ sơ trên thiết bị", style = ReelType.fine, color = Color(0xFF34444C))
            }
            CineText("CH  /  01", style = CineType.labelSmall, color = Color(0xFF25313A))
        }
    }
    Section("Thống kê xem")
    Row(Modifier.fillMaxWidth().clip(Panel).background(colors.surface).padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            CineText("${watched / 60}g ${watched % 60}p", style = ReelType.heading)
            Muted("Tổng thời gian xem")
        }
        Column(Modifier.weight(1f)) {
            CineText(state.history.count { it.progress >= .99f }.toString(), style = ReelType.heading)
            Muted("Phim hoàn thành")
        }
    }
    ReelRow("Thể loại yêu thích", favGenre, R.drawable.ic_heart, genre)
    Section("CineHub")
    ReelRow("Thông tin ứng dụng", "Bản thử nghiệm trên thiết bị", R.drawable.ic_info, about)
    ReelRow("Cài đặt", "Trình phát, giao diện và dữ liệu", R.drawable.ic_settings, settings)
}

internal enum class Setting(val label: String, val note: String, val icon: Int) {
    Playback("Trình phát", "Chất lượng video mặc định", R.drawable.ic_play),
    Appearance("Giao diện", "Màu theo poster và độ mờ", R.drawable.ic_palette),
    Personal("Tùy chỉnh", "Thẻ thành viên và phản hồi chạm", R.drawable.ic_filter),
    Motion("Chuyển động", "Tốc độ và giảm chuyển động", R.drawable.ic_forward),
    Storage("Bộ nhớ", "Lịch sử và dữ liệu đã lưu", R.drawable.ic_storage),
    Notifications("Thông báo", "Thông báo cập nhật phim", R.drawable.ic_bell),
    About("Thông tin ứng dụng", "Phiên bản thử nghiệm và ghi công", R.drawable.ic_info);
}

@Composable
internal fun ReelSettings(state: PrototypeState, back: () -> Unit, open: (Setting) -> Unit) {
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    ReelTitle("Cài đặt", back = back)
    ReelField(query, { query = it }, "Tìm trong cài đặt")
    Section("Tùy chọn")
    val rows = Setting.entries.filter { searchKey("${it.label} ${it.note}").contains(searchKey(query)) }
    if (rows.isEmpty()) Muted("Không có mục phù hợp.")
    rows.forEach { item ->
        val note = when (item) {
            Setting.Playback -> "Chất lượng · ${state.defaultQuality}"
            Setting.Motion -> if (state.look.reduced) "Đang giảm chuyển động" else item.note
            Setting.Notifications -> if (state.noticesEnabled) "Đang bật cập nhật phim" else "Đang tắt"
            else -> item.note
        }
        ReelRow(item.label, note, item.icon) { open(item) }
    }
}

@Composable
internal fun ReelToggle(text: String, value: Boolean, change: (Boolean) -> Unit) {
    val colors = LocalCineColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(Panel).background(colors.surface)
        .semantics { toggleableState = ToggleableState(value) }
        .reelPress(text, haptic = true, role = androidx.compose.ui.semantics.Role.Switch) { change(!value) }
        .padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        CineText(text, Modifier.weight(1f), style = ReelType.cell)
        Box(Modifier.size(36.dp, 20.dp).clip(CircleShape).background(if (value) colors.primary else colors.surfaceContainerHigh)) {
            Box(Modifier.align(if (value) Alignment.CenterEnd else Alignment.CenterStart).padding(horizontal = 3.dp)
                .size(14.dp).clip(CircleShape).background(if (value) colors.onPrimary else colors.onSurfaceVariant))
        }
    }
}
