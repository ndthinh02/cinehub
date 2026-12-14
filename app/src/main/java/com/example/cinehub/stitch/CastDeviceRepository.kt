package com.example.cinehub.stitch

import android.content.Context
import androidx.annotation.MainThread
import androidx.compose.runtime.Immutable
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.google.android.gms.cast.CastMediaControlIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

internal enum class CastConnectionState { Connecting, Connected, Disconnected }

@Immutable
internal data class CastRoute(
    val id: String,
    val name: String,
    val description: String?,
    val isSelected: Boolean,
    val connectionState: CastConnectionState,
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class CastDeviceRepository(private val context: Context, scope: CoroutineScope) {
    private val selector = MediaRouteSelector.Builder().addControlCategory(
        CastMediaControlIntent.categoryForCast(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID),
    ).build()
    private val scans = MutableStateFlow(0)

    val routes: StateFlow<List<CastRoute>> = scans.flatMapLatest { discover() }
        .stateIn(scope, SharingStarted.WhileSubscribed(replayExpirationMillis = 0), emptyList())

    fun searchAgain() = scans.update { it + 1 }

    @MainThread
    fun select(id: String): Boolean = runCatching {
        MediaRouter.getInstance(context).routes.firstOrNull { it.id == id && it.isCastDevice() }
            ?.let { it.select(); true } ?: false
    }.getOrDefault(false)

    private fun discover() = callbackFlow {
        val router = MediaRouter.getInstance(context)
        fun publish() {
            trySend(router.routes.filter { it.isCastDevice() }.map { route ->
                CastRoute(route.id, route.name, route.description, route.isSelected, when (route.connectionState) {
                    MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTING -> CastConnectionState.Connecting
                    MediaRouter.RouteInfo.CONNECTION_STATE_CONNECTED -> CastConnectionState.Connected
                    else -> CastConnectionState.Disconnected
                })
            })
        }
        val callback = object : MediaRouter.Callback() {
            override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) = publish()
            override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) = publish()
            override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) = publish()
            override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) = publish()
            override fun onRouteUnselected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) = publish()
        }
        router.addCallback(selector, callback, MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY)
        publish()
        awaitClose { router.removeCallback(callback) }
    }.flowOn(Dispatchers.Main.immediate)

    private fun MediaRouter.RouteInfo.isCastDevice() = isEnabled && matchesSelector(selector)
}
