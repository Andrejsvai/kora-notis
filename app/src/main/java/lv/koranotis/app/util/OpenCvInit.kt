package lv.koranotis.app.util

import android.util.Log
import org.opencv.android.OpenCVLoader

object OpenCvInit {
    @Volatile
    var ready: Boolean = false
        private set

    fun ensureLoaded(): Boolean {
        if (ready) return true
        synchronized(this) {
            if (ready) return true
            ready = OpenCVLoader.initLocal()
            if (!ready) {
                Log.e("OpenCvInit", "OpenCV initLocal() failed")
            }
            return ready
        }
    }
}
