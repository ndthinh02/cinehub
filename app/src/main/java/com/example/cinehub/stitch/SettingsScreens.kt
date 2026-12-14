package com.example.cinehub.stitch

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.cinehub.R
import com.example.cinehub.BuildConfig
import com.example.cinehub.searchKey
import java.util.Locale

internal typealias ChangeAppearance = ((Appearance) -> Appearance) -> Unit

internal enum class SettingsDestination(val route: String, val title: String) {
    Player("player_settings", "Trình phát video"),
    Captions("caption_settings", "Phụ đề"),
    Network("network_settings", "Mạng và dữ liệu"),
    Appearance("appearance", "Giao diện và cá nhân hóa"),
    Language("language_settings", "Ngôn ngữ"),
    Storage("local_data", "Lưu trữ"),
    Backup("backup_settings", "Sao lưu và khôi phục"),
    Privacy("privacy_settings", "Quyền riêng tư"),
}

private data class SettingsSearchAction(val title: String, val subtitle: String, val icon: Int, val open: () -> Unit)

@Composable
internal fun SettingsScreen(
    appearance: Appearance, openSection: (SettingsDestination) -> Unit, appearanceError: Boolean,
    openProfile: (() -> Unit)? = null,
    back: (() -> Unit)? = null,
) {
    val palette = LocalCinePalette.current
    var about by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val needle = remember(query) { searchKey(query.trim()) }
    fun link(destination: SettingsDestination, detail: String, icon: Int) =
        SettingsSearchAction(destination.title, detail, icon) { openSection(destination) }
    val groups = listOf(
        "Hồ sơ và giao diện" to listOfNotNull(
            openProfile?.let {
                SettingsSearchAction("Hồ sơ và thống kê", "Tên hiển thị và hoạt động xem", R.drawable.ic_library, it)
            },
            link(SettingsDestination.Appearance, "Chủ đề, phông chữ, chuyển động và độ mờ", R.drawable.ic_palette),
            link(SettingsDestination.Language, appearance.language.title, R.drawable.ic_language),
        ),
        "Trải nghiệm xem" to listOf(
            link(SettingsDestination.Player, "Tua, cử chỉ và tự động chuyển tập", R.drawable.ic_play),
            link(SettingsDestination.Captions, "Tùy chọn bật phụ đề mặc định", R.drawable.ic_subtitles),
            link(SettingsDestination.Network, "Giới hạn độ phân giải video", R.drawable.ic_filter),
        ),
        "Dữ liệu và ứng dụng" to listOf(
            link(SettingsDestination.Storage, "Quản lý bộ nhớ đệm ảnh và danh mục", R.drawable.ic_storage),
            link(SettingsDestination.Backup, "Xuất và khôi phục bản sao thư viện", R.drawable.ic_backup),
            link(SettingsDestination.Privacy, "Chế độ xem riêng tư", R.drawable.ic_lock),
            SettingsSearchAction("Thông tin ứng dụng", "CINEHUB · ${BuildConfig.VERSION_NAME}", R.drawable.ic_info) { about = true },
        ),
    )
    val list = rememberLazyListState()
    SettingsSearchPage(list, query, update = { next ->
        query = next
        if (searchKey(next.trim()) != needle) list.requestScrollToItem(0)
    }, back = back) { reveal ->
        if (appearanceError) revealItem(reveal, "settings-error") {
            Text("Không lưu được thay đổi giao diện. Vui lòng thử lại.", color = palette.accent)
        }
        if (needle.isBlank()) {
            groups.forEach { (title, entries) ->
                revealItem(reveal, "settings-group-$title") {
                    Heading(title, SettingsType.card, Modifier.padding(top = CineSpace.margin))
                }
                entries.forEach { entry ->
                    revealItem(reveal, "setting-${entry.title}") {
                        val detail = if (entry.title == SettingsDestination.Appearance.title) appearance.theme.title else entry.subtitle
                        SettingsLink(entry.icon, entry.title, detail, entry.open)
                    }
                }
            }
        } else {
            val matches = groups.flatMap { it.second }.filter { entry ->
                val fields = with(appearance.language) {
                    searchKey("${translate(entry.title)} ${translate(entry.subtitle)} ${entry.title} ${entry.subtitle}")
                }
                needle.split(' ').all { it in fields }
            }
            if (matches.isEmpty()) revealItem(reveal, "no-settings") {
                Text("Không tìm thấy cài đặt.", SettingsType.item, palette.mutedText)
            }
            matches.forEach { entry ->
                revealItem(reveal, "setting-${entry.title}") { SettingsLink(entry.icon, entry.title, entry.subtitle, entry.open) }
            }
        }
    }
    AppAboutSheet(about) { about = false }
}

