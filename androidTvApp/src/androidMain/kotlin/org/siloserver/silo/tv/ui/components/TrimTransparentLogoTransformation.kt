package org.siloserver.silo.tv.ui.components

import android.graphics.Bitmap
import android.os.Build
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.transformations
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Trims invisible transparent padding around clearlogo PNGs on decode so every
 * hero clearlogo occupies the exact same visual box cleanly and aligns flush
 * to the leading edge, irrespective of source artwork whitespace.
 *
 * Uses a single reusable row buffer (`IntArray(width)`) with inward top/bottom
 * early-exit scanning rather than allocating a full `width * height` pixel
 * array, avoiding multi-megabyte transient allocations on low-RAM TV sticks.
 */
internal object TrimTransparentLogoTransformation : Transformation() {
    override val cacheKey: String = "silo.trim_transparent_logo.v2"

    private const val ALPHA_THRESHOLD = 12

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val copiedFromHardware =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                input.config == Bitmap.Config.HARDWARE
        val readable = if (copiedFromHardware) {
            input.copy(Bitmap.Config.ARGB_8888, false) ?: return input
        } else {
            input
        }
        val w = readable.width
        val h = readable.height
        if (w <= 2 || h <= 2) return readable

        val row = IntArray(w)
        var minY = -1
        var maxY = -1
        var minX = w
        var maxX = -1

        // 1. Scan top-down to find first non-transparent row.
        for (y in 0 until h) {
            readable.getPixels(row, 0, w, 0, y, w, 1)
            val bounds = rowOpaqueBounds(row, w)
            if (bounds >= 0L) {
                minY = y
                maxY = y
                minX = (bounds ushr 32).toInt()
                maxX = bounds.toInt()
                break
            }
        }
        if (minY < 0) {
            if (copiedFromHardware) readable.recycle()
            return input
        }

        // 2. Scan bottom-up to find last non-transparent row.
        for (y in (h - 1) downTo (minY + 1)) {
            readable.getPixels(row, 0, w, 0, y, w, 1)
            val bounds = rowOpaqueBounds(row, w)
            if (bounds >= 0L) {
                maxY = y
                val left = (bounds ushr 32).toInt()
                val right = bounds.toInt()
                if (left < minX) minX = left
                if (right > maxX) maxX = right
                break
            }
        }

        // 3. Refine minX / maxX only across remaining middle rows, stopping early
        //    once full horizontal bounds are already reached.
        for (y in (minY + 1) until maxY) {
            if (minX == 0 && maxX == w - 1) break
            readable.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until minX) {
                if ((row[x] ushr 24) > ALPHA_THRESHOLD) {
                    minX = x
                    break
                }
            }
            for (x in (w - 1) downTo (maxX + 1)) {
                if ((row[x] ushr 24) > ALPHA_THRESHOLD) {
                    maxX = x
                    break
                }
            }
        }

        val cropW = maxX - minX + 1
        val cropH = maxY - minY + 1
        if (cropW == w && cropH == h) return readable

        val cropped = Bitmap.createBitmap(readable, minX, minY, cropW, cropH)
        if (copiedFromHardware) readable.recycle()
        return cropped
    }

    /** Returns packed `(left shl 32) or right` for opaque pixels in [row], or -1L if fully transparent. */
    private fun rowOpaqueBounds(row: IntArray, width: Int): Long {
        var left = -1
        for (x in 0 until width) {
            if ((row[x] ushr 24) > ALPHA_THRESHOLD) {
                left = x
                break
            }
        }
        if (left < 0) return -1L
        var right = left
        for (x in (width - 1) downTo (left + 1)) {
            if ((row[x] ushr 24) > ALPHA_THRESHOLD) {
                right = x
                break
            }
        }
        return (left.toLong() shl 32) or (right.toLong() and 0xFFFFFFFFL)
    }
}

internal fun ImageRequest.Builder.trimTransparentLogo(): ImageRequest.Builder =
    if (org.siloserver.silo.tv.ui.theme.TvPerformanceProfile.lowPowerMode) {
        this
    } else {
        allowHardware(false).transformations(TrimTransparentLogoTransformation)
    }
