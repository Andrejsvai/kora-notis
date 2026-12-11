package lv.koranotis.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedPage(
    val file: File,
    val mimeType: String,
    val width: Int,
    val height: Int,
)

class ScoreStorage(private val context: Context) {

    private val scoresDir: File
        get() = File(context.filesDir, "scores").also { it.mkdirs() }

    private val scansDir: File
        get() = File(context.filesDir, "scans").also { it.mkdirs() }

    suspend fun importUri(uri: Uri, displayName: String?): Pair<String, List<ImportedPage>> =
        withContext(Dispatchers.IO) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val title = displayName?.substringBeforeLast('.')?.ifBlank { null }
                ?: "Dziesma ${System.currentTimeMillis() % 10_000}"

            when {
                mime == "application/pdf" || uri.toString().endsWith(".pdf", ignoreCase = true) -> {
                    title to importPdf(uri)
                }
                mime.startsWith("image/") || isImageUri(uri) -> {
                    title to listOf(importImage(uri))
                }
                else -> {
                    // Best-effort: try PDF first, then image copy
                    runCatching { title to importPdf(uri) }.getOrElse {
                        title to listOf(importImage(uri))
                    }
                }
            }
        }

    suspend fun saveBitmapPage(bitmap: Bitmap, intoScans: Boolean = false): ImportedPage =
        withContext(Dispatchers.IO) {
            val dir = if (intoScans) scansDir else scoresDir
            val file = File(dir, "page_${UUID.randomUUID()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            ImportedPage(
                file = file,
                mimeType = "image/png",
                width = bitmap.width,
                height = bitmap.height,
            )
        }

    suspend fun copyScanUris(uris: List<Uri>): List<ImportedPage> =
        withContext(Dispatchers.IO) {
            uris.map { uri ->
                val file = File(scansDir, "scan_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(file).use { output -> input.copyTo(output) }
                } ?: error("Cannot read scan uri: $uri")
                val bounds = decodeBounds(file)
                ImportedPage(
                    file = file,
                    mimeType = "image/jpeg",
                    width = bounds.first,
                    height = bounds.second,
                )
            }
        }

    private fun importPdf(uri: Uri): List<ImportedPage> {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("Cannot open PDF")
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                val pages = mutableListOf<ImportedPage>()
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        // Render at 2x for readable score detail; viewer tiles further as needed.
                        val width = page.width * 2
                        val height = page.height * 2
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        val file = File(scoresDir, "pdf_${UUID.randomUUID()}_$i.png")
                        FileOutputStream(file).use { out ->
                            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                        }
                        bitmap.recycle()
                        pages += ImportedPage(file, "image/png", width, height)
                    }
                }
                return pages
            }
        }
    }

    private fun importImage(uri: Uri): ImportedPage {
        val file = File(scoresDir, "img_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output -> input.copyTo(output) }
        } ?: error("Cannot read image")
        val bounds = decodeBounds(file)
        return ImportedPage(file, "image/jpeg", bounds.first, bounds.second)
    }

    private fun isImageUri(uri: Uri): Boolean {
        val path = uri.toString().lowercase()
        return path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") ||
            path.endsWith(".webp")
    }

    private fun decodeBounds(file: File): Pair<Int, Int> {
        val options = android.graphics.BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        android.graphics.BitmapFactory.decodeFile(file.absolutePath, options)
        return options.outWidth to options.outHeight
    }

    fun fileFromUriString(uriString: String): File {
        return if (uriString.startsWith("file:")) {
            File(Uri.parse(uriString).path!!)
        } else {
            File(uriString)
        }
    }
}
