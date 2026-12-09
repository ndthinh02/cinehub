package com.example.cinehub.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*
import kotlin.math.roundToInt

@Composable
internal fun NotificationsScreen(state: PrototypeState, inset: Dp, detail: OpenFilm, back: () -> Unit) {
    var unreadOnly by rememberSaveable { mutableStateOf(false) }
    val notices = if (state.noticesEnabled) state.notices else emptyList()
    val visible = if (unreadOnly) notices.filter { it.id !in state.read } else notices
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = inset + Space.xl)) {
        item {
            CineTopBar("Thông báo", back = back)
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.edge), verticalAlignment = Alignment.CenterVertically) {
                CineChip("Chưa đọc", unreadOnly) { unreadOnly = !unreadOnly }
                Spacer(Modifier.weight(1f))
                CineButton("Đọc tất cả", variant = CineButtonStyle.Plain, enabled = notices.any { it.id !in state.read }) {
                    state.markRead(notices.map { it.id })
                }
            }
        }
        if (visible.isEmpty()) item {
            CineEmpty(R.drawable.ic_bell, "Bạn đã xem hết", "Thông báo phim và tập mới sẽ xuất hiện ở đây.")
        }
        items(visible, key = { it.id }) { notice ->
            val token = "notice-${notice.id}"
            val unread = notice.id !in state.read
            Row(Modifier.fillMaxWidth().padding(horizontal = Space.edge, vertical = 8.dp)
                .cinePress(
                    onClick = {
                        state.markRead(listOf(notice.id))
                        detail(notice.film, token)
                    },
                    shape = Cuts.panel, color = if (unread) LocalCineColors.current.surface else Color.Transparent,
                ).padding(10.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Art(notice.film.poster, Modifier.size(49.dp, 66.dp).artMorph(token).clip(Cuts.poster))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    CineText(notice.title, style = CineType.titleMedium)
                    CineText(notice.text, color = LocalCineColors.current.onSurfaceVariant, style = CineType.bodyMedium)
                    CineText(notice.whenLabel, color = LocalCineColors.current.primary, style = CineType.labelMedium)
                }
                if (unread) CineIconButton(R.drawable.ic_check, "Đánh dấu đã đọc") { state.markRead(listOf(notice.id)) }
            }
        }
    }
}

