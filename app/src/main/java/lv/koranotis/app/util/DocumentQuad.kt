package lv.koranotis.app.util

import android.graphics.PointF

/**
 * Four document corners in image pixel space, ordered TL, TR, BR, BL.
 */
data class DocumentQuad(
    val topLeft: PointF,
    val topRight: PointF,
    val bottomRight: PointF,
    val bottomLeft: PointF,
) {
    fun asList(): List<PointF> = listOf(topLeft, topRight, bottomRight, bottomLeft)

    fun scaled(sx: Float, sy: Float): DocumentQuad = DocumentQuad(
        PointF(topLeft.x * sx, topLeft.y * sy),
        PointF(topRight.x * sx, topRight.y * sy),
        PointF(bottomRight.x * sx, bottomRight.y * sy),
        PointF(bottomLeft.x * sx, bottomLeft.y * sy),
    )

    companion object {
        fun fullFrame(width: Int, height: Int): DocumentQuad {
            val insetX = width * 0.08f
            val insetY = height * 0.08f
            return DocumentQuad(
                PointF(insetX, insetY),
                PointF(width - insetX, insetY),
                PointF(width - insetX, height - insetY),
                PointF(insetX, height - insetY),
            )
        }

        fun fromOrderedPoints(points: List<PointF>): DocumentQuad {
            require(points.size == 4)
            val ordered = orderCorners(points)
            return DocumentQuad(ordered[0], ordered[1], ordered[2], ordered[3])
        }

        /** Order as TL, TR, BR, BL by sum/diff heuristics. */
        fun orderCorners(points: List<PointF>): List<PointF> {
            val sorted = points.sortedBy { it.x + it.y }
            val tl = sorted.first()
            val br = sorted.last()
            val remaining = points.filter { it !== tl && it !== br }
            val tr = remaining.maxBy { it.x - it.y }
            val bl = remaining.minBy { it.x - it.y }
            return listOf(tl, tr, br, bl)
        }
    }
}
