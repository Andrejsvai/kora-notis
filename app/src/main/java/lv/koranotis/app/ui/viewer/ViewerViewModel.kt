package lv.koranotis.app.ui.viewer

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import lv.koranotis.app.KoraNotisApp
import lv.koranotis.app.data.repository.LibraryRepository

class ViewerViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    private val repo: LibraryRepository = (application as KoraNotisApp).repository

    val songId: Long = checkNotNull(savedStateHandle["songId"])
    val startPage: Int = savedStateHandle.get<Int>("startPage") ?: 0

    val pages = repo.observePages(songId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
