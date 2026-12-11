package lv.koranotis.app

import android.app.Application
import android.util.Log
import lv.koranotis.app.data.repository.LibraryRepository
import lv.koranotis.app.util.OpenCvInit

class KoraNotisApp : Application() {
    lateinit var repository: LibraryRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LibraryRepository(this)
        val ok = OpenCvInit.ensureLoaded()
        Log.i("KoraNotisApp", "OpenCV ready=$ok")
    }
}
