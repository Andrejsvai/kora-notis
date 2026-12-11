package lv.koranotis.app.data.repository

import android.content.Context
import android.net.Uri
import lv.koranotis.app.data.local.CategoryEntity
import lv.koranotis.app.data.local.ConcertProgramEntity
import lv.koranotis.app.data.local.ConcertProgramSongEntity
import lv.koranotis.app.data.local.KoraDatabase
import lv.koranotis.app.data.local.ScorePageEntity
import lv.koranotis.app.data.local.SongEntity
import lv.koranotis.app.util.ImportedPage
import lv.koranotis.app.util.ScoreStorage

class LibraryRepository(
    context: Context,
    private val db: KoraDatabase = KoraDatabase.get(context),
    private val storage: ScoreStorage = ScoreStorage(context),
) {
    private val categoryDao = db.categoryDao()
    private val songDao = db.songDao()
    private val pageDao = db.scorePageDao()
    private val programDao = db.concertProgramDao()

    fun observeLibrary() = songDao.observeLibrary()
    fun observeCategories() = categoryDao.observeAll()
    fun observePages(songId: Long) = pageDao.observePages(songId)
    fun observePrograms() = programDao.observeAll()
    fun observeProgramSongs(programId: Long) = programDao.observeProgramSongs(programId)

    suspend fun addCategory(name: String): Long {
        return categoryDao.insert(CategoryEntity(name = name.trim()))
    }

    suspend fun deleteCategory(category: CategoryEntity) {
        categoryDao.delete(category)
    }

    suspend fun renameSong(songId: Long, title: String) {
        val song = songDao.getById(songId) ?: return
        songDao.update(song.copy(title = title.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun setSongCategory(songId: Long, categoryId: Long?) {
        val song = songDao.getById(songId) ?: return
        songDao.update(song.copy(categoryId = categoryId, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteSong(songId: Long) {
        val pages = pageDao.getPages(songId)
        pages.forEach { page ->
            runCatching { storage.fileFromUriString(page.uri).delete() }
        }
        songDao.deleteById(songId)
    }

    suspend fun importFromUri(uri: Uri, displayName: String?, sourceType: String = "import"): Long {
        val (title, pages) = storage.importUri(uri, displayName)
        return persistSong(title, sourceType, pages)
    }

    suspend fun importScannedPages(uris: List<Uri>, title: String): Long {
        val pages = storage.copyScanUris(uris)
        return persistSong(title.ifBlank { "Skenējums" }, "scan", pages)
    }

    suspend fun importProcessedPages(pages: List<ImportedPage>, title: String): Long {
        return persistSong(title.ifBlank { "Skenējums" }, "scan", pages)
    }

    suspend fun replacePageImage(pageId: Long, songId: Long, page: ImportedPage) {
        val existing = pageDao.getPages(songId).firstOrNull { it.id == pageId } ?: return
        runCatching { storage.fileFromUriString(existing.uri).delete() }
        pageDao.update(
            existing.copy(
                uri = page.file.absolutePath,
                mimeType = page.mimeType,
                width = page.width,
                height = page.height,
            ),
        )
        songDao.getById(songId)?.let {
            songDao.update(it.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun saveEditedBitmap(pageId: Long, songId: Long, bitmap: android.graphics.Bitmap) {
        val imported = storage.saveBitmapPage(bitmap)
        replacePageImage(pageId, songId, imported)
    }

    private suspend fun persistSong(
        title: String,
        sourceType: String,
        pages: List<ImportedPage>,
    ): Long {
        val songId = songDao.insert(
            SongEntity(
                title = title,
                sourceType = sourceType,
            ),
        )
        pageDao.insertAll(
            pages.mapIndexed { index, page ->
                ScorePageEntity(
                    songId = songId,
                    pageIndex = index,
                    uri = page.file.absolutePath,
                    mimeType = page.mimeType,
                    width = page.width,
                    height = page.height,
                )
            },
        )
        return songId
    }

    suspend fun createProgram(name: String): Long {
        return programDao.insert(ConcertProgramEntity(name = name.trim()))
    }

    suspend fun deleteProgram(programId: Long) {
        programDao.deleteById(programId)
    }

    suspend fun addSongToProgram(programId: Long, songId: Long) {
        val next = programDao.maxSortOrder(programId) + 1
        programDao.insertProgramSong(
            ConcertProgramSongEntity(
                programId = programId,
                songId = songId,
                sortOrder = next,
            ),
        )
        programDao.getById(programId)?.let {
            programDao.update(it.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun removeSongFromProgram(programId: Long, songId: Long) {
        programDao.removeSong(programId, songId)
    }

    suspend fun reorderProgram(programId: Long, songIds: List<Long>) {
        programDao.replaceOrder(programId, songIds)
    }

    fun storage(): ScoreStorage = storage
}
