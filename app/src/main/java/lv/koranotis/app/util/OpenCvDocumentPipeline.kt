package lv.koranotis.app.util

import android.graphics.Bitmap
import android.graphics.PointF
import org.opencv.android.Utils
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * OpenCV-backed document helpers: contour edge detect, perspective warp,
 * and adaptive (Gaussian) threshold for scanner-like B&W.
 */
object OpenCvDocumentPipeline {

    fun findDocumentQuad(bitmap: Bitmap, maxSide: Int = 720): DocumentQuad? {
        if (!OpenCvInit.ensureLoaded()) return null
        val scale = maxSide.toFloat() / max(bitmap.width, bitmap.height).coerceAtLeast(1)
        val w = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
        val src = Mat()
        Utils.bitmapToMat(small, src)
        if (small !== bitmap) small.recycle()

        val gray = Mat()
        Imgproc.cvtColor(src, gray, Imgproc.COLOR_RGBA2GRAY)
        Imgproc.GaussianBlur(gray, gray, Size(5.0, 5.0), 0.0)
        val edges = Mat()
        Imgproc.Canny(gray, edges, 50.0, 150.0)
        Imgproc.dilate(edges, edges, Mat(), Point(-1.0, -1.0), 1)

        val contours = ArrayList<MatOfPoint>()
        Imgproc.findContours(edges, contours, Mat(), Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)

        var best: Array<Point>? = null
        var bestArea = 0.0
        val imageArea = w.toDouble() * h
        for (contour in contours) {
            val approx = MatOfPoint2f()
            val contour2f = MatOfPoint2f(*contour.toArray())
            val peri = Imgproc.arcLength(contour2f, true)
            Imgproc.approxPolyDP(contour2f, approx, 0.02 * peri, true)
            if (approx.total() == 4L && Imgproc.isContourConvex(MatOfPoint(*approx.toArray()))) {
                val area = Imgproc.contourArea(approx)
                if (area > bestArea && area > imageArea * 0.12) {
                    bestArea = area
                    best = approx.toArray()
                }
            }
        }

        src.release()
        gray.release()
        edges.release()

        val pts = best ?: return null
        val ordered = DocumentQuad.orderCorners(pts.map { PointF(it.x.toFloat(), it.y.toFloat()) })
        val inv = 1f / scale
        return DocumentQuad(
            PointF(ordered[0].x * inv, ordered[0].y * inv),
            PointF(ordered[1].x * inv, ordered[1].y * inv),
            PointF(ordered[2].x * inv, ordered[2].y * inv),
            PointF(ordered[3].x * inv, ordered[3].y * inv),
        )
    }

    /**
     * Fast path for CameraX ImageAnalysis: returns normalized [0,1] corners or null.
     */
    fun findDocumentQuadNormalized(rgba: Mat, previewWidth: Int, previewHeight: Int): DocumentQuad? {
        if (!OpenCvInit.ensureLoaded()) return null
        val gray = Mat()
        Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)
        Imgproc.resize(gray, gray, Size(320.0, 320.0 * gray.rows() / gray.cols().coerceAtLeast(1)))
        Imgproc.GaussianBlur(gray, gray, Size(5.0, 5.0), 0.0)
        val edges = Mat()
        Imgproc.Canny(gray, edges, 40.0, 120.0)

