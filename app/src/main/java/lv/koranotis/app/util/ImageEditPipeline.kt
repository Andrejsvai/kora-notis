package lv.koranotis.app.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import kotlin.math.max
import kotlin.math.min

/**
 * Photo edit helpers for score readability.
 * Document B&W prefers OpenCV adaptive Gaussian threshold; ColorMatrix global threshold is fallback.
 */
object ImageEditPipeline {

    fun rotate90(src: Bitmap): Bitmap {
        val matrix = Matrix().apply { postRotate(90f) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
    }

    fun crop(src: Bitmap, leftPct: Float, topPct: Float, rightPct: Float, bottomPct: Float): Bitmap {
        val l = (src.width * leftPct.coerceIn(0f, 0.45f)).toInt()
        val t = (src.height * topPct.coerceIn(0f, 0.45f)).toInt()
        val r = (src.width * (1f - rightPct.coerceIn(0f, 0.45f))).toInt()
        val b = (src.height * (1f - bottomPct.coerceIn(0f, 0.45f))).toInt()
        val w = max(1, r - l)
        val h = max(1, b - t)
        return Bitmap.createBitmap(src, l, t, min(w, src.width - l), min(h, src.height - t))
    }

    fun adjustBrightnessContrast(
        src: Bitmap,
        brightness: Float,
        contrast: Float,
    ): Bitmap {
        val cm = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightness,
                0f, contrast, 0f, 0f, brightness,
                0f, 0f, contrast, 0f, brightness,
                0f, 0f, 0f, 1f, 0f,
            ),
        )
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }

    /** Legacy global threshold — kept as OpenCV-unavailable fallback. */
    fun documentBlackAndWhite(src: Bitmap, threshold: Int = 140): Bitmap {
        val gray = adjustBrightnessContrast(src, brightness = 12f, contrast = 1.35f)
        val w = gray.width
        val h = gray.height
        val pixels = IntArray(w * h)
        gray.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c shr 16) and 0xFF
            val g = (c shr 8) and 0xFF
            val b = c and 0xFF
            val lum = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            val v = if (lum < threshold) 0 else 255
            pixels[i] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (gray !== src) gray.recycle()
        return out
    }

    fun applyPreview(
        src: Bitmap,
        brightness: Float,
        contrast: Float,
        documentBw: Boolean,
        cropInsets: Rect? = null,
    ): Bitmap {
        var working = src
        if (cropInsets != null) {
            val l = cropInsets.left.coerceIn(0, src.width - 1)
            val t = cropInsets.top.coerceIn(0, src.height - 1)
            val w = (cropInsets.width()).coerceIn(1, src.width - l)
            val h = (cropInsets.height()).coerceIn(1, src.height - t)
            working = Bitmap.createBitmap(src, l, t, w, h)
        }
        val adjusted = adjustBrightnessContrast(working, brightness, contrast)
        return if (documentBw) {
            OpenCvDocumentPipeline.adaptiveDocumentBw(adjusted)
        } else {
            adjusted
        }
    }
}
