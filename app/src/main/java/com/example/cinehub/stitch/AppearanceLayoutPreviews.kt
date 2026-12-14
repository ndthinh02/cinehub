package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.cinehub.R

@Composable
internal fun HomeStylePreview(title: Title?, style: HomeLayout) {
    SettingsPanel {
        Column(Modifier.padding(CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            PreviewArtwork(title, Modifier.fillMaxWidth().height((140 * style.heroFraction).dp), landscape = true)
            Row(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                when (style) {
                    HomeLayout.Cinematic -> PreviewArtwork(title, Modifier.weight(1f).height(48.dp), landscape = true)
                    HomeLayout.Traditional -> repeat(3) {
                        PreviewArtwork(title, Modifier.weight(1f).height(72.dp), landscape = false)
                    }
                    HomeLayout.Compact, HomeLayout.Varied -> repeat(2) { index ->
                        PreviewArtwork(title, Modifier.weight(if (style == HomeLayout.Varied && index == 0) 1.5f else 1f)
                            .height(48.dp), landscape = true)
                    }
                }
            }
        }
    }
}

@Composable
internal fun LibraryStylePreview(title: Title?, style: LibraryStyle) {
    SettingsPanel {
        when (style) {
            LibraryStyle.Compact -> Column(Modifier.padding(CineSpace.gutter), verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                repeat(2) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CineSpace.gutter)) {
                        PreviewArtwork(title, Modifier.width(32.dp).height(44.dp), landscape = false)
                        Text(title?.name ?: "Tên phim", CineType.labelSmall, lines = 1)
                    }
                }
            }
            LibraryStyle.Grid, LibraryStyle.Cinematic -> Row(Modifier.padding(CineSpace.gutter),
                horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
                val landscape = style == LibraryStyle.Cinematic
                repeat(if (landscape) 2 else 3) {
                    PreviewArtwork(title, Modifier.weight(1f).aspectRatio(if (landscape) 16f / 9 else 2f / 3), landscape)
                }
            }
        }
    }
}

@Composable
internal fun PlayerStylePreview(style: PlayerStyle) {
    val palette = LocalCinePalette.current
    val (foreground, fill) = playerControlColors(style, palette)
    SettingsPanel {
        Row(Modifier.fillMaxWidth().padding(CineSpace.gutter).height(64.dp)
            .clip(CineSpace.card).background(Color.Black), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(playerControlSpacing(style), Alignment.CenterHorizontally)) {
            Icon(R.drawable.ic_seek_back, Color.White, Modifier.size(CineHubIcons.Default))
            Box(Modifier.size(CineSpace.touch).background(fill, CineSpace.pill), contentAlignment = Alignment.Center) {
                Icon(R.drawable.ic_play, foreground, Modifier.size(CineHubIcons.Default))
            }
            Icon(R.drawable.ic_seek_forward, Color.White, Modifier.size(CineHubIcons.Default))
        }
    }
}

@Composable
private fun PreviewArtwork(title: Title?, modifier: Modifier, landscape: Boolean) {
    val resource = if (landscape) title?.backdrop?.takeIf { it != 0 } ?: title?.poster else title?.poster
    val url = if (landscape) title?.backdropUrl ?: title?.posterUrl else title?.posterUrl
    Artwork(resource ?: 0, modifier.clip(posterCorners()), url)
}
