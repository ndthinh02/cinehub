package com.example.cinehub

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.delay
import com.example.cinehub.ui.design.*
import com.example.cinehub.ui.screens.*

class MainActivity : ComponentActivity() {
    private lateinit var prototype: PrototypeState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        prototype = PrototypeState(getSharedPreferences("cinehub_prototype", MODE_PRIVATE))
        val launching = savedInstanceState == null
        setContent { CineApp(prototype, this, launching) }
    }

    override fun onStop() {
        if (::prototype.isInitialized) {
            if (prototype.playing) prototype.togglePlay()
            prototype.commit()
        }
        super.onStop()
    }
}

internal typealias OpenFilm = (Film, String) -> Unit
internal typealias StartFilm = (Film, Int?, Boolean) -> Unit
private val tabs = listOf(
    CineNavItem("home", "Trang chủ", R.drawable.ic_home), CineNavItem("explore", "Khám phá", R.drawable.ic_compass),
    CineNavItem("search", "Tìm kiếm", R.drawable.ic_search), CineNavItem("library", "Thư viện", R.drawable.ic_library),
)

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun CineApp(state: PrototypeState, activity: MainActivity, launching: Boolean) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "splash"
    val film = entry?.arguments?.getString("film")?.let(MockCatalog::byId)
    val immersive = route == "player" && state.active != null
    val ambient = if (immersive) state.active?.film else film

    val play: StartFilm = { title, episode, trailer ->
        state.open(title, episode, trailer)
        nav.navigate("player") { launchSingleTop = true }
    }
    val detail: OpenFilm = { title, source ->
        nav.navigate("detail/${title.id}/$source") { launchSingleTop = true }
    }
    fun minimize() {
        state.minimize()
        nav.popBackStack()
    }
    fun selectTab(tab: String) {
        if (tab == route) return
        nav.navigate(tab) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    var exploreCategory by remember { mutableStateOf<String?>(null) }
    var exploreRequest by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.playing) {
        if (!state.playing) return@LaunchedEffect
        var ticks = 0
        while (state.playing) {
            delay(500)
            val active = state.active ?: break
            state.seek(active.position + state.speed * .5f)
            if (++ticks % 20 == 0 || !state.playing) state.commit()
        }
    }
    LaunchedEffect(route, state.active) {
        if (route == "player" && state.active == null) nav.popBackStack()
    }
    LaunchedEffect(route) {
        if (route != "player" && state.active != null && !state.collapsed) state.minimize()
    }
    DisposableEffect(immersive) {
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (immersive) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (immersive) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    CineTheme(state.look, ambient?.tint) {
        val colors = LocalCineColors.current
        val motion = LocalCineMotion.current
        SideEffect {
            val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            val light = !immersive && colors.background.luminance() > .5f
            bars.isAppearanceLightStatusBars = light
            bars.isAppearanceLightNavigationBars = light
        }
        val tabRoute = tabs.any { it.route == route }
        val backdrop = rememberCineGlassBackdrop(tabRoute && state.look.blur > 0f)
        val showMini = !immersive && route != "splash" && state.active != null && state.collapsed
        val inset = when {
            tabRoute && showMini -> 142.dp
            tabRoute -> 76.dp
            showMini -> 68.dp
            else -> 0.dp
        }
        SharedTransitionLayout(Modifier.fillMaxSize().background(colors.background)) {
            CompositionLocalProvider(LocalShared provides this) {
                Box(Modifier.fillMaxSize()) {
                    NavHost(
                        nav, if (launching) "splash" else "home",
                        modifier = (backdrop?.run { Modifier.capture() } ?: Modifier).fillMaxSize().then(
                            if (immersive) Modifier else Modifier.statusBarsPadding().navigationBarsPadding()
                        ),
                        enterTransition = { fadeIn(motion.ease(220)) },
                        exitTransition = { fadeOut(motion.ease(170)) },
                        popEnterTransition = { fadeIn(motion.ease(200)) },
                        popExitTransition = { fadeOut(motion.ease(190)) },
                    ) {
                        composable("splash") {
                            SplashScreen()
                            LaunchedEffect(Unit) {
                                delay(motion.ms(560).toLong())
                                nav.navigate("home") { popUpTo("splash") { inclusive = true } }
                            }
                        }
                        composable("home") {
                            CompositionLocalProvider(LocalTransition provides this) {
                                HomeScreen(state.history, inset, detail, play, { category ->
                                    exploreCategory = category
                                    exploreRequest++
                                    selectTab("explore")
                                }, { nav.navigate("notifications") }, { nav.navigate("settings") },
                                    unread = state.noticesEnabled && state.notices.any { it.id !in state.read })
                            }
                        }
                        composable("explore") {
                            CompositionLocalProvider(LocalTransition provides this) {
                                ExploreScreen(inset, exploreCategory, exploreRequest, detail)
                            }
                        }
                        composable("search") {
                            CompositionLocalProvider(LocalTransition provides this) { SearchScreen(state, inset, detail) }
                        }
                        composable("library") {
                            CompositionLocalProvider(LocalTransition provides this) {
                                LibraryScreen(state, inset, detail, play) { nav.navigate("settings") }
                            }
                        }
                        composable("detail/{film}/{source}") { target ->
                            val movie = target.arguments?.getString("film")?.let(MockCatalog::byId)
                            if (movie != null) CompositionLocalProvider(LocalTransition provides this) {
                                DetailScreen(movie, target.arguments?.getString("source"), state, inset, detail, play) { nav.popBackStack() }
                            }
                        }
                        composable("player") {
                            CompositionLocalProvider(LocalTransition provides this) {
                                PlayerScreen(state, onMinimize = ::minimize, onClose = { state.close(); nav.popBackStack() })
                            }
                        }
                        composable("notifications") {
                            CompositionLocalProvider(LocalTransition provides this) {
                                NotificationsScreen(state, inset, detail) { nav.popBackStack() }
                            }
                        }
                        composable("settings") {
                            SettingsScreen(state, inset, { nav.popBackStack() }, { nav.navigate("appearance") })
                        }
                        composable("appearance") {
                            AppearanceScreen(state.look, state::updateLook, inset) { nav.popBackStack() }
                        }
                    }
                    Column(
                        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding()
                            .widthIn(max = 540.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnimatedVisibility(showMini, enter = fadeIn(motion.ease()) + expandVertically(motion.ease()),
                            exit = fadeOut(motion.ease()) + shrinkVertically(motion.ease())) {
                            CompositionLocalProvider(LocalTransition provides this) {
                                val item = state.active
                                if (item != null) MiniPlayer(item, state.playing, state::togglePlay, state::close) {
                                    state.expand()
                                    nav.navigate("player") { launchSingleTop = true }
                                }
                            }
                        }
                        if (tabRoute) CineNavBar(tabs, route, backdrop, ::selectTab)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SplashScreen(animate: Boolean = true) {
    val motion = LocalCineMotion.current
    var launched by remember { mutableStateOf(!animate || motion.reduced) }
    LaunchedEffect(Unit) { launched = true }
    val size by animateFloatAsState(if (launched) 1f else .91f, motion.settle(), label = "Wordmark")
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CineWordmark(Modifier.graphicsLayer { scaleX = size; scaleY = size })
    }
}

