package com.sameerasw.balance.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.util.UUID

// Copies icons into app storage: photo picker URIs only grant temporary access, and web images
// are downloaded once so they keep working offline.
object CategoryImageStore {
    private const val DIRECTORY = "category_icons"
    private const val MAX_SIZE_PX = 512
    private const val MAX_DOWNLOAD_BYTES = 10 * 1024 * 1024
    private const val TIMEOUT_MS = 15_000

    fun isWebUrl(text: String): Boolean {
        val uri = Uri.parse(text.trim())
        return (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank()
    }

    // Accepts a device content URI or an http(s) URL; returns the saved file path, or null on failure.
    suspend fun import(
        context: Context,
        source: Uri,
    ): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val imageSource =
                    if (source.scheme == "http" || source.scheme == "https") {
                        ImageDecoder.createSource(ByteBuffer.wrap(download(source)))
                    } else {
                        ImageDecoder.createSource(context.contentResolver, source)
                    }
                val bitmap =
                    ImageDecoder.decodeBitmap(imageSource) { decoder, info, _ ->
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

    private fun download(url: Uri): ByteArray {
        val connection = URL(url.toString()).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = true
            check(connection.responseCode in 200..299) { "HTTP ${connection.responseCode}" }
            check(connection.contentLengthLong <= MAX_DOWNLOAD_BYTES) { "Image too large" }
            connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    total += read
                    check(total <= MAX_DOWNLOAD_BYTES) { "Image too large" }
                    output.write(buffer, 0, read)
                }
                return output.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun directory(context: Context): File = File(context.filesDir, DIRECTORY).apply { mkdirs() }
}
