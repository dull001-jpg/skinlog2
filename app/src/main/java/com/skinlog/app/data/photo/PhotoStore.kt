package com.skinlog.app.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.max

/**
 * Photos live in app-private storage. They are re-encoded on import, which limits size
 * and drops metadata such as location.
 */
class PhotoStore(private val context: Context) {
    private val directory: File get() = File(context.filesDir, "photos").apply { mkdirs() }
    private val captureFile: File get() = File(File(context.cacheDir, "capture").apply { mkdirs() }, "capture.jpg")

    fun file(name: String) = File(directory, name)

    /** Uri handed to the system camera app. */
    fun captureUri(): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.files", captureFile)

    suspend fun importCapture(): String = try {
        save(ImageDecoder.createSource(captureFile))
    } finally {
        captureFile.delete()
    }

    suspend fun import(uri: Uri): String = save(ImageDecoder.createSource(context.contentResolver, uri))

    private suspend fun save(source: ImageDecoder.Source): String = withContext(Dispatchers.IO) {
        val bitmap = decode(source, 1600)
        val name = "${UUID.randomUUID()}.jpg"
        file(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        bitmap.recycle()
        name
    }

    suspend fun load(name: String, maxSize: Int): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { decode(ImageDecoder.createSource(file(name)), maxSize) }.getOrNull()
    }

    private fun decode(source: ImageDecoder.Source, maxSize: Int): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            if (longest > maxSize) {
                val scale = maxSize.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
        }

    fun delete(name: String) { file(name).delete() }

    fun deleteAll() {
        directory.listFiles()?.forEach { it.delete() }
        captureFile.delete()
    }
}
