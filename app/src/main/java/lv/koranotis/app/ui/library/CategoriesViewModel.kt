package lv.koranotis.app.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import lv.koranotis.app.KoraNotisApp
import lv.koranotis.app.data.local.CategoryEntity
import lv.koranotis.app.data.repository.LibraryRepository

class CategoriesViewModel(application: Application) : AndroidViewModel(application) {
    private val repo: LibraryRepository = (application as KoraNotisApp).repository

    val categories = repo.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun add(name: String) {
        viewModelScope.launch { repo.addCategory(name) }
    }

    fun delete(category: CategoryEntity) {
        viewModelScope.launch { repo.deleteCategory(category) }
    }
}
