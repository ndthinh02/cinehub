package com.example.cinehub

import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.flowWithLifecycle
import com.example.cinehub.stitch.Appearance
import com.example.cinehub.stitch.AppearanceStore
import com.example.cinehub.stitch.CineHubApp
import com.example.cinehub.stitch.CatalogModel
import com.example.cinehub.stitch.CineHubTheme
import com.example.cinehub.stitch.CineSpace
import com.example.cinehub.stitch.CineType
import com.example.cinehub.stitch.Icon
import com.example.cinehub.stitch.LocalCinePalette
import com.example.cinehub.stitch.LocalCineMotion
import com.example.cinehub.stitch.MotionTime
import com.example.cinehub.stitch.OnboardingScreen
import com.example.cinehub.stitch.PlaybackWindow
import com.example.cinehub.stitch.PlayerModel
import com.example.cinehub.stitch.Text
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import java.io.IOException

class MainActivity : FragmentActivity() {
    private lateinit var playbackWindow: PlaybackWindow
    private lateinit var playerModel: PlayerModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        playerModel = ViewModelProvider(this)[PlayerModel::class.java]
        playbackWindow = PlaybackWindow(this).also { controller ->
            val active = playerModel.session
            controller.apply(player = active != null && !active.status.error, full = active?.fullscreen == true)
        }
        val catalogs = ViewModelProvider(this)[CatalogModel::class.java]
        val store = AppearanceStore(this)
        val preferencesFlow = store.preferences.flowWithLifecycle(lifecycle, Lifecycle.State.STARTED)
        setContent {
            val preferences by preferencesFlow.collectAsState(initial = null, context = Dispatchers.Main.immediate)
            val catalog by catalogs.catalog.collectAsState(context = Dispatchers.Main.immediate)
            val scope = rememberCoroutineScope()
            var saveError by remember { mutableStateOf(false) }
            var continueThisSession by rememberSaveable { mutableStateOf(false) }
            var startupFinished by rememberSaveable { mutableStateOf(savedInstanceState != null) }
            CineHubTheme(preferences?.appearance ?: Appearance()) {
                val value = preferences
                val palette = LocalCinePalette.current
                val motion = LocalCineMotion.current
                LaunchedEffect(value != null, motion.enabled) {
                    if (value != null && !startupFinished) {
                        if (motion.enabled) delay(MotionTime.Fast.toLong())
                        startupFinished = true
                    }
                }
                Box(Modifier.fillMaxSize()) {
                    if (value != null && !value.onboardingComplete && !continueThisSession) {
                        SideEffect {
                            playbackWindow.apply(light = palette.light, darkStatus = true)
                        }
                        OnboardingScreen(catalog.featured.firstOrNull()?.backdrop?.takeIf { it != 0 }) {
                            scope.launch {
                                try {
                                    store.completeOnboarding()
                                } catch (_: IOException) {
                                    continueThisSession = true
                                }
                            }
                        }
                    } else if (value != null) {
                        CineHubApp(playbackWindow, playerModel, catalogs, catalog, value.appearance, value.player, saveError,
                            updatePlayer = { change ->
                                scope.launch {
                                    try {
                                        store.updatePlayer(change)
                                        saveError = false
                                    } catch (_: IOException) { saveError = true }
                                }
                            }, update = { change ->
                            scope.launch {
                                try {
                                    store.update(change)
                                    saveError = false
                                } catch (_: IOException) {
                                    saveError = true
                                }
                            }
                        }, openPictureInPicture = if (supportsPictureInPicture()) ::openPictureInPicture else null)
                    }
                    AnimatedVisibility(value == null || !startupFinished,
                        enter = EnterTransition.None,
                        exit = if (motion.enabled) fadeOut(motion.tweenSpec(MotionTime.Fast)) else ExitTransition.None) {
                        SplashLogo()
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        playerModel.setForeground(true)
    }

    override fun onStop() {
        playerModel.setForeground(false)
        super.onStop()
    }

    override fun onDestroy() {
        playbackWindow.close()
        super.onDestroy()
    }

    private fun supportsPictureInPicture() = Build.VERSION.SDK_INT >= 26 &&
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    private fun openPictureInPicture() {
        if (Build.VERSION.SDK_INT >= 26 && playerModel.session?.status?.playing == true && !isInPictureInPictureMode) {
            runCatching { enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build()) }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        playerModel.pictureInPicture = isInPictureInPictureMode
    }
}

@androidx.compose.runtime.Composable
private fun SplashLogo() {
    val palette = LocalCinePalette.current
    val motion = LocalCineMotion.current
    val scale = remember { Animatable(if (motion.enabled) .94f else 1f) }
    LaunchedEffect(motion.enabled) {
        scale.animateTo(1f, motion.tweenSpec(MotionTime.Slow))
    }
    Box(Modifier.fillMaxSize().background(palette.surfaces.background), contentAlignment = Alignment.Center) {
        Row(Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            Icon(R.drawable.ic_logo, palette.accent)
            Text("CINEHUB", CineType.wordmark)
        }
    }
}
