package com.pasoatrazo.data.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.pasoatrazo.domain.repo.ExportResult
import com.pasoatrazo.domain.repo.ImageExporter
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Writes and shares images without a single storage permission:
 *
 * - API 29+ inserts through MediaStore into `Pictures/Paso a Trazo`, which needs no permission.
 * - API 24..28 cannot insert into MediaStore without WRITE_EXTERNAL_STORAGE, so the caller opens
 *   the Storage Access Framework picker and the bytes go to the returned uri instead.
 * - Sharing always goes through a FileProvider content uri, never a file:// path.
 */
class MediaStoreImageExporter(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
    private val authority: String,
) : ImageExporter {

    override suspend fun saveToGallery(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): ExportResult = withContext(ioDispatcher) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return@withContext ExportResult.NeedsDocumentPicker
        }
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/$ALBUM_NAME",
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        } catch (error: RuntimeException) {
            null
        } ?: return@withContext ExportResult.Failed("No se pudo crear la imagen en la galería")

        try {
            val stream = resolver.openOutputStream(uri)
                ?: run {
                    resolver.delete(uri, null, null)
                    return@withContext ExportResult.Failed("No se pudo abrir el archivo de destino")
                }
            stream.use { it.write(bytes) }
        } catch (error: IOException) {
            runCatching { resolver.delete(uri, null, null) }
            return@withContext ExportResult.Failed(error.message ?: "Error al escribir la imagen")
        }

        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)

        ExportResult.Saved(uri.toString())
    }

    override suspend fun saveToUri(
        bytes: ByteArray,
        uri: String,
        mimeType: String,
    ): ExportResult = withContext(ioDispatcher) {
        val parsed = runCatching { Uri.parse(uri) }.getOrNull()
            ?: return@withContext ExportResult.Failed("Destino inválido")

        try {
            val stream = context.contentResolver.openOutputStream(parsed)
                ?: return@withContext ExportResult.Failed("No se pudo abrir el destino elegido")
            stream.use { it.write(bytes) }
            ExportResult.Saved(uri)
        } catch (error: Exception) {
            ExportResult.Failed(error.message ?: "Error al guardar el archivo")
        }
    }

    override suspend fun shareImage(
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        chooserTitle: String,
    ): ExportResult = withContext(ioDispatcher) {
        try {
            val shareDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val file = File(shareDir, fileName)
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(context, authority, file)

            val send = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            ExportResult.Saved(uri.toString())
        } catch (error: Exception) {
            ExportResult.Failed(error.message ?: "No se pudo compartir")
        }
    }

    companion object {
        const val ALBUM_NAME = "Paso a Trazo"
    }
}
