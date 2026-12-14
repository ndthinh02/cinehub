package com.example.cinehub.mochy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.cinehub.*
import com.example.cinehub.R
import com.example.cinehub.ui.design.*
import kotlinx.coroutines.delay

class MochyRebuildActivity : ComponentActivity() {
    private lateinit var films: PrototypeState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        val prefs = getSharedPreferences("cinehub_prototype", MODE_PRIVATE)
        films = PrototypeState(prefs)
        val data = ReelData(prefs)
        setContent { ReelApp(films, data) }
    }

    override fun onStop() {
        if (films.playing) films.togglePlay()
        films.commit()
        super.onStop()
    }
}

private data class SheetPage(val title: String, val film: Film? = null, val key: String? = null)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun ReelApp(state: PrototypeState, data: ReelData) {
    var tab by rememberSaveable { mutableStateOf(ReelTab.Home) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<SheetPage?>(null) }
    var child by rememberSaveable { mutableStateOf<String?>(null) }
    var filmId by rememberSaveable { mutableStateOf("sintel") }
    val holder = rememberSaveableStateHolder()
    val focus = LocalFocusManager.current
    val art = MockCatalog.byId(filmId)
    val accent = when (art?.id) {
        "sintel" -> Color(0xFFC4DDD7)
        "metropolis" -> Color(0xFFD0D4E7)
        "general" -> Color(0xFFE0DCC8)
        null -> Color(0xFFDDE1E3)
        else -> Color(art.tint)
    }

    fun select(item: ReelTab) {
        focus.clearFocus()
        tab = item
        settings = false
    }

    fun show(page: SheetPage) {
        focus.clearFocus()
        child = null
        sheet = page
    }

    fun closeTop() {
        when {
            child != null -> child = null
            sheet?.title == "Trình phát thử nghiệm" -> { state.minimize(); sheet = null }
            sheet != null -> sheet = null
            settings -> settings = false
            else -> select(ReelTab.Home)
        }
    }

    val open: OpenFilm = { film, key ->
        filmId = film.id
        if (sheet == null) show(SheetPage(film.title, film, key))
        else show(SheetPage(film.title, film))
    }
    val profile = { select(ReelTab.Profile) }
    val openSettings = { focus.clearFocus(); settings = true }
    val listOfFilms: (String) -> Unit = { show(SheetPage(it)) }
    BackHandler(child != null || sheet != null || settings || tab != ReelTab.Home, ::closeTop)

    LaunchedEffect(state.playing) {
        while (state.playing) {
            delay(500)
            val item = state.active ?: break
            state.seek(item.position + state.speed / 2f)
            if (!state.playing) state.commit()
        }
    }

