package lv.koranotis.app.util

import android.graphics.Bitmap

/**
 * Holds the in-flight custom-scan capture between CameraX and corner-edit screens.
 * Cleared after save or cancel.
 */
object ScanSession {
    @Volatile
    var capture: Bitmap? = null

    @Volatile
    var detectedQuad: DocumentQuad? = null

    fun clear() {
        capture = null
        detectedQuad = null
    }
}