        val contours = ArrayList<MatOfPoint>()
        Imgproc.findContours(edges, contours, Mat(), Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE)
        var best: Array<Point>? = null
        var bestArea = 0.0
        val imageArea = gray.cols().toDouble() * gray.rows()
        for (contour in contours) {
            val approx = MatOfPoint2f()
            val contour2f = MatOfPoint2f(*contour.toArray())
            val peri = Imgproc.arcLength(contour2f, true)
            Imgproc.approxPolyDP(contour2f, approx, 0.03 * peri, true)
            if (approx.total() == 4L) {
                val area = Imgproc.contourArea(approx)
                if (area > bestArea && area > imageArea * 0.15) {
                    bestArea = area
                    best = approx.toArray()
                }
            }
        }
        val gw = gray.cols().toFloat().coerceAtLeast(1f)
        val gh = gray.rows().toFloat().coerceAtLeast(1f)
        gray.release()
        edges.release()
        val pts = best ?: return null
        val ordered = DocumentQuad.orderCorners(
            pts.map { PointF(it.x.toFloat() / gw, it.y.toFloat() / gh) },
        )
        return DocumentQuad(ordered[0], ordered[1], ordered[2], ordered[3])
    }

    fun perspectiveWarp(bitmap: Bitmap, quad: DocumentQuad): Bitmap {
        if (!OpenCvInit.ensureLoaded()) return bitmap
        val src = Mat()
        Utils.bitmapToMat(bitmap, src)

        val widthTop = distance(quad.topLeft, quad.topRight)
        val widthBottom = distance(quad.bottomLeft, quad.bottomRight)
        val heightLeft = distance(quad.topLeft, quad.bottomLeft)
        val heightRight = distance(quad.topRight, quad.bottomRight)
        val outW = max(widthTop, widthBottom).toInt().coerceIn(200, 4000)
        val outH = max(heightLeft, heightRight).toInt().coerceIn(200, 4000)

        val srcPts = MatOfPoint2f(
            Point(quad.topLeft.x.toDouble(), quad.topLeft.y.toDouble()),
            Point(quad.topRight.x.toDouble(), quad.topRight.y.toDouble()),
            Point(quad.bottomRight.x.toDouble(), quad.bottomRight.y.toDouble()),
            Point(quad.bottomLeft.x.toDouble(), quad.bottomLeft.y.toDouble()),
        )
        val dstPts = MatOfPoint2f(
            Point(0.0, 0.0),
            Point(outW - 1.0, 0.0),
            Point(outW - 1.0, outH - 1.0),
            Point(0.0, outH - 1.0),
        )
        val transform = Imgproc.getPerspectiveTransform(srcPts, dstPts)
        val warped = Mat()
        Imgproc.warpPerspective(src, warped, transform, Size(outW.toDouble(), outH.toDouble()))
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(warped, out)
        src.release()
        warped.release()
        transform.release()
        return out
    }

    /**
     * Adaptive Gaussian threshold document B&W (scanner-like). Falls back to global threshold
     * if OpenCV is unavailable.
     */
    fun adaptiveDocumentBw(src: Bitmap, blockSize: Int = 31, c: Double = 12.0): Bitmap {
        if (!OpenCvInit.ensureLoaded()) {
            return ImageEditPipeline.documentBlackAndWhite(src)
        }
        val mat = Mat()
        Utils.bitmapToMat(src, mat)
        val gray = Mat()
        Imgproc.cvtColor(mat, gray, Imgproc.COLOR_RGBA2GRAY)
        // Mild denoise preserves staff lines better than heavy blur.
        Imgproc.GaussianBlur(gray, gray, Size(3.0, 3.0), 0.0)
        val binary = Mat()
        val oddBlock = if (blockSize % 2 == 0) blockSize + 1 else blockSize
        Imgproc.adaptiveThreshold(
            gray,
            binary,
            255.0,
            Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
            Imgproc.THRESH_BINARY,
            oddBlock.coerceAtLeast(3),
            c,
        )
        val rgba = Mat()
        Imgproc.cvtColor(binary, rgba, Imgproc.COLOR_GRAY2RGBA)
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        Utils.matToBitmap(rgba, out)
        mat.release()
        gray.release()
        binary.release()
        rgba.release()
        return out
    }

    fun enhanceScan(bitmap: Bitmap, quad: DocumentQuad, documentBw: Boolean = true): Bitmap {
        val warped = perspectiveWarp(bitmap, quad)
        return if (documentBw) adaptiveDocumentBw(warped) else warped
    }

    private fun distance(a: PointF, b: PointF): Float {
        return sqrt((a.x - b.x).pow(2) + (a.y - b.y).pow(2))
    }
}
