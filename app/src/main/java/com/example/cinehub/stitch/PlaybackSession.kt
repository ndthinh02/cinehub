package com.example.cinehub.stitch

import android.app.Application
import android.content.Context
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import com.example.cinehub.BuildConfig
import com.google.android.gms.cast.framework.CastContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class SubtitleSource(val uri: String, val language: String, val label: String)
internal data class SeekPreviewSource(val assetDirectory: String, val intervalSeconds: Int)
internal data class PlaybackSource(
    val uri: String,
    val subtitles: List<SubtitleSource> = emptyList(),
    val testMedia: Boolean = false,
    val seekPreview: SeekPreviewSource? = null,
    val sourceId: String = if (testMedia) "cinehub-local-test" else "approved",
    val mimeType: String? = null,
    val serverLabel: String? = null,
)

@androidx.annotation.OptIn(UnstableApi::class)
internal class PlayerModel(app: Application) : AndroidViewModel(app) {
    var pictureInPicture by mutableStateOf(false)
    var session by mutableStateOf<PlaybackSession?>(null)
        private set
    private var activeRoute: String? = null
    private var foreground = false
    private var cast: CineCast? = null
    private var castStarting = false
    private var cleared = false
    private var castUpdates: Job? = null
    private var checkCors: Job? = null
    val castDevices by lazy { CastDeviceRepository(app, viewModelScope) }

    fun disconnectCast() = cast?.disconnect()

    fun ownedSession(route: String): PlaybackSession? = session?.takeIf { activeRoute == route }

    fun open(route: String, source: PlaybackSource?, startAt: Long = 0, settings: PlayerSettings = PlayerSettings(),
             castItem: MediaItem? = null, autoplay: Boolean = false,
             writeProgress: (suspend (WatchProgress) -> Unit)? = null) {
        if (activeRoute == route) return
        val keepFullscreen = session?.fullscreen == true
        clearSession()
        activeRoute = route
        session = PlaybackSession(getApplication(), source, startAt, settings, castItem) { progress ->
            if (writeProgress != null) writes.trySend { writeProgress(progress) }
        }.also {
            it.fullscreen = keepFullscreen
            it.updateForeground(foreground)
            it.showCastAction = cast != null
        }
        if (cast?.connected == true) {
            syncCast(autoplay)
        } else if (autoplay && foreground) {
            session?.togglePlay()
        }
        session?.let(::checkCastCors)
        initializeCast()
    }

    private fun initializeCast() {
        if (castStarting || cast != null || cleared) return
        castStarting = true
        val app = getApplication<Application>()
        val executor = ContextCompat.getMainExecutor(app)
        runCatching { CastContext.getSharedInstance(app, executor) }
            .onFailure { castStarting = false }
            .getOrNull()?.addOnCompleteListener(executor) { task ->
                castStarting = false
                if (!cleared && task.isSuccessful) {
                    cast = runCatching {
                        CineCast(task.result, update = { syncCast() }, reportIssue = { issue -> session?.castIssue = issue })
                    }.getOrNull()
                    syncCast()
                }
            }
    }

    private fun syncCast(playWhenReady: Boolean? = null) {
        val activeCast = cast ?: return
        val playback = session ?: return
        playback.showCastAction = true
        playback.castRoutesAvailable = activeCast.routesAvailable
        if (!activeCast.connected) {
            playback.resumeLocally()
            castUpdates?.cancel()
            castUpdates = null
            return
        }
        if (!playback.canCast) {
            if (playWhenReady == true && foreground) playback.togglePlay()
            return
        }
        if (!playback.transferToCast(activeCast.player, activeCast.deviceName, playWhenReady)) return
        castUpdates = viewModelScope.launch {
            while (playback.isCasting) {
                playback.updatePosition()
                delay(if (playback.foreground) 220 else 2_000)
            }
        }
    }

    private fun checkCastCors(playback: PlaybackSession) {
        if (!BuildConfig.DEBUG || !playback.canCast) return
        val source = playback.source ?: return
        checkCors = viewModelScope.launch {
            val missing = withContext(Dispatchers.IO) { isCastCorsHeaderMissing(source) }
            if (session === playback) playback.castCorsWarning = missing
        }
    }

