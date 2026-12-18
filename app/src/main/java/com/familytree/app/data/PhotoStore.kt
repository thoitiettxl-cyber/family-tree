package com.familytree.app.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PhotoStore(context: Context) {
    private val appContext = context.applicationContext

    suspend fun importFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        var target: File? = null
        try {
            val resolver = appContext.contentResolver
            val mime = resolver.getType(uri)?.lowercase()
            val extension = when (mime) {
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val dir = File(appContext.filesDir, "photos")
            if (!dir.exists() && !dir.mkdirs()) return@withContext null
            val inputStream = resolver.openInputStream(uri) ?: return@withContext null
            val file = File(dir, "${UUID.randomUUID()}.$extension")
            target = file
            inputStream.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        } catch (e: Exception) {
            target?.delete()
            null
        }
    }

    fun delete(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
            // Ignore cleanup failures.
        }
    }
}