    ReelTheme(state.look, accent) {
        val colors = LocalCineColors.current
        val motion = LocalCineMotion.current
        val glass = rememberCineGlassBackdrop(state.look.blur > 0f && !state.look.reduced)
        val mini = state.active?.takeIf { state.collapsed }
        CompositionLocalProvider(LocalMember provides data.name, LocalFilmSheet provides sheet?.key) {
            SharedTransitionLayout(Modifier.fillMaxSize().background(colors.background)) {
                CompositionLocalProvider(LocalShared provides this) {
                    Box(Modifier.fillMaxSize().imePadding()) {
                        val capture = if (glass == null) Modifier else with(glass) { Modifier.capture() }
                        AnimatedContent(targetState = tab to settings, modifier = capture.fillMaxSize(),
                            transitionSpec = { fadeIn(motion.ease(180)) togetherWith fadeOut(motion.ease(120)) },
                            label = "Chuyển mục CineHub") { (page, inSettings) ->
                            holder.SaveableStateProvider(if (inSettings) "settings" else page.name) {
                                Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                                    .verticalScroll(rememberScrollState()).padding(horizontal = Gutter)
                                    .padding(top = 5.dp, bottom = if (mini == null) 83.dp else 143.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    when {
                                        inSettings -> ReelSettings(state, { settings = false }) { show(SheetPage(it.label)) }
                                        page == ReelTab.Home -> ReelHome(state, profile, open, listOfFilms)
                                        page == ReelTab.Search -> ReelSearch(state, profile, open)
                                        page == ReelTab.Library -> ReelLibrary(state, data, profile, open,
                                            { show(SheetPage("Quản lý dữ liệu")) }, listOfFilms)
                                        else -> ReelProfile(state, { show(SheetPage("Sửa thẻ thành viên")) }, openSettings,
                                            { show(SheetPage("Thông tin ứng dụng")) }, { show(SheetPage("Thể loại yêu thích")) })
                                    }
                                }
                            }
                        }
                        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, colors.background.copy(alpha = .93f))))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (mini != null) {
                                MiniVideo(mini, state) {
                                    state.expand()
                                    show(SheetPage("Trình phát thử nghiệm"))
                                }
                            }
                            ReelNav(tab, settings, glass, ::select)
                        }
                        var outgoingSheet by remember { mutableStateOf<SheetPage?>(null) }
                        SideEffect { if (sheet != null) outgoingSheet = sheet }
                        val current = sheet ?: outgoingSheet
                        ReelSheet(sheet != null, current?.title.orEmpty(), ::closeTop, recessed = child != null) {
                            if (current != null) key(current.title, current.key) {
                                SheetBody(current, state, data, open, { child = it }, { show(SheetPage(it)) }) {
                                    state.open(it)
                                    state.togglePlay()
                                    show(SheetPage("Trình phát thử nghiệm"))
                                }
                            }
                        }
                        var outgoingChild by remember { mutableStateOf<String?>(null) }
                        SideEffect { if (child != null) outgoingChild = child }
                        val option = child ?: outgoingChild
                        ReelSheet(child != null, option.orEmpty(), ::closeTop) {
                            when (option) {
                                "Chất lượng mặc định" -> listOf("Tự động", "720p", "1080p").forEach { value ->
                                    ReelRow(value, if (state.defaultQuality == value) "Đang chọn" else null, R.drawable.ic_check) {
                                        state.setPreferredQuality(value)
                                        child = null
                                    }
                                }
                                "Xóa lịch sử xem", "Xóa lịch sử tìm kiếm" -> {
                                    Muted("Thao tác này xóa lịch sử đã lưu trên thiết bị.")
                                    ReelAction("Xác nhận xóa", strong = true) {
                                        if (option == "Xóa lịch sử xem") state.clearHistory() else state.clearSearches()
                                        child = null
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ReelSheet(visible: Boolean, title: String, dismiss: () -> Unit, recessed: Boolean = false,
    body: @Composable ColumnScope.() -> Unit) {
    val motion = LocalCineMotion.current
    val colors = LocalCineColors.current
    val shade by animateFloatAsState(if (recessed) .91f else 1f, motion.settle(), label = "Lùi lớp tùy chọn")
    AnimatedVisibility(visible, Modifier.matchParentSize(), enter = fadeIn(motion.ease(140)), exit = fadeOut(motion.ease(170))) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .55f))
            .reelPress("Đóng bảng", action = dismiss))
    }
    AnimatedVisibility(visible, Modifier.align(Alignment.BottomCenter).widthIn(max = 550.dp),
        enter = slideInVertically(motion.settle()) { it } + fadeIn(motion.ease(180)),
        exit = slideOutVertically(motion.ease(200)) { it } + fadeOut(motion.ease(160))) {
        var drag by remember { mutableFloatStateOf(0f) }
        val finish by rememberUpdatedState(dismiss)
        val offset by animateFloatAsState(drag, if (drag > 0f) motion.ease(0) else motion.settle(), label = "Kéo bảng")
        val shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        CompositionLocalProvider(LocalTransition provides this@AnimatedVisibility) {
            Column(Modifier.fillMaxWidth().graphicsLayer {
                    scaleX = shade; scaleY = shade; translationY = if (motion.reduced) 0f else offset
                }.clip(shape).background(colors.surfaceContainer).navigationBarsPadding()
                .heightIn(max = 570.dp).padding(horizontal = Gutter),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().height(28.dp).pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (drag > 44.dp.toPx()) finish(); drag = 0f },
                        onDragCancel = { drag = 0f },
                    ) { change, delta -> change.consume(); drag = (drag + delta).coerceAtLeast(0f) }
                }, contentAlignment = Alignment.Center) {
                    Box(Modifier.size(32.dp, 3.dp).clip(CircleShape).background(colors.onSurfaceVariant.copy(alpha = .45f)))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CineText(title, Modifier.weight(1f), style = ReelType.section)
                    ReelIcon(R.drawable.ic_close, "Đóng ${title.lowercase()}", dismiss)
                }
                Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp), content = body)
            }
        }
    }
}

