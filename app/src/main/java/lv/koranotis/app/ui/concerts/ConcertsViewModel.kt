package lv.koranotis.app.ui.concerts

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import lv.koranotis.app.KoraNotisApp
import lv.koranotis.app.data.repository.LibraryRepository

class ConcertsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo: LibraryRepository = (application as KoraNotisApp).repository

    val programs = repo.observePrograms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val songs = repo.observeLibrary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun create(name: String) {
        viewModelScope.launch { repo.createProgram(name) }
    }

    fun delete(programId: Long) {
        viewModelScope.launch { repo.deleteProgram(programId) }
    }
}

class ConcertDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    private val repo: LibraryRepository = (application as KoraNotisApp).repository
    val programId: Long = checkNotNull(savedStateHandle["programId"])

    val songs = repo.observeProgramSongs(programId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val library = repo.observeLibrary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addSong(songId: Long) {
        viewModelScope.launch { repo.addSongToProgram(programId, songId) }
    }

    fun removeSong(songId: Long) {
        viewModelScope.launch { repo.removeSongFromProgram(programId, songId) }
    }

    fun moveUp(songId: Long) {
        viewModelScope.launch {
            val ids = songs.value.map { it.songId }.toMutableList()
            val index = ids.indexOf(songId)
            if (index > 0) {
                ids.removeAt(index)
                ids.add(index - 1, songId)
                repo.reorderProgram(programId, ids)
            }
        }
    }

    fun moveDown(songId: Long) {
        viewModelScope.launch {
            val ids = songs.value.map { it.songId }.toMutableList()
            val index = ids.indexOf(songId)
            if (index in 0 until ids.lastIndex) {
                ids.removeAt(index)
                ids.add(index + 1, songId)
                repo.reorderProgram(programId, ids)
            }
        }
    }
}
