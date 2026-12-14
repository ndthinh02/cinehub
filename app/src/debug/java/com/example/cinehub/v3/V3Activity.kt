package com.example.cinehub.v3

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.cinehub.Film
import com.example.cinehub.MockCatalog
import com.example.cinehub.PrototypeState
import com.example.cinehub.ui.design.*
import com.example.cinehub.ui.screens.PlayerScreen
import kotlinx.coroutines.delay

class V3Activity : ComponentActivity() {
    private lateinit var state: PrototypeState

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        state = PrototypeState(getSharedPreferences("cinehub_prototype", MODE_PRIVATE))
        val start = Concept.entries.firstOrNull { it.name.equals(intent.getStringExtra("concept"), ignoreCase = true) } ?: Concept.A
        setContent { V3App(start, state, this) }
    }

    override fun onStop() {
        if (state.playing) state.togglePlay()
        state.commit()
        super.onStop()
    }
}

internal enum class Concept(val title: String, val filmId: String) {
    A("Cinematic Immersive", "general"),
    B("Mochy Inspired Adaptive Glass", "sintel"),
    C("Minimal Premium", "metropolis");
    val feature: Film get() = requireNotNull(MockCatalog.byId(filmId))
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun V3App(start: Concept, state: PrototypeState, activity: V3Activity) {
    var concept by rememberSaveable { mutableStateOf(start) }
    var picker by rememberSaveable { mutableStateOf(false) }
    var stagedId by rememberSaveable(concept) { mutableStateOf(concept.filmId) }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val currentFilm = entry?.arguments?.getString("film")?.let(MockCatalog::byId)
    val playingFullScreen = route == "play" && state.active != null
    val topLevel = route == "home" || route == "explore"
    val mini = state.active?.takeIf { state.collapsed && !playingFullScreen }
    val artwork = currentFilm ?: MockCatalog.byId(stagedId) ?: concept.feature
    val navigate: (String) -> Unit = {
        if (route != it) nav.navigate(it) {
            popUpTo("home") { saveState = true }
            restoreState = true
            launchSingleTop = true
        }
    }
    val open: OpenV3Film = { film, source -> nav.navigate("film/${film.id}/$source") }
    val play: PlayV3Film = { film, episode, trailer ->
        state.open(film, episode, trailer)
        nav.navigate("play") { launchSingleTop = true }
    }

    LaunchedEffect(state.playing) {
        while (state.playing) {
            delay(500)
            val view = state.active ?: break
            state.seek(view.position + state.speed / 2f)
            if (!state.playing) state.commit()
        }
    }
    LaunchedEffect(route) {
        if (route != "play" && state.active != null && !state.collapsed) state.minimize()
    }
    DisposableEffect(playingFullScreen) {
        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        bars.isAppearanceLightStatusBars = false
        bars.isAppearanceLightNavigationBars = false
        if (playingFullScreen) {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (playingFullScreen) {
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                bars.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    V3Theme(state.look, concept, artwork) {
        val motion = LocalCineMotion.current
        val colors = LocalCineColors.current
        val glass = rememberCineGlassBackdrop(concept == Concept.B && topLevel && state.look.blur > 0f)
        val inset = when {
            playingFullScreen -> 0.dp
            topLevel && concept != Concept.C -> (if (mini != null) 132 else 74).dp
            mini != null -> 66.dp
            else -> 16.dp
        }
        SharedTransitionLayout(Modifier.fillMaxSize().background(colors.background)) {
            CompositionLocalProvider(LocalShared provides this) {
                Box(Modifier.fillMaxSize()) {
                    NavHost(
                        nav, "home", modifier = (glass?.run { Modifier.capture() } ?: Modifier).fillMaxSize(),
                        enterTransition = { fadeIn(motion.ease(240)) },
                        exitTransition = { fadeOut(motion.ease(185)) },
                        popEnterTransition = { fadeIn(motion.ease(210)) },
                        popExitTransition = { fadeOut(motion.ease(150)) },
                    ) {
                        composable("home") {
                            CompositionLocalProvider(LocalTransition provides this) {
                                when (concept) {
                                    Concept.A -> ImmersiveHome(inset, open, navigate, { picker = true })
                                    Concept.B -> GlassHome(inset, open, { picker = true }) { stagedId = it.id }
                                    Concept.C -> IndexHome(inset, open, navigate, { picker = true })
                                }
                            }
                        }
                        composable("explore") {
                            CompositionLocalProvider(LocalTransition provides this) {
                                Discover(concept, inset, open, navigate, { picker = true })
                            }
                        }
                        composable("film/{film}/{source}") { target ->
                            val title = target.arguments?.getString("film")?.let(MockCatalog::byId)
                            val source = target.arguments?.getString("source").orEmpty()
                            if (title != null) CompositionLocalProvider(LocalTransition provides this) {
                                V3Detail(concept, title, source, state, inset, open, play, { nav.popBackStack() })
                            }
                        }
                        composable("play") {
                            PlayerScreen(state, { state.minimize(); nav.popBackStack() }, { state.close(); nav.popBackStack() })
                        }
                    }
                    Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (mini != null) Box(Modifier.padding(horizontal = 18.dp)) {
                            ResumeFilmStrip(mini, state.playing, state::togglePlay, state::close) {
                                state.expand()
                                nav.navigate("play") { launchSingleTop = true }
                            }
                        }
                        if (topLevel && concept != Concept.C) V3BottomNav(concept, route, glass, navigate)
                    }
                    if (picker) CineSheet("Chọn concept", { picker = false }) {
                        Concept.entries.forEach { candidate ->
                            CineChoiceRow(candidate.title, candidate == concept) {
                                picker = false
                                if (concept != candidate) {
                                    concept = candidate
                                    nav.popBackStack("home", inclusive = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