@Composable
private fun SheetBody(page: SheetPage, state: PrototypeState, data: ReelData, open: OpenFilm,
    child: (String) -> Unit, show: (String) -> Unit, play: (Film) -> Unit) {
    val film = page.film
    if (film != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Art(movieArt(film), Modifier.size(106.dp, 143.dp).artMorph(page.key).clip(ArtworkShape), film.title)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                CineText(film.original, style = ReelType.section)
                Muted("${film.year} · ${film.genre} · ${film.minutes} phút")
                ReelAction(if (state.history.any { it.film == film }) "Xem tiếp" else "Xem phim", strong = true) { play(film) }
            }
        }
        Muted(film.synopsis)
        if (film.episodes > 1) {
            Section("Danh sách tập")
            Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..film.episodes).forEach { episode ->
                    ReelAction("Tập $episode") {
                        play(film)
                        state.selectEpisode(episode)
                    }
                }
            }
        }
        ReelToggle("Yêu thích", film.id in state.favorites) { state.toggleFavorite(film) }
        ReelToggle("Theo dõi", film.id in state.following) { state.toggleFollow(film) }
        ReelToggle("Lưu vào bộ sưu tập", film.id in data.collection) { data.toggle(film) }
        return
    }
    when (page.title) {
        "Trình phát thử nghiệm" -> state.active?.let { item ->
            CineHubVideo(item, state)
        }
        "Trình phát" -> ReelRow("Chất lượng mặc định", state.defaultQuality, R.drawable.ic_play) { child("Chất lượng mặc định") }
        "Giao diện" -> {
            ReelToggle("Màu theo poster", state.look.adaptive) { state.updateLook(state.look.copy(adaptive = it)) }
            CineSlider("Độ mờ thanh nổi", state.look.blur, { state.updateLook(state.look.copy(blur = it)) })
        }
        "Tùy chỉnh" -> {
            ReelRow("Sửa thẻ thành viên", data.name, R.drawable.ic_film) { show("Sửa thẻ thành viên") }
            ReelToggle("Phản hồi chạm", state.look.haptic) { state.updateLook(state.look.copy(haptic = it)) }
        }
        "Chuyển động" -> {
            ReelToggle("Giảm chuyển động", state.look.reduced) { state.updateLook(state.look.copy(reduced = it)) }
            CineSlider("Tốc độ chuyển động", state.look.motion, { state.updateLook(state.look.copy(motion = it)) }, range = .5f..1.5f)
        }
        "Bộ nhớ", "Quản lý dữ liệu" -> {
            ReelRow("Xóa lịch sử xem", "${state.history.size} mục", R.drawable.ic_clock) { child("Xóa lịch sử xem") }
            ReelRow("Xóa lịch sử tìm kiếm", "${state.searches.size} mục", R.drawable.ic_search) { child("Xóa lịch sử tìm kiếm") }
        }
        "Thông báo" -> ReelToggle("Thông báo cập nhật phim", state.noticesEnabled, state::setNotifications)
        "Sửa thẻ thành viên" -> {
            var draft by rememberSaveable { mutableStateOf(data.name) }
            ReelField(draft, { draft = it.take(28) }, "Tên thành viên") { data.rename(draft) }
            ReelAction("Lưu tên", strong = true) { data.rename(draft) }
        }
        "Thông tin ứng dụng" -> {
            CineText("CineHub · Mochy Rebuild", style = ReelType.cell)
            Muted("Danh mục và lịch sử xem được lưu trên thiết bị. Trình phát hiện mô phỏng tiến độ.")
            Muted("Ảnh phim từ Wikimedia Commons và Blender Foundation · Ghi công trong tài liệu thiết kế.")
        }
        "Thể loại yêu thích" -> {
            val favoriteFilms = MockCatalog.films.filter { it.id in state.favorites }
            if (favoriteFilms.isEmpty()) Muted("Lưu phim yêu thích để tổng hợp theo thể loại.")
            favoriteFilms.groupingBy { it.genre }.eachCount().entries.sortedByDescending { it.value }.forEach { (genre, count) ->
                CineText("$genre · $count phim", style = ReelType.cell)
            }
        }
        else -> {
            val entries = if (page.title == "Bộ sưu tập của tôi") data.collection.mapNotNull(MockCatalog::byId)
                else categoryFilms(page.title)
            if (entries.isEmpty()) Muted("Mở phim và bật Lưu vào bộ sưu tập để thêm vào đây.")
            entries.forEach { title ->
                val key = "collection-${title.id}"
                FilmLine(title, key) { open(title, key) }
            }
        }
    }
}

