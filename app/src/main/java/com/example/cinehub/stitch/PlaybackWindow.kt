package com.example.cinehub.stitch

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/** The activity owns all fullscreen changes, independently of animated destinations. */
internal class PlaybackWindow(private val activity: Activity) {
    private val window = activity.window
    private val bars = WindowCompat.getInsetsController(window, window.decorView)
    private val defaultBarsBehavior = bars.systemBarsBehavior
    private val audio = activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var playerActive = false
    private var fullscreen: Boolean? = null
    private var originalBrightness: Float? = null

    fun apply(player: Boolean = false, full: Boolean = false, light: Boolean = false, darkStatus: Boolean = false) {
        if (player && !playerActive) originalBrightness = window.attributes.screenBrightness
        if (!player && playerActive) restoreBrightness()
        playerActive = player

        val immersive = player && full
        if (fullscreen != immersive) {
            fullscreen = immersive
            activity.requestedOrientation = if (immersive) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            if (immersive) {
                bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                bars.systemBarsBehavior = defaultBarsBehavior
                bars.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        bars.isAppearanceLightStatusBars = light && !player && !darkStatus
        bars.isAppearanceLightNavigationBars = light && !player
    }

    fun brightness(): Float {
        val windowValue = window.attributes.screenBrightness
        return if (windowValue >= 0f) windowValue else
            (Settings.System.getInt(activity.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f).coerceIn(0f, 1f)
    }

    fun setBrightness(fraction: Float): Float {
        if (!playerActive) return brightness()
        val value = fraction.coerceIn(.01f, 1f)
        if (kotlin.math.abs(window.attributes.screenBrightness - value) > .005f) {
            window.attributes = window.attributes.apply { screenBrightness = value }
        }
        return value
    }

    private fun restoreBrightness() {
        originalBrightness?.let { previous ->
            window.attributes = window.attributes.apply { screenBrightness = previous }
        }
        originalBrightness = null
    }

    fun volume(): Float = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() /
        audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    fun setVolume(fraction: Float): Float {
        if (!playerActive || audio.isVolumeFixed) return volume()
        val stream = AudioManager.STREAM_MUSIC
        val min = if (Build.VERSION.SDK_INT >= 28) audio.getStreamMinVolume(stream) else 0
        val max = audio.getStreamMaxVolume(stream)
        val value = kotlin.math.round(fraction.coerceIn(0f, 1f) * max).toInt().coerceIn(min, max)
        if (value != audio.getStreamVolume(stream)) {
            try {
                // Android retains control of device policy and safe-volume limits.
                audio.setStreamVolume(stream, value, 0)
            } catch (_: SecurityException) {
                // Some device policies disallow changes from this activity.
            }
        }
        return volume()
    }

    fun close() {
        restoreBrightness()
        bars.systemBarsBehavior = defaultBarsBehavior
        bars.show(WindowInsetsCompat.Type.systemBars())
    }
}
