package lv.koranotis.app.ui.edit

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import lv.koranotis.app.KoraNotisApp
import lv.koranotis.app.data.repository.LibraryRepository
import lv.koranotis.app.util.ImageEditPipeline

data class PhotoEditUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val documentBw: Boolean = false,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 0f,
    val cropBottom: Float = 0f,
    val preview: Bitmap? = null,
    val error: String? = null,
)

class PhotoEditViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    private val repo: LibraryRepository = (application as KoraNotisApp).repository
    val songId: Long = checkNotNull(savedStateHandle["songId"])
    val pageId: Long = checkNotNull(savedStateHandle["pageId"])

    private val _state = MutableStateFlow(PhotoEditUiState())
    val state: StateFlow<PhotoEditUiState> = _state.asStateFlow()

    private var source: Bitmap? = null

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        _state.update { it.copy(loading = true, error = null) }
        runCatching {
            withContext(Dispatchers.IO) {
                val uri = repo.observePages(songId).first()
                    .first { it.id == pageId }.uri
                BitmapFactory.decodeFile(uri) ?: error("Cannot decode page")
            }
        }.onSuccess { bmp ->
            source?.recycle()
            source = bmp
            rebuildPreview()
        }.onFailure { e ->
            _state.update { it.copy(loading = false, error = e.message) }
        }
    }

    fun setBrightness(value: Float) {
        _state.update { it.copy(brightness = value) }
        viewModelScope.launch { rebuildPreview() }
    }

    fun setContrast(value: Float) {
        _state.update { it.copy(contrast = value) }
        viewModelScope.launch { rebuildPreview() }
    }

    fun toggleDocumentBw() {
        _state.update { it.copy(documentBw = !it.documentBw) }
        viewModelScope.launch { rebuildPreview() }
    }

    fun rotate() {
        viewModelScope.launch {
            val src = source ?: return@launch
            val rotated = withContext(Dispatchers.Default) { ImageEditPipeline.rotate90(src) }
            if (src !== rotated) src.recycle()
            source = rotated
            rebuildPreview()
        }
    }

    fun nudgeCrop(delta: Float = 0.05f) {
        _state.update {
            it.copy(
                cropLeft = (it.cropLeft + delta).coerceIn(0f, 0.35f),
                cropTop = (it.cropTop + delta).coerceIn(0f, 0.35f),
                cropRight = (it.cropRight + delta).coerceIn(0f, 0.35f),
                cropBottom = (it.cropBottom + delta).coerceIn(0f, 0.35f),
            )
        }
        viewModelScope.launch { rebuildPreview() }
    }

    fun resetCrop() {
        _state.update {
            it.copy(cropLeft = 0f, cropTop = 0f, cropRight = 0f, cropBottom = 0f)
        }
        viewModelScope.launch { rebuildPreview() }
    }

    fun save(onDone: () -> Unit) {
        viewModelScope.launch {
            val preview = _state.value.preview ?: return@launch
            _state.update { it.copy(saving = true) }
            runCatching { repo.saveEditedBitmap(pageId, songId, preview) }
            _state.update { it.copy(saving = false) }
            onDone()
        }
    }

    private suspend fun rebuildPreview() {
        val src = source ?: return
        val s = _state.value
        val preview = withContext(Dispatchers.Default) {
            var working: Bitmap = src
            val cropped = if (s.cropLeft > 0f || s.cropTop > 0f || s.cropRight > 0f || s.cropBottom > 0f) {
                ImageEditPipeline.crop(src, s.cropLeft, s.cropTop, s.cropRight, s.cropBottom)
            } else {
                null
            }
            if (cropped != null) working = cropped
            ImageEditPipeline.applyPreview(
                src = working,
                brightness = s.brightness,
                contrast = s.contrast,
                documentBw = s.documentBw,
            ).also {
                if (cropped != null && cropped !== it) cropped.recycle()
            }
        }
        _state.update { it.copy(loading = false, preview = preview) }
    }
}
