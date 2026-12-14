package com.example.cinehub.stitch

import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.Keep
import androidx.annotation.OptIn
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import com.example.cinehub.BuildConfig
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastOptions
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.CastState
import com.google.android.gms.cast.framework.CastStateListener
import com.google.android.gms.cast.framework.OptionsProvider
import com.google.android.gms.cast.framework.SessionProvider
import com.google.android.gms.cast.framework.SessionManagerListener
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

@Keep
class CineCastOptionsProvider : OptionsProvider {
    override fun getCastOptions(context: Context): CastOptions = CastOptions.Builder()
        .setReceiverApplicationId(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)
        .setStopReceiverApplicationWhenEndingSession(true)
        .setSessionTransferEnabled(Build.VERSION.SDK_INT >= 37)
        .setRemoteToLocalEnabled(true)
        .setShowSystemOutputSwitcherOnCastIconClick(Build.VERSION.SDK_INT >= 37)
        .build()

    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider> = emptyList()
}

internal fun castMediaItem(title: Title, episode: Int?, source: PlaybackSource?): MediaItem? {
    if (source == null || !source.sourceId.startsWith(KkPhimSourcePrefix) ||
        source.mimeType != MimeTypes.APPLICATION_M3U8) return null
    val url = kkPhimHlsUrl(source.uri) ?: return null
    val entry = title.episodes.firstOrNull { candidate ->
        (episode == null || candidate.number == episode) && candidate.servers.any {
            it.name == source.serverLabel && kkPhimHlsUrl(it.hlsUrl) == url
        }
    } ?: return null
    val artwork = approvedHttps(title.posterUrl) ?: approvedHttps(title.backdropUrl)
    val metadata = MediaMetadata.Builder().setTitle(title.name)
        .setSubtitle(listOfNotNull(entry.title, source.serverLabel).joinToString(" · "))
        .setArtworkUri(artwork?.let(Uri::parse))
        .build()
    return MediaItem.Builder().setMediaId(source.sourceId).setUri(url)
        .setMimeType(MimeTypes.APPLICATION_M3U8).setMediaMetadata(metadata).build()
}

internal data class CastEpisode(val number: Int, val source: PlaybackSource)

internal fun neighboringCastEpisode(title: Title, current: Int, server: String, forward: Boolean): CastEpisode? {
    val episodes = if (forward) title.episodes.iterator() else title.episodes.asReversed().iterator()
    return episodes.asSequence()
        .filter { if (forward) it.number > current else it.number < current }
        .firstNotNullOfOrNull { episode ->
            kkPhimPlaybackOptions(title, episode).firstOrNull { it.serverLabel == server }
                ?.let { CastEpisode(episode.number, it) }
        }
}

@OptIn(UnstableApi::class)
internal class CineCast(
    private val context: CastContext,
    private val update: () -> Unit,
    private val reportIssue: (CastIssue) -> Unit,
) : SessionAvailabilityListener, CastStateListener {
    // The remote-only CastPlayer constructor lets the playback session reject non-HLS transfers.
    @Suppress("DEPRECATION")
    val player = CastPlayer(context)
    val routesAvailable: Boolean get() = context.castState != CastState.NO_DEVICES_AVAILABLE
    @Suppress("DEPRECATION")
    val connected: Boolean get() = !suspended && !disconnecting && player.isCastSessionAvailable
    val deviceName: String? get() = context.sessionManager.currentCastSession?.castDevice?.friendlyName
    private var suspended = false
    private var disconnecting = false
    private val sessions = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) = reset()
        override fun onSessionStarted(session: CastSession, sessionId: String) = update()
        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) {
            reset()
            update()
        }
        override fun onSessionStartFailed(session: CastSession, error: Int) = fail(CastIssue.ConnectionFailed)
        override fun onSessionResumeFailed(session: CastSession, error: Int) = fail(CastIssue.DeviceLost)
        override fun onSessionSuspended(session: CastSession, reason: Int) = fail(CastIssue.DeviceLost)
        override fun onSessionEnding(session: CastSession) = Unit
        override fun onSessionEnded(session: CastSession, error: Int) {
            if (error != 0) fail(CastIssue.DeviceLost)
            reset()
        }
    }

    private fun reset() {
        suspended = false
        disconnecting = false
    }

    private fun fail(issue: CastIssue) {
        if (suspended || disconnecting) return
        suspended = true
        reportIssue(issue)
        update()
    }

    init {
        context.addCastStateListener(this)
        player.setSessionAvailabilityListener(this)
        context.sessionManager.addSessionManagerListener(sessions, CastSession::class.java)
    }

    override fun onCastStateChanged(state: Int) = update()
    override fun onCastSessionAvailable() = update()
    override fun onCastSessionUnavailable() = update()

    fun disconnect() {
        val manager = context.sessionManager
        if (manager.currentCastSession == null) return
        disconnecting = true
        update()
        manager.endCurrentSession(true)
    }

    fun stop() {
        if (connected && player.currentMediaItem?.mediaId?.startsWith(KkPhimSourcePrefix) == true) {
            player.stop()
            player.clearMediaItems()
        }
    }

    fun release() {
        context.removeCastStateListener(this)
        context.sessionManager.removeSessionManagerListener(sessions, CastSession::class.java)
        player.setSessionAvailabilityListener(null)
        player.release()
    }
}

internal enum class CastIssue { ConnectionFailed, DeviceLost }

private val castCorsClient by lazy {
    OkHttpClient.Builder().followRedirects(false).followSslRedirects(false)
        .callTimeout(5, TimeUnit.SECONDS).build()
}

internal fun isCastCorsHeaderMissing(source: PlaybackSource): Boolean {
    if (!BuildConfig.DEBUG) return false
    val url = kkPhimHlsUrl(source.uri)?.toHttpUrl() ?: return false
    val request = Request.Builder().url(url).head().header("Origin", "https://www.gstatic.com").build()
    return try {
        castCorsClient.newCall(request).execute().use { response ->
            val present = !response.header("Access-Control-Allow-Origin").isNullOrBlank()
            Log.d("CineHubCast", "HEAD ${url.host} HTTP ${response.code}; ACAO present=$present")
            !present
        }
    } catch (_: IOException) {
        Log.d("CineHubCast", "HEAD ${url.host}: unavailable")
        false
    }
}