@Composable
internal fun LanguageSettingsScreen(appearance: Appearance, update: ChangeAppearance, back: () -> Unit, saveError: Boolean) {
    SettingsPage("Ngôn ngữ", rememberLazyListState(), "language-settings-list", back) { reveal ->
        revealItem(reveal, "language") {
            Choices("Ngôn ngữ giao diện", InterfaceLanguage.entries, appearance.language, InterfaceLanguage::title) { next ->
                update { it.copy(language = next) }
            }
        }
        if (saveError) revealItem(reveal, "language-error") { Text("Không lưu được ngôn ngữ.") }
    }
}

@Composable
internal fun AppAboutSheet(visible: Boolean, close: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Sheet("Thông tin ứng dụng", close = close, visible = visible) {
        Column(Modifier.padding(vertical = CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            Text("CINEHUB", SettingsType.card)
            Text("Phiên bản ${BuildConfig.VERSION_NAME}", SettingsType.description)
            Button("Icon do Icons8 cung cấp", { uriHandler.openUri("https://icons8.com/") },
                icon = R.drawable.ic_info, filled = false)
        }
    }
}
@Composable
internal fun PlayerSettingsScreen(settings: PlayerSettings, update: ((PlayerSettings) -> PlayerSettings) -> Unit,
                                  back: () -> Unit, saveError: Boolean) {
    val list = rememberLazyListState()
    SettingsPage("Trình phát video", list, "player-settings-list", back) { reveal ->
        revealItem(reveal, "player-style") {
            Choices("Kiểu điều khiển", PlayerStyle.entries, settings.style, PlayerStyle::title) { option ->
                update { it.copy(style = option) }
            }
            PlayerStylePreview(settings.style)
        }
        revealItem(reveal, "gestures") {
            SettingsGroup("Cử chỉ") {
                SwitchRow("Điều chỉnh độ sáng", "Vuốt dọc bên trái trình phát", settings.brightness) { value ->
                    update { it.copy(brightness = value) }
                }
                Divider()
                SwitchRow("Điều chỉnh âm lượng", "Vuốt dọc bên phải trình phát", settings.volume) { value ->
                    update { it.copy(volume = value) }
                }
                Divider()
                SwitchRow("Vuốt ngang để tua", "Áp dụng với video hỗ trợ tua", settings.swipeSeek) { value ->
                    update { it.copy(swipeSeek = value) }
                }
                Divider()
                SwitchRow("Chạm hai lần để tua", "Chạm bên trái để lùi, bên phải để tiến", settings.doubleTap) { value ->
                    update { it.copy(doubleTap = value) }
                }
                Divider()
                SwitchRow("Chụm hai ngón tay", "Đổi giữa Vừa khung và Lấp đầy", settings.pinch) { value ->
                    update { it.copy(pinch = value) }
                }
            }
        }
        revealItem(reveal, "seek") {
            Choices("Khoảng tua", PlayerSettings.jumpOptions, settings.seekSeconds, { "$it giây" }) { value ->
                update { it.copy(seekSeconds = value) }
            }
        }
        revealItem(reveal, "speed") {
            Choices("Tốc độ phát mặc định", PlayerSettings.speeds, settings.defaultSpeed, { "${it.toString().replace('.', ',')}×" }) {
                update { current -> current.copy(defaultSpeed = it) }
            }
        }
        revealItem(reveal, "controls") {
            SettingsGroup("Điều khiển và phản hồi") {
                SwitchRow("Tự động phát tập tiếp theo", "Áp dụng khi tập tiếp theo có nguồn được phép", settings.autoNext) {
                    update { current -> current.copy(autoNext = it) }
                }
                Divider()
                SwitchRow("Tự động ẩn điều khiển", "Ẩn sau một lúc khi đang phát", settings.autoHide) { value ->
                    update { it.copy(autoHide = value) }
                }
                Divider()
                SwitchRow("Giảm chuyển động", "Giảm hiệu ứng trong trình phát", settings.reduceMotion) { value ->
                    update { it.copy(reduceMotion = value) }
                }
                Divider()
                SwitchRow("Phản hồi xúc giác", "Rung nhẹ khi thao tác trong trình phát", settings.haptic) { value ->
                    update { it.copy(haptic = value) }
                }
            }
        }
        revealItem(reveal, "reset") {
            if (saveError) Text("Không lưu được thay đổi. Vui lòng thử lại.", color = LocalCinePalette.current.accent)
            Button("Khôi phục cài đặt mặc định", {
                update { current ->
                    PlayerSettings().copy(captions = current.captions, maxHeight = current.maxHeight,
                        privatePlayback = current.privatePlayback)
                }
            }, Modifier.fillMaxWidth(), filled = false)
        }
    }
}

@Composable
internal fun PlayerPreferenceScreen(
    destination: SettingsDestination, settings: PlayerSettings, update: ((PlayerSettings) -> PlayerSettings) -> Unit,
    back: () -> Unit, saveError: Boolean,
) {
    SettingsPage(destination.title, rememberLazyListState(), "${destination.route}-list", back) { reveal ->
        when (destination) {
            SettingsDestination.Captions -> revealItem(reveal, "captions") {
                SettingsPanel {
                    SwitchRow("Bật phụ đề mặc định", "Áp dụng khi nguồn có rãnh phụ đề", settings.captions) {
                        update { current -> current.copy(captions = it) }
                    }
                }
            }
            SettingsDestination.Network -> revealItem(reveal, "quality") {
                Column(verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    Choices("Giới hạn chất lượng phát", PlayerSettings.videoHeights, settings.maxHeight,
                        { if (it == 0) "Tự động" else "${it}p" }) { value ->
                        update { current -> current.copy(maxHeight = value) }
                    }
                    Text("Chọn 480p để giảm dữ liệu khi nguồn có nhiều mức chất lượng.", SettingsType.description)
                }
            }
            SettingsDestination.Privacy -> revealItem(reveal, "privacy") {
                SettingsPanel {
                    SwitchRow("Xem riêng tư", "Không ghi lịch sử và tiến độ của phiên xem mới", settings.privatePlayback) {
                        update { current -> current.copy(privatePlayback = it) }
                    }
                }
            }
            else -> error("Unsupported preference screen: $destination")
        }
        if (saveError) revealItem(reveal, "save-error") {
            Text("Không lưu được thay đổi. Vui lòng thử lại.", color = LocalCinePalette.current.accent)
        }
    }
}

@Composable
private fun SettingsGroup(title: String, body: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        Heading(title, CineType.title)
        SettingsPanel(content = body)
    }
}

