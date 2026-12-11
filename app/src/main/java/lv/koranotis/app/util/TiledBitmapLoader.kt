package lv.koranotis.app.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapRegionDecoder
import android.graphics.Rect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.LinkedHashMap

/**
 * Region/tiled decode helper for large score pages.
 * Prefers BitmapRegionDecoder when possible; falls back to subsampled full decode.
 */
class TiledBitmapLoader(
    private val maxCacheEntries: Int = 6,
) {
    private val mutex = Mutex()
    private val cache = object : LinkedHashMap<String, Bitmap>(maxCacheEntries, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Bitmap>?): Boolean {
            val remove = size > maxCacheEntries
            if (remove) eldest?.value?.recycle()
            return remove
        }
    }

    suspend fun loadPage(
        path: String,
        targetWidth: Int,
        targetHeight: Int,
    ): Bitmap = withContext(Dispatchers.IO) {
        val key = "$path@$targetWidth@$targetHeight"
        mutex.withLock {
            cache[key]?.let { return@withContext it }
        }

        val file = File(path)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)

        val sample = calculateInSampleSize(
            bounds.outWidth,
            bounds.outHeight,
            targetWidth.coerceAtLeast(1),
            targetHeight.coerceAtLeast(1),
        )

        val bitmap = tryRegionDecode(file, bounds.outWidth, bounds.outHeight, sample)
            ?: BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                },
            ) ?: error("Cannot decode $path")

        mutex.withLock {
            cache[key] = bitmap
        }
        bitmap
    }

    suspend fun prefetch(
        paths: List<String>,
        targetWidth: Int,
        targetHeight: Int,
    ) {
        paths.forEach { path ->
            runCatching { loadPage(path, targetWidth, targetHeight) }
        }
    }

    fun clear() {
        cache.values.forEach { it.recycle() }
        cache.clear()
    }

    private fun tryRegionDecode(
        file: File,
        width: Int,
        height: Int,
        sample: Int,
    ): Bitmap? {
        return runCatching {
            file.inputStream().use { input ->
                val decoder = BitmapRegionDecoder.newInstance(input, false) ?: return null
                decoder.decodeRegion(
                    Rect(0, 0, width, height),
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inPreferredConfig = Bitmap.Config.RGB_565
                    },
                ).also { decoder.recycle() }
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int,
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            var halfHeight = height / 2
            var halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }
}
