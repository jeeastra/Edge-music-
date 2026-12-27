package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Decodes and downsamples album artwork for Glance AppWidgets safely inside
 * Android RemoteViews bitmap memory limits (RGB_565, strictly bounded to widget DP size).
 */
object WidgetBitmapHelper {

    fun decodeWidgetArtwork(
        context: Context,
        uriString: String?,
        targetDpSize: Int = 96,
    ): Bitmap? {
        if (uriString.isNullOrBlank()) return null
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null

        val density = context.resources.displayMetrics.density
        val targetPx = (targetDpSize * density).roundToInt().coerceIn(48, 256)
        val maxBytesPerImage = calculateSafePerImageCap(context)

        return runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            while ((srcW / sampleSize) > targetPx * 2 || (srcH / sampleSize) > targetPx * 2) {
                sampleSize *= 2
            }

            // Ensure decoded RGB_565 allocation stays well below RemoteViews memory cap
            while (((srcW / sampleSize) * (srcH / sampleSize) * 2L) > maxBytesPerImage) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = max(1, sampleSize)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            if (decoded.width > targetPx || decoded.height > targetPx) {
                val scaled = Bitmap.createScaledBitmap(decoded, targetPx, targetPx, true)
                if (scaled !== decoded) decoded.recycle()
                scaled
            } else {
                decoded
            }
        }.getOrNull()
    }

    private fun calculateSafePerImageCap(context: Context): Long {
        val dm = context.resources.displayMetrics
        // Conservative cap well below Android's 6 * W * H RemoteViews transaction budget
        val screenBudget = 6L * dm.widthPixels.toLong() * dm.heightPixels.toLong()
        return (screenBudget / 12L).coerceIn(128_000L, 512_000L)
    }
}
