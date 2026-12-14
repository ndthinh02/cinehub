package com.example.cinehub

import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlin.io.path.createTempDirectory
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArtworkCacheTest {
    @Test
    fun decodesAtRequestedSizeAndReusesTheCachedPoster(): Unit = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(800, 1200, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
        val bytes = ByteArrayOutputStream().also { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        bitmap.recycle()
        val requests = AtomicInteger()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            requests.incrementAndGet()
            Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("Fixture")
                .body(bytes.toResponseBody("image/png".toMediaType())).build()
        }.build()
        val directory = createTempDirectory(context.cacheDir.toPath(), "cinehub-image-").toFile()
        val loader = ImageLoader.Builder(context)
            .diskCache { DiskCache.Builder().directory(directory.toOkioPath()).maxSizeBytes(1_048_576).build() }
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
            .build()
        try {
            val request = ImageRequest.Builder(context).data("https://example.test/poster.png")
                .size(100, 150).memoryCachePolicy(CachePolicy.DISABLED).build()
            val start = SystemClock.elapsedRealtime()
            val first = loader.execute(request) as SuccessResult
            val warmStart = SystemClock.elapsedRealtime()
            val second = loader.execute(request) as SuccessResult
            val end = SystemClock.elapsedRealtime()
            assertEquals(DataSource.NETWORK, first.dataSource)
            assertEquals(DataSource.DISK, second.dataSource)
            assertEquals(100, second.image.width)
            assertEquals(150, second.image.height)
            assertEquals(1, requests.get())
            Log.i("CineHubArtworkTest", "Synthetic poster: first=${warmStart - start}ms disk=${end - warmStart}ms")
        } finally {
            loader.shutdown()
            directory.deleteRecursively()
        }
    }
}