@Composable
private fun CineHubVideo(item: Viewing, state: PrototypeState) {
    val colors = LocalCineColors.current
    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(ArtworkShape).background(Color.Black), contentAlignment = Alignment.Center) {
        MovieFrame(item.film, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = .22f)))
        Box(Modifier.size(59.dp).clip(CircleShape).background(Color(0xD9222222)), contentAlignment = Alignment.Center) {
            ReelIcon(if (state.playing) R.drawable.ic_pause else R.drawable.ic_play, if (state.playing) "Tạm dừng" else "Phát", state::togglePlay)
        }
    }
    CineText(item.film.title, style = ReelType.section)
    Muted(if (item.film.episodes > 1) "Tập ${item.episode} · ${state.quality} · Mô phỏng" else "${state.quality} · Mô phỏng")
    CineSlider("Thanh tiến trình xem", item.position, state::seek, range = 0f..state.duration().toFloat())
    CineText("${item.position.toInt() / 60} / ${item.film.minutes} phút", style = ReelType.fine, color = colors.onSurfaceVariant)
}

@Composable
private fun MovieFrame(film: Film, modifier: Modifier) {
    val still = when {
        film.id == "general" -> R.drawable.v3_general_frame
        film.backdrop != film.poster -> film.backdrop
        else -> null
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (still != null) Art(still, Modifier.fillMaxSize())
        else androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(movieArt(film)), film.title,
            Modifier.fillMaxHeight().aspectRatio(.69f), contentScale = androidx.compose.ui.layout.ContentScale.Fit)
    }
}

@Composable
private fun MiniVideo(item: Viewing, state: PrototypeState, expand: () -> Unit) {
    val colors = LocalCineColors.current
    Column(Modifier.fillMaxWidth().widthIn(max = 486.dp).clip(ArtworkShape).background(colors.surfaceContainer)) {
        Row(Modifier.height(53.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).fillMaxHeight().reelPress("Mở trình phát thu nhỏ", action = expand),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MovieFrame(item.film, Modifier.size(65.dp, 39.dp).clip(ArtworkShape).background(Color.Black))
                Column {
                    CineText(item.film.title, style = ReelType.cell, maxLines = 1)
                    Muted(if (item.film.episodes > 1) "Tập ${item.episode}" else "Đang xem")
                }
            }
            ReelIcon(if (state.playing) R.drawable.ic_pause else R.drawable.ic_play, if (state.playing) "Tạm dừng" else "Phát", state::togglePlay)
            ReelIcon(R.drawable.ic_close, "Đóng trình phát thu nhỏ", state::close)
        }
        CineProgress(item.progress, Modifier.fillMaxWidth())
    }
}