@Composable
private fun SettingRow(icon: Int, title: String, subtitle: String? = null,
                       action: (() -> Unit)? = null, unavailable: Boolean = false) {
    val palette = LocalCinePalette.current
    val interactions = if (action != null) remember { MutableInteractionSource() } else null
    val click = when {
        action != null -> Modifier.action(interactionSource = interactions, onClick = action)
        unavailable -> Modifier.semantics(mergeDescendants = true) { disabled() }
        else -> Modifier.semantics(mergeDescendants = true) {}
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).then(click).padding(CineSpace.gutter),
        horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter), verticalAlignment = Alignment.CenterVertically,
    ) {
        val iconModifier = if (interactions != null && LocalCineMotion.current.enabled) {
            val pressed by interactions.collectIsPressedAsState()
            Modifier.pressMotion(pressed)
        } else Modifier
        CineHubIcons.Glyph(icon, if (unavailable) palette.mutedText else palette.accent, iconModifier)
        Column(Modifier.weight(1f)) {
            Text(title, CineType.label)
            val description = if (unavailable) "Chưa khả dụng" else subtitle
            if (description != null) Text(description, CineType.labelSmall, palette.mutedText)
        }
        if (action != null) CineHubIcons.Glyph(R.drawable.ic_arrow, palette.mutedText, size = CineHubIcons.ExtraSmall)
    }
}

