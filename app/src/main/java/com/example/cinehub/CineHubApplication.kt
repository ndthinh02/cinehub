package com.example.cinehub

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath
import com.example.cinehub.stitch.MotionTime

class CineHubApplication : Application(), SingletonImageLoader.Factory {
    override fun newImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, .25).build() }
        .diskCache {
            DiskCache.Builder().directory(context.cacheDir.resolve("images").toOkioPath())
                .maxSizeBytes(40L * 1024 * 1024).build()
        }
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { OkHttpClient.Builder().followRedirects(false).build() })) }
        .crossfade(MotionTime.Normal)
        .build()
}
