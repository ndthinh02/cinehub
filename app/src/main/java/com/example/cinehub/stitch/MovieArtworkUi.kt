package com.example.cinehub.stitch

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity

internal val LocalMovieImageLoader = staticCompositionLocalOf<suspend (String) -> List<MovieImage>> { { emptyList() } }

@Composable
internal fun rememberMovieBackdrop(title: Title, width: Int): String? {
    val loader = LocalMovieImageLoader.current
    var url by remember(title.id, loader, width) { mutableStateOf<String?>(null) }
    LaunchedEffect(title.id, loader, width, title.backdrop, title.licensedArtwork) {
        if (title.backdrop == 0 && title.poster == 0 && title.licensedArtwork == null) {
            url = loader(title.id).firstOrNull { it.kind == MovieImageKind.Backdrop }?.urlFor(width)
        }
    }
    return url
}

@Composable
internal fun WatchBackdrop(title: Title, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        val improved = rememberMovieBackdrop(title, with(LocalDensity.current) { maxWidth.roundToPx() })
        val fallback = title.backdropUrl ?: title.posterUrl
        Artwork(title.backdrop.takeIf { it != 0 } ?: title.poster, Modifier.fillMaxSize(), improved ?: fallback,
            fallbackRemote = fallback, crossfade = true)
    }
}

internal fun darkArtworkTone(bitmap: android.graphics.Bitmap): Color {
    var red = 0
    var green = 0
    var blue = 0
    for (x in 1..4) for (y in 1..4) {
        val pixel = bitmap.getPixel((bitmap.width - 1) * x / 5, (bitmap.height - 1) * y / 5)
        red += android.graphics.Color.red(pixel)
        green += android.graphics.Color.green(pixel)
        blue += android.graphics.Color.blue(pixel)
    }
    return Color(red / 80, green / 80, blue / 80)
}