    fun setForeground(value: Boolean) {
        foreground = value
        session?.updateForeground(value)
    }

    fun leave() {
        activeRoute = null
        val wasCasting = session?.isCasting == true
        clearSession()
        if (wasCasting) cast?.stop()
    }

    private fun cancelCastJobs() {
        castUpdates?.cancel()
        checkCors?.cancel()
        castUpdates = null
        checkCors = null
    }

    private fun clearSession() {
        cancelCastJobs()
        session?.release()
        session = null
    }

    override fun onCleared() {
        cleared = true
        leave()
        cast?.release()
        cast = null
    }

    private companion object {
        val writes = Channel<suspend () -> Unit>(Channel.UNLIMITED)
        init {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                for (write in writes) runCatching { write() }
            }
        }
    }
}

internal data class PlaybackStatus(
    val played: Boolean = false,
    val playing: Boolean = false,
    val requestedPlay: Boolean = false,
    val buffering: Boolean = false,
    val duration: Long = 0L,
    val seekable: Boolean = false,
    val speed: Float = 1f,
    val resolution: String? = null,
    val tracks: Tracks = Tracks.EMPTY,
    val error: Boolean = false,
    val ended: Boolean = false,
)

internal data class MediaTrack(val group: Tracks.Group, val index: Int, val label: String) {
    val selected: Boolean get() = group.isTrackSelected(index)
}