@Composable
internal fun AppearanceScreen(
    appearance: Appearance, title: Title?, update: ChangeAppearance, back: () -> Unit,
    openThemes: () -> Unit, openAccents: () -> Unit, preview: (() -> Unit)?, appearanceError: Boolean,
    sample: Boolean,
) {
    val palette = LocalCinePalette.current
    val list = rememberLazyListState()
    SettingsPage("Giao diện", list, "appearance-settings-list", back) { reveal ->
        appearanceItem(reveal, "preview") {
            SettingsPanel {
                Column(Modifier.padding(CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Xem trước trực tiếp", CineType.labelSmall, palette.mutedText, Modifier.weight(1f))
                        Tag(palette.mode.title)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter), verticalAlignment = Alignment.CenterVertically) {
                        if (title != null) {
                            Artwork(title.poster, Modifier.width(74.dp).aspectRatio(2f / 3).clip(posterCorners()), title.posterUrl)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
                            Text(title?.name ?: "CINEHUB", CineType.title, lines = 2)
                            if (sample && title != null) SampleLabel()
                            Text(title?.metadata ?: "Xem trước màu sắc và kiểu chữ.", CineType.labelSmall, palette.mutedText)
                            if (preview != null) Button("Phát ngay", preview, icon = R.drawable.ic_play)
                        }
                    }
                }
            }
        }
        appearanceItem(reveal, "system") {
            SettingsPanel {
                SwitchRow("Theo hệ thống", "Tự động theo cài đặt Android", appearance.theme == ThemeMode.System) { enabled ->
                    update { it.copy(theme = if (enabled) ThemeMode.System else palette.mode) }
                }
            }
        }
        appearanceItem(reveal, "appearance-links") {
            SettingsBentoPair(
                { SettingsBentoTile(R.drawable.ic_palette, "Chủ đề", appearance.theme.title, it, action = openThemes) },
                { SettingsBentoTile(R.drawable.ic_brightness, "Màu nhấn", appearance.accent.title, it, action = openAccents) },
            )
        }
        appearanceItem(reveal, "theme") {
            Column(verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                Heading("Đổi chủ đề nhanh", CineType.title)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small), modifier = Modifier.selectableGroup()) {
                    items(manualThemes, key = ThemeMode::name) { theme ->
                        ThemeCard(theme, appearance.accent, appearance.theme == theme, Modifier.width(128.dp), compact = true) {
                            update { it.copy(theme = theme) }
                        }
                    }
                }
            }
        }
        appearanceItem(reveal, "accent") {
            Column(verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                Heading("Đổi màu nhấn nhanh", CineType.title)
                SettingsPanel {
                    LazyRow(Modifier.selectableGroup().padding(horizontal = CineSpace.xs)) {
                        items(AccentTone.entries, key = AccentTone::name) { accent ->
                            val selected = appearance.accent == accent
                            Box(Modifier.size(48.dp).clip(CineSpace.pill).selectable(selected, role = Role.RadioButton) {
                                update { it.copy(accent = accent) }
                            }.semantics { contentDescription = accent.title }, contentAlignment = Alignment.Center) {
                                Swatch(paletteFor(palette.mode, accent).swatch, selected)
                            }
                        }
                    }
                }
            }
        }
        appearanceItem(reveal, "font") {
            Choices("Kiểu chữ", InterfaceFont.entries, appearance.interfaceFont, InterfaceFont::title, emphasizeSelection = true) { option ->
                update { it.copy(interfaceFont = option) }
            }
            SettingsPanel {
                Column(Modifier.padding(CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
                    Text("Điện ảnh Việt Nam", CineType.headline)
                    Text("Chọn bộ phim yêu thích và tiếp tục xem.", color = palette.mutedText)
                }
            }
        }
        appearanceItem(reveal, "text-size") {
            Choices("Cỡ chữ", TextSize.entries, appearance.textSize, TextSize::title, emphasizeSelection = true) { option ->
                update { it.copy(textSize = option) }
            }
        }
        appearanceItem(reveal, "layout") {
            Choices("Kích thước poster & mật độ lưới", PosterDensity.entries, appearance.density, PosterDensity::title, emphasizeSelection = true) { option ->
                update { it.copy(density = option) }
            }
        }
        appearanceItem(reveal, "home-layout") {
            Choices("Bố cục Trang chủ", HomeLayout.entries, appearance.homeLayout, HomeLayout::title, emphasizeSelection = true) { option ->
                update { it.copy(homeLayout = option) }
            }
            HomeStylePreview(title, appearance.homeLayout)
        }
        appearanceItem(reveal, "poster-shape") {
            Choices("Độ bo góc poster", PosterCorners.entries, appearance.posterCorners, PosterCorners::title, emphasizeSelection = true) { option ->
                update { it.copy(posterCorners = option) }
            }
            SettingsPanel {
                Row(Modifier.fillMaxWidth().padding(CineSpace.gutter), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                    Artwork(title?.poster ?: 0, Modifier.width(56.dp).aspectRatio(2f / 3).clip(posterCorners()), title?.posterUrl)
                    Text("${appearance.posterCorners.radius} dp", CineType.title)
                }
            }
        }
        appearanceItem(reveal, "library-style") {
            Choices("Bố cục Thư viện", LibraryStyle.entries, appearance.libraryStyle, LibraryStyle::title, emphasizeSelection = true) { option ->
                update { it.copy(libraryStyle = option) }
            }
            LibraryStylePreview(title, appearance.libraryStyle)
        }
        appearanceItem(reveal, "motion-speed") {
            Choices("Tốc độ chuyển động", MotionSpeed.entries, appearance.motionSpeed, MotionSpeed::title, columns = 3, emphasizeSelection = true) { option ->
                update { it.copy(motionSpeed = option) }
            }
            MotionSpeedPreview()
        }
        appearanceItem(reveal, "blur-options") {
            SettingsPanel {
                SwitchRow("Làm mờ khi cuộn qua ảnh lớn", "Áp dụng ở Trang chủ và chi tiết phim", appearance.heroBlur) { enabled ->
                    update { it.copy(heroBlur = enabled) }
                }
                Divider()
                SwitchRow("Giảm độ trong suốt thanh điều hướng", "Tăng độ rõ khi nội dung cuộn phía sau",
                    appearance.denseNavigationTint, enabled = appearance.motionOptions.glass) { enabled ->
                    update { it.copy(denseNavigationTint = enabled) }
                }
            }
        }
        appearanceItem(reveal, "blur-preview") {
            Choices("Cường độ làm mờ", BlurStrength.entries, appearance.blurStrength, BlurStrength::title, emphasizeSelection = true) { option ->
                update { it.copy(blurStrength = option) }
            }
            GlassPreview(title, appearance)
        }
        appearanceItem(reveal, "motion") {
            SettingsPanel {
                SwitchRow("Hiệu ứng chuyển động", "Chuyển cảnh giữa các màn hình", appearance.motion) { enabled ->
                    update { it.copy(motion = enabled) }
                }
                Divider()
                SwitchRow("Tự động chuyển banner", "Chuyển ảnh nổi bật khi đang ở Trang chủ", appearance.autoBanner,
                    enabled = appearance.motion) { enabled -> update { it.copy(autoBanner = enabled) } }
            }
        }
        appearanceItem(reveal, "motion-options") {
            val options = appearance.motionOptions
            Choices("Mức hiệu ứng", MotionPreset.entries, options.preset, MotionPreset::label, emphasizeSelection = true) { preset ->
                update { it.copy(motionOptions = preset.options()) }
            }
        }
        appearanceItem(reveal, "motion-effects") {
            val options = appearance.motionOptions
            SettingsPanel {
                SwitchRow("Chuyển động khi mở danh sách", "Áp dụng cho các mục hiện ra đầu tiên", options.listEntrance) { enabled ->
                    update { it.copy(motionOptions = it.motionOptions.copy(listEntrance = enabled)) }
                }
                Divider()
                SwitchRow("Hiệu ứng khi cuộn", "Hiện nhẹ các mục mới đi vào màn hình", options.reveal) { enabled ->
                    update { it.copy(motionOptions = it.motionOptions.copy(reveal = enabled)) }
                }
                Divider()
                SwitchRow("Hiệu ứng yêu thích", "Hiện trái tim khi thêm phim yêu thích", options.favorite) { enabled ->
                    update { it.copy(motionOptions = it.motionOptions.copy(favorite = enabled)) }
                }
                Divider()
                SwitchRow("Chuyển động menu nhấn giữ", "Áp dụng khi mở và đóng tùy chọn phim", options.contextMenu) { enabled ->
                    update { it.copy(motionOptions = it.motionOptions.copy(contextMenu = enabled)) }
                }
            }
        }
        appearanceItem(reveal, "motion-accessibility") {
            val options = appearance.motionOptions
            SettingsPanel {
                SwitchRow("Hiệu ứng kính mờ", "Làm mờ nội dung phía sau thanh điều hướng", options.glass) { enabled ->
                    update { it.copy(motionOptions = it.motionOptions.copy(glass = enabled)) }
                }
                Divider()
                SwitchRow("Phản hồi xúc giác", "Rung nhẹ khi đổi tab hoặc mở menu phim", options.haptic) { enabled ->
                    update { it.copy(motionOptions = it.motionOptions.copy(haptic = enabled)) }
                }
                Divider()
                SwitchRow("Giảm chuyển động", "Giảm hiệu ứng chuyển cảnh trên toàn ứng dụng", options.reduced) { enabled ->
                    update { it.copy(motionOptions = it.motionOptions.copy(reduced = enabled)) }
                }
            }
        }
        appearanceItem(reveal, "reset") {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                if (appearanceError) Text("Không lưu được thay đổi. Vui lòng thử lại.", color = palette.accent)
                Button("Khôi phục giao diện mặc định", {
                    update { Appearance(localDisplayName = it.localDisplayName, localAvatarUri = it.localAvatarUri, language = it.language) }
                }, filled = false)
            }
        }
    }
}


