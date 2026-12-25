package com.sameerasw.balance.gumroad.data

import android.content.Context
import android.util.AtomicFile
import com.google.gson.Gson
import java.io.File

// Holds buyers' emails, so it lives where backups don't reach
class GumroadCache(
    context: Context,
    private val gson: Gson,
) {
    private val directory = context.noBackupFilesDir

    fun <T> read(
        name: String,
        type: Class<T>,
    ): T? = runCatching { file(name).openRead().bufferedReader().use { gson.fromJson(it, type) } }.getOrNull()

    fun write(
        name: String,
        value: Any,
    ) {
        val file = file(name)
        runCatching {
            val stream = file.startWrite()
            try {
                stream.write(gson.toJson(value).toByteArray())
                file.finishWrite(stream)
            } catch (e: Exception) {
                file.failWrite(stream)
                throw e
            }
        }
    }

    fun delete(name: String) = file(name).delete()

    fun clear() = listOf(SALES, PRODUCTS).forEach(::delete)

    private fun file(name: String) = AtomicFile(File(directory, name))

    companion object {
        const val SALES = "gumroad_sales.json"
        const val PRODUCTS = "gumroad_products.json"
    }
}