@androidx.annotation.OptIn(UnstableApi::class)
internal class PlaybackSession(context: Context, val source: PlaybackSource?, private val startAt: Long = 0,
                               private val settings: PlayerSettings = PlayerSettings(),
                               private val castItem: MediaItem? = null, private val checkpoint: (WatchProgress) -> Unit = {}) {
    val localEngine: ExoPlayer? = source?.let { makePlayer(context, it) }
    private var castEngine by mutableStateOf<Player?>(null)
    val engine: Player? get() = castEngine ?: localEngine
    val canCast get() = castItem != null && localEngine != null
    val isCasting get() = castEngine != null
    var castRoutesAvailable by mutableStateOf(false)
    var showCastAction by mutableStateOf(false)
    var castIssue by mutableStateOf<CastIssue?>(null)
    var castDevice by mutableStateOf<String?>(null)
        private set
    var castCorsWarning by mutableStateOf(false)
    private var castPlayIntent = false
    private var castPosition = 0L
    var status by mutableStateOf(PlaybackStatus())
        private set
    var position by mutableLongStateOf(0L)
        private set
    var fullscreen by mutableStateOf(false)
    var controls by mutableStateOf(true)
    var locked by mutableStateOf(false)
    var fill by mutableStateOf(false)
    var foreground by mutableStateOf(false)
        private set
    private var resumePlayback = false
    private var released = false
    private var lastWrite = 0L
    private var lastProgress: WatchProgress? = null
    private val viewingTime = ActiveViewingTime()
    val isReleased get() = released
    private val outputSession = if (Build.VERSION.SDK_INT >= 37 && canCast) {
        MediaSession(context, "CineHubPlayer").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() { if (!status.requestedPlay) togglePlay() }
                override fun onPause() { if (status.requestedPlay) engine?.pause() }
                override fun onSeekTo(pos: Long) { seekTo(pos) }
            })
            isActive = true
        }
    } else null

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (released || engine !== player || !ownsMedia(player)) return
            if (player === castEngine) {
                castPlayIntent = player.playWhenReady
                castPosition = player.currentPosition.coerceAtLeast(0)
            }
            viewingTime.update(player.isPlaying, SystemClock.elapsedRealtime())
            if (player.playerError != null) {
                fullscreen = false
                locked = false
                controls = true
                resumePlayback = false
                player.pause()
            }
            status = status.copy(
                playing = player.isPlaying,
                requestedPlay = player.playWhenReady && player.playbackState != Player.STATE_ENDED,
                buffering = player.playbackState == Player.STATE_BUFFERING,
                duration = player.duration.coerceAtLeast(0),
                seekable = player.isCurrentMediaItemSeekable && player.duration > 0,
                speed = player.playbackParameters.speed,
                resolution = player.videoSize.height.takeIf { it > 0 }?.let { "${it}p" },
                tracks = player.currentTracks,
                error = player.playerError != null,
                ended = player.playbackState == Player.STATE_ENDED,
            )
            updatePosition()
            updateOutputSession()
            if (events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED) && !player.playWhenReady) saveProgress()
            if (player.playbackState == Player.STATE_ENDED) saveProgress()
        }
    }

    init {
        localEngine?.addListener(listener)
        updateOutputSession()
    }

    private fun updateOutputSession() {
        val session = outputSession ?: return
        session.isActive = !isCasting
        if (isCasting) return
        val playbackState = when {
            status.buffering -> PlaybackState.STATE_BUFFERING
            status.playing -> PlaybackState.STATE_PLAYING
            else -> PlaybackState.STATE_PAUSED
        }
        val actions = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE
        session.setPlaybackState(PlaybackState.Builder()
            .setActions(if (status.seekable) actions or PlaybackState.ACTION_SEEK_TO else actions)
            .setState(playbackState, position, if (status.playing) status.speed else 0f)
            .build())
    }

    private fun ownsMedia(player: Player): Boolean =
        player !== castEngine || player.currentMediaItem?.mediaId == castItem?.mediaId

    fun transferToCast(remote: Player, deviceName: String?, desiredPlay: Boolean?): Boolean {
        val local = localEngine ?: return false
        val item = castItem ?: return false
        if (released) return false
        castDevice = deviceName
        if (castEngine === remote) return false
        saveProgress()
        castPosition = local.currentPosition.coerceAtLeast(0)
        castPlayIntent = desiredPlay ?: (local.playWhenReady || resumePlayback)
        local.removeListener(listener)
        local.pause()
        viewingTime.update(false, SystemClock.elapsedRealtime())
        castEngine = remote
        controls = true
        locked = false
        position = castPosition
        status = PlaybackStatus(played = true, buffering = true, requestedPlay = castPlayIntent)
        updateOutputSession()
        val play = castPlayIntent
        remote.addListener(listener)
        remote.playWhenReady = play
        remote.setMediaItem(item, castPosition)
        remote.prepare()
        return true
    }

    fun resumeLocally() {
        val remote = castEngine ?: return
        val local = localEngine ?: return
        saveProgress(useLastCastPosition = true)
        remote.removeListener(listener)
        viewingTime.update(false, SystemClock.elapsedRealtime())
        castEngine = null
        castDevice = null
        resumePlayback = castPlayIntent && !foreground
        position = castPosition
        status = PlaybackStatus(played = true, buffering = true, requestedPlay = castPlayIntent && foreground)
        local.addListener(listener)
        local.seekTo(castPosition)
        if (local.playbackState == Player.STATE_IDLE || local.playerError != null) local.prepare()
        local.playWhenReady = castPlayIntent && foreground
        updateOutputSession()
    }

    private fun makePlayer(context: Context, source: PlaybackSource): ExoPlayer {
        val renderers = DefaultRenderersFactory(context).setEnableDecoderFallback(true)
        // The emulator's Goldfish H.264 decoder rejects some valid dimensions, including 853×480.
        if (Build.HARDWARE == "ranchu" || Build.HARDWARE == "goldfish") {
            renderers.setMediaCodecSelector(MediaCodecSelector.PREFER_SOFTWARE)
        }
        val http = DefaultHttpDataSource.Factory().setContentTypePredicate { type ->
            !type.substringBefore(';').trim().equals("text/html", ignoreCase = true)
        }
        val mediaSources = DefaultMediaSourceFactory(DefaultDataSource.Factory(context, http))
        return ExoPlayer.Builder(context, renderers).setMediaSourceFactory(mediaSources).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
            setPlaybackSpeed(settings.defaultSpeed)
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setMaxVideoSize(Int.MAX_VALUE, settings.maxHeight.takeIf { it > 0 } ?: Int.MAX_VALUE)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !settings.captions).build()
            setMediaItem(MediaItem.Builder().setUri(source.uri).setMimeType(source.mimeType).setSubtitleConfigurations(
                source.subtitles.map { subtitle ->
                    MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitle.uri))
                        .setMimeType(MimeTypes.TEXT_VTT).setLanguage(subtitle.language).setLabel(subtitle.label).build()
                },
            ).build(), startAt)
        }
    }

    fun togglePlay() {
        val player = engine ?: return
        if (status.error) return
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            player.pause()
            return
        }
        if (!status.played) {
            status = status.copy(played = true, buffering = true)
            player.prepare()
        }
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        player.play()
    }

    fun retry() {
        val player = engine ?: return
        status = status.copy(error = false, buffering = true)
        if (player === castEngine && castItem != null) player.setMediaItem(castItem, position)
        player.prepare()
        player.play()
    }

    fun updatePosition() {
        if (!released) {
            val player = engine ?: return
            if (!ownsMedia(player)) return
            position = player.currentPosition.coerceAtLeast(0)
            if (player === castEngine) castPosition = position
            if (status.playing && SystemClock.elapsedRealtime() - lastWrite >= 12_000L) saveProgress()
        }
    }

    private fun saveProgress(useLastCastPosition: Boolean = false) {
        val player = engine ?: return
        if (released || settings.privatePlayback || !status.played || status.duration < 1) return
        val latestPosition = when {
            useLastCastPosition && player === castEngine -> castPosition
            ownsMedia(player) -> player.currentPosition
            else -> return
        }
        if (latestPosition <= 0) return
        val duration = status.duration
        val position = latestPosition.coerceIn(0, duration)
        val progress = WatchProgress(position, duration, player.playbackState == Player.STATE_ENDED || position >= duration * .95)
        val activeTime = viewingTime.checkpoint(SystemClock.elapsedRealtime())
        if (progress == lastProgress && activeTime == 0L) return
        lastProgress = progress
        lastWrite = SystemClock.elapsedRealtime()
        checkpoint(progress.copy(activeTimeMs = activeTime))
    }

    fun seekTo(target: Long) {
        if (released || !status.seekable) return
        val clamped = target.coerceIn(0L, status.duration)
        engine?.seekTo(clamped)
        position = clamped
        if (isCasting) castPosition = clamped
    }

    fun setSpeed(speed: Float) { engine?.setPlaybackSpeed(speed) }

    fun tracks(type: Int): List<MediaTrack> = status.tracks.groups.filter { it.type == type }.flatMap { group ->
        (0 until group.length).filter(group::isTrackSupported).map { index ->
            val format = group.getTrackFormat(index)
            val label = format.label ?: when (format.language) {
                "vi", "vie" -> "Tiếng Việt"
                "en", "eng" -> "Tiếng Anh"
                else -> if (type == C.TRACK_TYPE_VIDEO && format.height > 0) "${format.height}p"
                    else format.language ?: "Rãnh ${index + 1}"
            }
            MediaTrack(group, index, label)
        }
    }

    fun selectVideo(track: MediaTrack?) {
        val player = engine ?: return
        val builder = player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_VIDEO)
        if (track != null) builder.setOverrideForType(TrackSelectionOverride(track.group.mediaTrackGroup, track.index))
        player.trackSelectionParameters = builder.build()
    }

    fun chooseTrack(type: Int, track: MediaTrack?) {
        val player = engine ?: return
        val builder = player.trackSelectionParameters.buildUpon().clearOverridesOfType(type)
            .setTrackTypeDisabled(type, track == null)
        if (track != null) builder.setOverrideForType(TrackSelectionOverride(track.group.mediaTrackGroup, track.index))
        player.trackSelectionParameters = builder.build()
    }

    fun updateForeground(value: Boolean) {
        if (foreground == value || released) return
        foreground = value
        val player = engine ?: return
        if (isCasting) {
            if (!value) saveProgress()
            return
        }
        if (!value) {
            saveProgress()
            resumePlayback = player.playWhenReady
            player.pause()
        } else if (resumePlayback && player.playerError == null) {
            resumePlayback = false
            player.play()
        }
    }

    fun release() {
        if (released) return
        saveProgress()
        released = true
        engine?.removeListener(listener)
        localEngine?.release()
        outputSession?.release()
    }
}
