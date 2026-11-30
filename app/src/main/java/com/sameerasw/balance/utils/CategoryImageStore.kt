package com.sameerasw.balance.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

// Copies picked icons into app storage: photo picker URIs only grant temporary access.
object CategoryImageStore {
    private const val DIRECTORY = "category_icons"
    private const val MAX_SIZE_PX = 512

    suspend fun import(
        context: Context,
        source: Uri,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bitmap =
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, source)) { decoder, info, _ ->
                        val largest = maxOf(info.size.width, info.size.height)
                        if (largest > MAX_SIZE_PX) {
                            val scale = MAX_SIZE_PX.toFloat() / largest
                            decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
                        }
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                val file = File(directory(context), "${UUID.randomUUID()}.webp")
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 90, it) }
                file.absolutePath
            }.getOrNull()
        }

    // Only removes files this store created, never an arbitrary path.
    suspend fun delete(
        context: Context,
        path: String?,
    ) {
        if (path == null) return
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (file.parentFile?.canonicalPath == directory(context).canonicalPath) file.delete()
        }
    }

    private fun directory(context: Context): File = File(context.filesDir, DIRECTORY).apply { mkdirs() }
}
