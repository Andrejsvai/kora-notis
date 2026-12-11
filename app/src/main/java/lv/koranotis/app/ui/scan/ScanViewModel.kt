package lv.koranotis.app.ui.scan

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import lv.koranotis.app.KoraNotisApp
import lv.koranotis.app.data.repository.LibraryRepository

class ScanViewModel(application: Application) : AndroidViewModel(application) {
    private val repo: LibraryRepository = (application as KoraNotisApp).repository

    fun importScans(uris: List<Uri>, title: String, onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val id = runCatching { repo.importScannedPages(uris, title) }.getOrNull()
            if (id != null) onDone(id)
        }
    }

    fun importProcessedBitmap(bitmap: Bitmap, title: String, onDone: (Long) -> Unit) {
        viewModelScope.launch {
            val id = runCatching {
                val page = repo.storage().saveBitmapPage(bitmap, intoScans = true)
                // Reuse scanned-page import path via temporary file URI list is awkward;
                // persist through repository helper.
                repo.importProcessedPages(listOf(page), title)
            }.getOrNull()
            if (id != null) onDone(id)
        }
    }
}