private fun LazyListScope.appearanceItem(reveal: ListReveal, key: String, content: @Composable ColumnScope.() -> Unit) {
    revealItem(reveal, key) {
        Column(
            Modifier.fillMaxWidth().padding(top = CineSpace.small),
            verticalArrangement = Arrangement.spacedBy(CineSpace.gutter),
            content = content,
        )
    }
}

@Composable
private fun MotionSpeedPreview() {
    val motion = LocalCineMotion.current
    val palette = LocalCinePalette.current
    var atEnd by rememberSaveable { mutableStateOf(false) }
    val bias = androidx.compose.animation.core.animateFloatAsState(if (atEnd) 1f else -1f,
        motion.tweenSpec(), label = "Xem trước tốc độ")
    SettingsPanel {
        Row(Modifier.fillMaxWidth().padding(CineSpace.gutter), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
            BoxWithConstraints(Modifier.weight(1f).height(CineSpace.large).background(palette.surfaces.elevated, CineSpace.pill)
                .padding(horizontal = CineSpace.xs), contentAlignment = Alignment.CenterStart) {
                val travel = (maxWidth - CineSpace.margin).coerceAtLeast(0.dp)
                Box(Modifier.size(CineSpace.margin).offset {
                    IntOffset((travel.toPx() * (bias.value + 1f) / 2f).roundToInt(), 0)
                }.background(palette.accentFill, CineSpace.pill))
            }
            Button("Thử chuyển động", { atEnd = !atEnd }, enabled = motion.enabled, filled = false)
        }
    }
}

