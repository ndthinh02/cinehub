package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.cinehub.R

private val previewRoutes = listOf("Living room TV", "Bedroom TV", "Projector").mapIndexed { index, name ->
    CastRoute("preview-$index", name, null, false, CastConnectionState.Disconnected)
}

@Composable
private fun CastPickerPreview(
    discovery: DiscoveryState,
    state: CastConnectionState = CastConnectionState.Disconnected,
    theme: ThemeMode = ThemeMode.Dark,
) {
    CineHubTheme(Appearance(theme = theme)) {
        val devices = if (discovery == DiscoveryState.Devices) previewRoutes.mapIndexed { index, route ->
            if (index == 0) route.copy(isSelected = state != CastConnectionState.Disconnected, connectionState = state) else route
        } else emptyList()
        Box(Modifier.width(400.dp).heightIn(max = 640.dp).background(LocalCinePalette.current.surfaces.surface)
            .padding(top = CineSpace.margin)) {
            CastPickerContent(CastPickerMedia("Sintel", "Tập 1", R.drawable.open_sintel_poster), devices, discovery,
                true, state == CastConnectionState.Connected, null, {}, {}, {}, {})
        }
    }
}

@Preview @Composable private fun CastSearchingPreview() = CastPickerPreview(DiscoveryState.Searching)
@Preview @Composable private fun CastEmptyPreview() = CastPickerPreview(DiscoveryState.Empty, theme = ThemeMode.Light)
@Preview @Composable private fun CastDevicesPreview() = CastPickerPreview(DiscoveryState.Devices)
@Preview @Composable private fun CastConnectingPreview() = CastPickerPreview(DiscoveryState.Devices, CastConnectionState.Connecting)
@Preview @Composable private fun CastConnectedPreview() = CastPickerPreview(DiscoveryState.Devices, CastConnectionState.Connected, ThemeMode.Light)
