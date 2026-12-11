package lv.koranotis.app

import android.app.Application
import lv.koranotis.app.data.repository.LibraryRepository

class KoraNotisApp : Application() {
    lateinit var repository: LibraryRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LibraryRepository(this)
    }
}