@Composable
internal fun SettingsScreen(state: PrototypeState, inset: Dp, back: () -> Unit, appearance: () -> Unit) {
    var sheet by rememberSaveable { mutableStateOf("") }
    var clearHistory by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = inset + Space.xl)) {
        item { CineTopBar("Cài đặt", back = back) }
        item { CineSettingRow(R.drawable.ic_palette, "Giao diện", "Màu sắc, chuyển động và hiệu ứng kính", appearance) }
        item { CineSettingRow(R.drawable.ic_play, "Trình phát", "Chất lượng mặc định · ${state.defaultQuality}") { sheet = "Trình phát" } }
        item { CineSettingRow(R.drawable.ic_bell, "Thông báo", if (state.noticesEnabled) "Đang bật thông báo mẫu" else "Đã tắt thông báo mẫu") { sheet = "Thông báo" } }
        item { CineSettingRow(R.drawable.ic_storage, "Bộ nhớ", "Quản lý lịch sử trên thiết bị") { sheet = "Bộ nhớ" } }
        item { CineSettingRow(R.drawable.ic_info, "Thông tin ứng dụng", "CineHub · Prototype giai đoạn 1") { sheet = "Thông tin ứng dụng" } }
    }
    if (sheet.isNotBlank()) CineSheet(sheet, { sheet = "" }) {
        when (sheet) {
            "Trình phát" -> {
                CineText("Chất lượng mặc định cho trình phát mô phỏng.")
                playbackQualities.forEach { value ->
                    CineChoiceRow(value, state.defaultQuality == value) { state.setPreferredQuality(value); sheet = "" }
                }
            }
            "Thông báo" -> ToggleSetting("Thông báo mẫu", "Hiển thị phim và tập mới trong hộp thư.", state.noticesEnabled, state::setNotifications)
            "Bộ nhớ" -> {
                CineText("Đã lưu ${state.history.size} mục trong lịch sử xem.")
                CineButton("Xóa lịch sử xem", variant = CineButtonStyle.Plain, enabled = state.history.isNotEmpty()) {
                    sheet = ""
                    clearHistory = true
                }
            }
            else -> {
                CineText("CineHub · Phiên bản thử nghiệm giai đoạn 1\n\nTuyển tập dùng dữ liệu mẫu. Trình phát và thông báo mô phỏng tương tác để xem trước giao diện.")
                Spacer(Modifier.height(12.dp))
                CineText("Poster Sintel và Big Buck Bunny © Blender Foundation / Blender Institute. Ảnh thu nhỏ và cắt khung, theo CC BY 3.0.")
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                CineButton("Giấy phép CC BY 3.0", variant = CineButtonStyle.Plain) {
                    uri.openUri("https://creativecommons.org/licenses/by/3.0/")
                }
            }
        }
    }
    if (clearHistory) CineConfirmDialog(
        title = "Xóa lịch sử xem?",
        message = "Tiến độ xem đã lưu trên thiết bị sẽ bị xóa.",
        confirmLabel = "Xóa lịch sử",
        dismiss = { clearHistory = false },
        confirm = { state.clearHistory(); clearHistory = false },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceScreen(look: Look, update: (Look) -> Unit, inset: Dp, back: () -> Unit) {
    val example = MockCatalog.films[7]
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = inset + Space.xl)) {
        item {
            CineTopBar("Giao diện", subtitle = "Tùy chỉnh cách CineHub hiển thị", back = back)
            Column(Modifier.padding(horizontal = Space.edge), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CineText("Xem trước", style = CineType.titleLarge)
                CineTheme(look, example.tint) {
                    var following by remember { mutableStateOf(false) }
                    CinePanel(shape = Cuts.frame, modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth().heightIn(min = 158.dp)) {
                            Backdrop(example, Modifier.matchParentSize())
                            Column(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                CineText(example.title, style = CineType.titleLarge)
                                CineButton(if (following) "Đang theo dõi" else "Theo dõi",
                                    icon = if (following) R.drawable.ic_check else R.drawable.ic_follow) { following = !following }
                            }
                        }
                    }
                }
            }
        }
        item {
            CineSectionTitle("Chế độ sáng / tối")
            FlowRow(Modifier.padding(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Mode.entries.forEach { mode ->
                    CineChip(mode.label, look.mode == mode) { update(look.copy(mode = mode)) }
                }
            }
        }
        item {
            CineSectionTitle("Màu chủ đạo")
            FlowRow(Modifier.padding(horizontal = Space.edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Accent.entries.forEach { accent ->
                    CineChip(accent.label, look.accent == accent, swatch = Color(accent.dark)) { update(look.copy(accent = accent)) }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = Space.edge).padding(top = 14.dp)) {
                ToggleSetting("Màu theo poster", "Đổi điểm nhấn theo phim đang xem.", look.adaptive) { update(look.copy(adaptive = it)) }
                SliderSetting("Tốc độ chuyển động", "${(look.motion * 100).roundToInt()}%", look.motion, .5f..1.5f, !look.reduced) {
                    update(look.copy(motion = it))
                }
                SliderSetting("Cường độ làm mờ", "${(look.blur * 100).roundToInt()}%", look.blur, 0f..1f, look.adaptive) {
                    update(look.copy(blur = it))
                }
                ToggleSetting("Phản hồi rung", "Rung nhẹ khi nhấn hành động chính và đổi thẻ.", look.haptic) { update(look.copy(haptic = it)) }
                ToggleSetting("Giảm chuyển động", "Dừng hiệu ứng chuyển cảnh và thu phóng.", look.reduced) { update(look.copy(reduced = it)) }
                CineButton("Khôi phục mặc định", variant = CineButtonStyle.Plain) { update(Look()) }
            }
        }
    }
}

@Composable
private fun ToggleSetting(title: String, description: String, checked: Boolean, update: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            CineText(title, style = CineType.titleMedium)
            CineText(description, color = LocalCineColors.current.onSurfaceVariant, style = CineType.bodyMedium)
        }
        CineSwitch(title, checked, update)
    }
}

@Composable
private fun SliderSetting(title: String, amount: String, value: Float, range: ClosedFloatingPointRange<Float>, enabled: Boolean,
                          update: (Float) -> Unit) {
    Column(Modifier.padding(top = 10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            CineText(title, Modifier.weight(1f), style = CineType.titleMedium)
            CineText(amount, color = LocalCineColors.current.primary)
        }
        CineSlider(title, value, update, enabled = enabled, range = range)
    }
}
