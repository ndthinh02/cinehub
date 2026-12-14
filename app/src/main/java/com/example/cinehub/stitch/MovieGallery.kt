package com.example.cinehub.stitch

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.cinehub.R
import kotlin.math.roundToInt

private fun MovieImage.galleryKey(slug: String) = "gallery/$slug/${kind.apiName}$path"

@Composable
internal fun MovieGalleryRail(slug: String, images: List<MovieImage>, open: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CineSpace.small)) {
        SectionHeader("Hình ảnh") { open(0) }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(CineSpace.small)) {
            itemsIndexed(images, key = { _, image -> image.galleryKey(slug) }) { index, image ->
                val width = if (image.kind == MovieImageKind.Poster) 75.dp else 199.dp
                val pixels = with(LocalDensity.current) { width.roundToPx() }
                Artwork(0, Modifier.width(width).height(112.dp).posterContinuity(image.galleryKey(slug))
                    .clip(CineSpace.card).action(label = "Mở ${image.kind.label.lowercase()} ${index + 1}") { open(index) },
                    image.urlFor(pixels), description = "${image.kind.label} ${index + 1}", crossfade = true)
            }
        }
    }
}

@Composable
internal fun MovieGalleryScreen(slug: String, images: List<MovieImage>, initialPage: Int, back: () -> Unit) {
    val pager = rememberPagerState(initialPage.coerceIn(images.indices)) { images.size }
    val zooms = remember(images) { mutableStateMapOf<String, Float>() }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize().clipToBounds(), key = { images[it].galleryKey(slug) },
            userScrollEnabled = (zooms[images[pager.currentPage].galleryKey(slug)] ?: 1f) <= 1f) { index ->
            val image = images[index]
            val key = image.galleryKey(slug)
            GalleryPage(image, key, index == pager.settledPage) { zooms[key] = it }
        }
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsPadding(
            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .background(Color.Black.copy(alpha = .66f)).padding(horizontal = CineSpace.small),
            verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_back, "Đóng ảnh", back, tint = Color.White)
            Text("Hình ảnh", CineType.title, Color.White, Modifier.weight(1f))
            Text("${pager.currentPage + 1}/${images.size}", CineType.label, Color.White,
                Modifier.padding(end = CineSpace.small))
        }
    }
}

@Composable
private fun GalleryPage(image: MovieImage, sharedKey: String, currentPage: Boolean, onZoom: (Float) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val fitWidth = minOf(maxWidth, maxHeight * (image.width.toFloat() / image.height))
        val fitHeight = fitWidth * (image.height.toFloat() / image.width)
        val widthPx = with(density) { fitWidth.toPx() }
        val heightPx = with(density) { fitHeight.toPx() }
        val viewportWidth = constraints.maxWidth
        val viewportHeight = constraints.maxHeight
        var zoom by remember(sharedKey, currentPage) { mutableFloatStateOf(1f) }
        var pan by remember(sharedKey, currentPage) { mutableStateOf(Offset.Zero) }
        val activeZoom by rememberUpdatedState(onZoom)
        LaunchedEffect(currentPage) { activeZoom(1f) }
        val transform = rememberTransformableState { zoomChange, panChange, _ ->
            val scale = (zoom * zoomChange).coerceIn(1f, 5f)
            val xLimit = ((widthPx * scale - viewportWidth) / 2f).coerceAtLeast(0f)
            val yLimit = ((heightPx * scale - viewportHeight) / 2f).coerceAtLeast(0f)
            val target = if (scale == 1f) Offset.Zero else pan + panChange
            pan = Offset(target.x.coerceIn(-xLimit, xLimit), target.y.coerceIn(-yLimit, yLimit))
            zoom = scale
            activeZoom(scale)
        }
        val preview = image.urlFor(widthPx.roundToInt())
        val zoomedUrl = if (currentPage && zoom >= 1.5f) image.urlFor((widthPx * zoom).roundToInt(), allowOriginal = true)
            else preview
        // Keep the bitmap bounded even when the fullscreen viewer needs the original source.
        val scale = minOf(1f, 2048f / maxOf(image.width, image.height))
        val decodeSize = if (zoomedUrl != preview) IntSize(
            (image.width * scale).roundToInt().coerceAtLeast(1), (image.height * scale).roundToInt().coerceAtLeast(1),
        ) else null
        Box(Modifier.fillMaxSize().transformable(transform, canPan = { zoom > 1f }), contentAlignment = Alignment.Center) {
            Artwork(0, Modifier.size(fitWidth, fitHeight).posterContinuity(sharedKey)
                .graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY = pan.y },
                zoomedUrl, fallbackRemote = preview, contentScale = ContentScale.Fit,
                description = image.kind.label, crossfade = true, decodeSize = decodeSize)
        }
    }
}