@Composable
private fun GlassPreview(title: Title?, appearance: Appearance) {
    val palette = LocalCinePalette.current
    val backdrop = rememberFrostedBackdrop(appearance.motionOptions.glass)
    Box(Modifier.fillMaxWidth().height(104.dp).clip(SettingsCardShape)) {
        Box(Modifier.matchParentSize().recordBackdrop(backdrop)) {
            if (title != null) Artwork(title.backdrop, Modifier.matchParentSize(), title.backdropUrl ?: title.posterUrl)
            else Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight().background(palette.surfaces.elevated))
                Box(Modifier.weight(1f).fillMaxHeight().background(palette.accentFill))
                Box(Modifier.weight(1f).fillMaxHeight().background(palette.surfaces.secondary))
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(CineSpace.small).fillMaxWidth().clip(CineSpace.hero)
            .frostedSurface(backdrop, palette.surfaces.elevated, blurRadius = 18.dp,
                tintOpacity = if (appearance.denseNavigationTint) .96f else .88f)
            .padding(horizontal = CineSpace.margin, vertical = CineSpace.gutter),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            Icon(R.drawable.ic_home, palette.accent, Modifier.size(CineHubIcons.Small))
            Text("Xem trước thanh điều hướng", CineType.label)
        }
    }
}

