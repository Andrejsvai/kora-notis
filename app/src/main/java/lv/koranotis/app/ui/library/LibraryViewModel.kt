package lv.koranotis.app.ui.library

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import lv.koranotis.app.KoraNotisApp
import lv.koranotis.app.data.local.SongWithCategory
import lv.koranotis.app.data.repository.LibraryRepository

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repo: LibraryRepository = (application as KoraNotisApp).repository

    val songs: StateFlow<List<SongWithCategory>> = repo.observeLibrary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categories = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun importUri(uri: Uri, displayName: String?) {
        viewModelScope.launch {
            runCatching { repo.importFromUri(uri, displayName) }
        }
    }

    fun deleteSong(songId: Long) {
        viewModelScope.launch { repo.deleteSong(songId) }
    }

    fun renameSong(songId: Long, title: String) {
        viewModelScope.launch { repo.renameSong(songId, title) }
    }

    fun setCategory(songId: Long, categoryId: Long?) {
        viewModelScope.launch { repo.setSongCategory(songId, categoryId) }
    }
}
