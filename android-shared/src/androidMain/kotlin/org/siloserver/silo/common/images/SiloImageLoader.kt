package org.siloserver.silo.common.images

import coil3.ImageLoader
import coil3.EventListener
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.decode.Decoder
import coil3.disk.DiskCache
import coil3.fetch.Fetcher
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.request.SuccessResult
import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import coil3.request.allowHardware
import coil3.request.allowRgb565
import coil3.request.crossfade
import coil3.size.Precision
import okio.Path.Companion.toOkioPath
import org.siloserver.silo.network.SiloOkHttp
import org.siloserver.silo.common.diagnostics.DiagnosticsImageHealth
import org.siloserver.silo.common.diagnostics.DiagnosticsImageSource
import org.siloserver.silo.common.diagnostics.DiagnosticsImageStage
import java.io.File

/**
 * The one Coil image loader configuration for both the phone and TV apps
 * (each Application's `SingletonImageLoader.Factory` delegates here so the
 * two can't drift):
 *
 * - A generous on-disk artwork cache so posters/backdrops survive between
 *   sessions (Coil's default disk cap is small — 2% of free space, capped at
 *   250MB).
 * - An explicitly registered OkHttp fetcher on [SiloOkHttp.imageClient] so
 *   artwork shares the API clients' warm connection pool instead of a
 *   service-loader-built default client.
 * - Concurrent requests for the same URL share one download
 *   ([SharedDownloadFetcherFactory]).
 * - Memory cache stays at Coil's heap-proportional default.
 *
 * API decoding resolves artwork against its supplying response origin before
 * it reaches Coil. This covers direct requests and media-session loading, and
 * keeps cache keys tied to that server when the active session changes.
 * The image client carries no Silo login or profile credentials.
 */
fun isAndroidEmulator(): Boolean =
    Build.HARDWARE.contains("goldfish", ignoreCase = true) ||
        Build.HARDWARE.contains("ranchu", ignoreCase = true) ||
        Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
        Build.FINGERPRINT.contains("emulator", ignoreCase = true) ||
        Build.FINGERPRINT.contains("emu64", ignoreCase = true) ||
        Build.PRODUCT.contains("sdk", ignoreCase = true) ||
        Build.PRODUCT.contains("emu64", ignoreCase = true) ||
        Build.MODEL.contains("Emulator", ignoreCase = true) ||
        Build.MODEL.contains("Android SDK built for", ignoreCase = true) ||
        Build.MODEL.contains("sdk_gphone", ignoreCase = true) ||
        Build.MODEL.contains("sdk_google", ignoreCase = true) ||
        Build.BOARD.contains("goldfish", ignoreCase = true)

fun buildSiloImageLoader(context: PlatformContext, cacheDir: File): ImageLoader {
    val isEmulator = isAndroidEmulator()
    val isLowPowerTv = Build.MANUFACTURER.equals("Amazon", ignoreCase = true) ||
        Build.MODEL.orEmpty().startsWith("AFT", ignoreCase = true) ||
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.let {
            it.isLowRamDevice || it.memoryClass <= 192
        } == true
    return ImageLoader.Builder(context)
        // Instant paint on shelf cards avoids double-texture alpha blending while
        // scrubbing rows on low-power TVs; hero transitions handle their own fades.
        .crossfade(false)
        // Avoid Gralloc hardware bitmap uploads on goldfish/ranchu emulators where
        // /dev/goldfish_address_space can SIGSEGV on large backdrop textures, and
        // cap emulator decodes to RGB_565 so RenderThread doesn't overflow skiavk
        // Vulkan staging memory. Real devices stay unthrottled on hardware ARGB_8888.
        .allowHardware(!isEmulator)
        .apply {
            if (isEmulator) {
                allowRgb565(true)
                precision(Precision.INEXACT)
            }
        }
        .eventListenerFactory { DiagnosticsImageEventListener() }
        .components {
            add(SharedDownloadFetcherFactory(OkHttpNetworkFetcherFactory(callFactory = { SiloOkHttp.imageClient })))
        }
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, if (isLowPowerTv) 0.18 else 0.30)
                .build()
        }
        .diskCache {
            val imageCacheDir = cacheDir.resolve("image_cache").apply { mkdirs() }
            val maxDiskBytes = runCatching {
                val availableBytes = StatFs(imageCacheDir.absolutePath).availableBytes
                val targetBytes = 1024L * 1024 * 1024 // 1 GB local artwork cache
                val floorBytes = if (isLowPowerTv) 256L * 1024 * 1024 else 512L * 1024 * 1024
                minOf(targetBytes, maxOf(floorBytes, availableBytes / 4L))
            }.getOrDefault(if (isLowPowerTv) 512L * 1024 * 1024 else 1024L * 1024 * 1024)
            DiskCache.Builder()
                .directory(imageCacheDir.toOkioPath())
                .maxSizeBytes(maxDiskBytes)
                .build()
        }
        .build()
}

private class DiagnosticsImageEventListener : EventListener() {
    private var stage = DiagnosticsImageStage.UNKNOWN

    override fun fetchStart(request: ImageRequest, fetcher: Fetcher, options: Options) {
        stage = DiagnosticsImageStage.FETCH
    }

    override fun decodeStart(request: ImageRequest, decoder: Decoder, options: Options) {
        stage = DiagnosticsImageStage.DECODE
    }

    override fun onSuccess(request: ImageRequest, result: SuccessResult) {
        val source = when (result.dataSource) {
            DataSource.MEMORY_CACHE, DataSource.MEMORY -> DiagnosticsImageSource.MEMORY
            DataSource.DISK -> DiagnosticsImageSource.DISK
            DataSource.NETWORK -> DiagnosticsImageSource.NETWORK
        }
        DiagnosticsImageHealth.success(source)
    }

    override fun onError(request: ImageRequest, result: ErrorResult) {
        DiagnosticsImageHealth.failure(stage, result.throwable)
    }
}