@Composable
private fun <T> Choices(title: String, options: List<T>, selected: T, label: (T) -> String,
                        columns: Int = options.size.coerceAtLeast(1), emphasizeSelection: Boolean = false,
                        choose: (T) -> Unit) {
    val palette = LocalCinePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        Heading(title, CineType.title)
        SettingsPanel {
            Column(Modifier.selectableGroup().padding(CineSpace.xs), verticalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
                options.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CineSpace.xs)) {
                        row.forEach { option ->
                            val active = option == selected
                            val emphasized = active && emphasizeSelection
                            val surface = palette.settingsSurface()
                            val fill = motionColor(if (active) palette.navSelectionFill else surface, "Nền tùy chọn")
                            val border = motionColor(if (active) palette.accent else palette.accent.copy(alpha = 0f), "Viền tùy chọn")
                            val ink = motionColor(if (active) palette.accent else palette.surfaces.secondaryText, "Nhãn tùy chọn")
                            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(CineSpace.tab)
                                .background(fill).border(if (emphasized) 2.dp else 1.dp, border, CineSpace.tab)
                                .selectable(active, role = Role.RadioButton) { choose(option) }.padding(CineSpace.small),
                                contentAlignment = Alignment.Center) {
                                val style = if (emphasized) CineType.labelSmall.copy(fontWeight = FontWeight.Bold) else CineType.labelSmall
                                Text(label(option), style, ink, align = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SwitchRow(title: String, subtitle: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val offset = animateDpAsState(if (checked) 16.dp else 0.dp, motion.settle(), label = "Vị trí công tắc")
    val track = motionColor(if (checked && enabled) palette.accentFill else palette.surfaces.elevated, "Nền công tắc")
    val border = motionColor(if (checked && enabled) palette.accent else palette.mutedText, "Viền công tắc")
    val thumb = motionColor(if (checked && enabled) palette.onAccent else palette.mutedText, "Nút công tắc")
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(checked, enabled = enabled, role = Role.Switch,
        onValueChange = onChange).padding(CineSpace.gutter), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
        Column(Modifier.weight(1f)) {
            Text(title, CineType.label)
            Text(subtitle, CineType.labelSmall, palette.mutedText)
        }
        Box(Modifier.size(38.dp, 22.dp).background(track, CineSpace.pill).border(1.dp, border, CineSpace.pill).padding(3.dp)) {
            Box(Modifier.size(16.dp).align(Alignment.CenterStart).offset { IntOffset(offset.value.roundToPx(), 0) }.background(thumb, CineSpace.pill))
        }
    }
}

private val manualThemes = ThemeMode.entries.filter { it != ThemeMode.System }

@Composable
internal fun ThemePicker(appearance: Appearance, update: ChangeAppearance, back: () -> Unit, appearanceError: Boolean) {
    val palette = LocalCinePalette.current
    val list = rememberLazyListState()
    SettingsPage("Chọn chủ đề", list, "theme-settings-list", back) { reveal ->
        revealItem(reveal, "system") {
            SettingsPanel {
                SettingRow(R.drawable.ic_settings, "Theo hệ thống",
                    if (appearance.theme == ThemeMode.System) "Đang chọn · ${palette.mode.title}" else ThemeMode.System.subtitle,
                    { update { it.copy(theme = ThemeMode.System) } })
            }
        }
        revealItem(reveal, "header") {
            Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.small), verticalAlignment = Alignment.CenterVertically) {
                Heading("Bảng màu giao diện", CineType.title, Modifier.weight(1f))
                Text("Đang chọn: ${appearance.theme.title}", CineType.labelSmall, palette.accent,
                    Modifier.weight(1f, fill = false), align = TextAlign.End)
            }
            if (appearanceError) Text("Không lưu được thay đổi. Vui lòng thử lại.", color = palette.accent)
        }
        items(manualThemes.chunked(2), key = { it.first().name }) { row ->
            Row(Modifier.fillMaxWidth().then(reveal.modifier(row.first().name)).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                row.forEach { theme ->
                    ThemeCard(theme, appearance.accent, appearance.theme == theme, Modifier.weight(1f)) {
                        update { it.copy(theme = theme) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(theme: ThemeMode, accent: AccentTone, selected: Boolean, modifier: Modifier,
                      compact: Boolean = false, choose: () -> Unit) {
    val current = LocalCinePalette.current
    val preview = paletteFor(theme, accent)
    val border = motionColor(if (selected) current.accent else current.accent.copy(alpha = 0f), "Viền thẻ chủ đề")
    Column(
        modifier.clip(SettingsCardShape).background(current.settingsSurface())
            .border(if (selected) 2.dp else 1.dp, border, SettingsCardShape)
            .selectable(selected, role = Role.RadioButton, onClick = choose).padding(CineSpace.small),
        verticalArrangement = Arrangement.spacedBy(CineSpace.xs),
    ) {
        Column(
            Modifier.fillMaxWidth().then(if (compact) Modifier.height(64.dp) else Modifier.aspectRatio(3f / 4))
                .clip(CineSpace.tab)
                .background(preview.surfaces.background).padding(CineSpace.small),
            verticalArrangement = Arrangement.spacedBy(CineSpace.xs),
        ) {
            Spacer(Modifier.width(34.dp).height(5.dp).background(preview.surfaces.primaryText, CineSpace.pill))
            Spacer(Modifier.fillMaxWidth().weight(1f).background(preview.surfaces.elevated, CineSpace.tab))
            Spacer(Modifier.fillMaxWidth(.45f).height(4.dp).background(preview.surfaces.secondaryText, CineSpace.pill))
            Spacer(Modifier.fillMaxWidth().height(if (compact) 9.dp else 16.dp).background(preview.accentFill, CineSpace.tab))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val style = if (selected) CineType.labelSmall.copy(fontWeight = FontWeight.Bold) else CineType.labelSmall
            Text(theme.title, style, modifier = Modifier.weight(1f), lines = 2)
            SelectionMark(selected, outline = false)
        }
        if (!compact) Text(theme.subtitle, CineType.micro, current.mutedText)
    }
}

@Composable
internal fun AccentPicker(appearance: Appearance, update: ChangeAppearance, back: () -> Unit,
                          preview: (() -> Unit)?, appearanceError: Boolean) {
    val palette = LocalCinePalette.current
    val list = rememberLazyListState()
    SettingsPage("Chọn màu nhấn", list, "accent-settings-list", back) { reveal ->
        revealItem(reveal, "preview") {
            Heading("Xem trước trực tiếp", CineType.title)
            SettingsPanel(Modifier.padding(top = CineSpace.small, bottom = CineSpace.margin)) {
                Column(Modifier.padding(CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                    Tag(appearance.accent.title)
                    Text("Tiến trình phát lại", CineType.labelSmall, palette.mutedText)
                    Progress(.68f, Modifier.fillMaxWidth())
                    if (preview != null) Button("Phát ngay", preview, Modifier.fillMaxWidth(), icon = R.drawable.ic_play)
                }
            }
            Heading("Bảng màu nhấn (7)", CineType.title)
            if (appearanceError) Text("Không lưu được thay đổi. Vui lòng thử lại.", color = palette.accent)
        }
        items(AccentTone.entries, key = AccentTone::name) { accent ->
            val chosen = accent == appearance.accent
            val swatch = paletteFor(palette.mode, accent).swatch
            val border = motionColor(if (chosen) palette.accent else palette.accent.copy(alpha = 0f), "Viền màu nhấn")
            Row(Modifier.fillMaxWidth().then(reveal.modifier(accent.name)).heightIn(min = 62.dp)
                .clip(SettingsCardShape).background(palette.settingsSurface())
                .border(1.dp, border, SettingsCardShape)
                .selectable(chosen, role = Role.RadioButton) { update { it.copy(accent = accent) } }
                .padding(CineSpace.gutter), horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter),
                verticalAlignment = Alignment.CenterVertically) {
                Swatch(swatch, false)
                Column(Modifier.weight(1f)) {
                    Text(accent.title, CineType.label)
                    Text(String.format(Locale.ROOT, "#%06X", swatch.toArgb() and 0xFFFFFF), CineType.micro, palette.mutedText)
                }
                SelectionMark(chosen, outline = true)
            }
        }
    }
}

@Composable
private fun SelectionMark(selected: Boolean, outline: Boolean) {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val size = if (outline) 20.dp else 16.dp
    AnimatedContent(selected, Modifier.size(size), contentAlignment = Alignment.Center, label = "Dấu chọn", transitionSpec = {
        if (motion.enabled) (fadeIn(motion.tweenSpec(MotionTime.Fast)) + scaleIn(motion.settle(), initialScale = .7f))
            .togetherWith(fadeOut(motion.tweenSpec(MotionTime.Instant)))
        else EnterTransition.None.togetherWith(ExitTransition.None)
    }) { chosen ->
        if (chosen) Icon(R.drawable.ic_check, palette.accent, Modifier.size(size))
        else if (outline) Spacer(Modifier.size(18.dp).border(1.dp, palette.mutedText, CineSpace.pill))
    }
}

@Composable
private fun Swatch(swatch: Color, selected: Boolean) {
    val palette = LocalCinePalette.current
    Box(Modifier.size(32.dp).border(1.dp, if (selected) palette.accent else palette.surfaces.border, CineSpace.pill)
        .padding(3.dp).background(swatch, CineSpace.pill), contentAlignment = Alignment.Center) {
        if (selected) {
            val color = if (contrastRatio(Color.Black, swatch) >= 4.5f) Color.Black else Color.White
            Icon(R.drawable.ic_check, color, Modifier.size(15.dp))
        }
    }
}
