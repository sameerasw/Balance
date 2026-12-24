package com.sameerasw.balance.data.backup

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import com.sameerasw.balance.data.local.BalanceDatabase
import com.sameerasw.balance.data.local.CategoryEntity
import com.sameerasw.balance.data.local.DismissedPayoutEntity
import com.sameerasw.balance.data.local.RecurringTransactionEntity
import com.sameerasw.balance.data.local.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

// Everything in one JSON file: types (with their icons inlined), transactions and repeat schedules.
// Restoring replaces what's on the device; ids are kept, so links between them survive.
object BackupManager {
    private const val FORMAT_VERSION = 1
    private const val ICON_DIRECTORY = "category_icons"

    data class Counts(
        val categories: Int,
        val transactions: Int,
        val recurring: Int,
    )

    suspend fun export(
        context: Context,
        target: Uri,
    ): Counts =
        withContext(Dispatchers.IO) {
            val dao = BalanceDatabase.getInstance(context).backupDao()
            val categories = dao.categories()
            val transactions = dao.transactions()
            val rules = dao.recurringTransactions()

            val json =
                JSONObject()
                    .put("format", FORMAT_VERSION)
                    .put("exportedAt", System.currentTimeMillis())
                    .put("categories", JSONArray(categories.map { it.toJson() }))
                    .put("transactions", JSONArray(transactions.map { it.toJson() }))
                    .put("recurring", JSONArray(rules.map { it.toJson() }))
                    .put("dismissedPayouts", JSONArray(dao.dismissedPayouts()))

            context.contentResolver.openOutputStream(target, "wt")?.use { stream ->
                stream.write(json.toString().toByteArray())
            } ?: error("Couldn't open the backup file")
            Counts(categories.size, transactions.size, rules.size)
        }

    suspend fun restore(
        context: Context,
        source: Uri,
    ): Counts =
        withContext(Dispatchers.IO) {
            val text =
                context.contentResolver.openInputStream(source)?.use { it.readBytes().decodeToString() }
                    ?: error("Couldn't open the backup file")
            val json = JSONObject(text)
            require(json.optInt("format") in 1..FORMAT_VERSION) { "Unsupported backup" }

            val categories = json.getJSONArray("categories").objects().map { categoryFrom(context, it) }
            val transactions = json.getJSONArray("transactions").objects().map { transactionFrom(it) }
            val rules = json.getJSONArray("recurring").objects().map { ruleFrom(it) }

            val dismissedPayouts =
                json.optJSONArray("dismissedPayouts")?.let { keys -> (0 until keys.length()).map { DismissedPayoutEntity(keys.getString(it)) } }.orEmpty()

            val database = BalanceDatabase.getInstance(context)
            val dao = database.backupDao()
            database.withTransaction {
                // Children first, so nothing points at a type that's already gone.
                dao.deleteRecurringTransactions()
                dao.deleteTransactions()
                dao.deleteCategories()
                dao.deleteDismissedPayouts()
                dao.insertCategories(categories)
                dao.insertTransactions(transactions)
                dao.insertRecurringTransactions(rules)
                dao.insertDismissedPayouts(dismissedPayouts)
            }
            Counts(categories.size, transactions.size, rules.size)
        }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    private fun JSONObject.optLongOrNull(key: String): Long? = if (isNull(key) || !has(key)) null else getLong(key)

    private fun JSONObject.optIntOrNull(key: String): Int? = if (isNull(key) || !has(key)) null else getInt(key)

    private fun JSONObject.optStringOrNull(key: String): String? = if (isNull(key) || !has(key)) null else getString(key)

    private fun CategoryEntity.toJson(): JSONObject {
        val icon = imageUri?.let { File(it) }?.takeIf { it.isFile }?.readBytes()
        return JSONObject()
            .put("id", id)
            .put("name", name)
            .put("type", type)
            .put("color", color ?: JSONObject.NULL)
            .put("sortOrder", sortOrder)
            .put("group", groupName ?: JSONObject.NULL)
            .put("icon", icon?.let { Base64.encodeToString(it, Base64.NO_WRAP) } ?: JSONObject.NULL)
    }

    // Inlined icons are written back into app storage as new files.
    private fun categoryFrom(
        context: Context,
        json: JSONObject,
    ): CategoryEntity {
        val iconPath =
            json.optStringOrNull("icon")?.let { encoded ->
                val directory = File(context.filesDir, ICON_DIRECTORY).apply { mkdirs() }
                val file = File(directory, "${UUID.randomUUID()}.webp")
                file.writeBytes(Base64.decode(encoded, Base64.NO_WRAP))
                file.absolutePath
            }
        return CategoryEntity(
            id = json.getLong("id"),
            name = json.getString("name"),
            type = json.getString("type"),
            imageUri = iconPath,
            color = json.optIntOrNull("color"),
            sortOrder = json.optInt("sortOrder"),
            groupName = json.optStringOrNull("group"),
        )
    }

    private fun TransactionEntity.toJson(): JSONObject =
        JSONObject()
            .put("id", id)
            .put("type", type)
            .put("amountCents", amountCents)
            .put("note", note)
            .put("timestamp", timestamp)
            .put("categoryId", categoryId ?: JSONObject.NULL)
            .put("source", source ?: JSONObject.NULL)
            .put("smsBalanceCents", smsBalanceCents ?: JSONObject.NULL)
            .put("payoutKey", payoutKey ?: JSONObject.NULL)

    private fun transactionFrom(json: JSONObject): TransactionEntity =
        TransactionEntity(
            id = json.getLong("id"),
            type = json.getString("type"),
            amountCents = json.getLong("amountCents"),
            note = json.optString("note"),
            timestamp = json.getLong("timestamp"),
            categoryId = json.optLongOrNull("categoryId"),
            source = json.optStringOrNull("source"),
            smsBalanceCents = json.optLongOrNull("smsBalanceCents"),
            payoutKey = json.optStringOrNull("payoutKey"),
        )

    private fun RecurringTransactionEntity.toJson(): JSONObject =
        JSONObject()
            .put("id", id)
            .put("type", type)
            .put("amountCents", amountCents)
            .put("note", note)
            .put("categoryId", categoryId ?: JSONObject.NULL)
            .put("frequency", frequency)
            .put("startAt", startAt)
            .put("occurrencesCreated", occurrencesCreated)
            .put("isStopped", isStopped)

    private fun ruleFrom(json: JSONObject): RecurringTransactionEntity =
        RecurringTransactionEntity(
            id = json.getLong("id"),
            type = json.getString("type"),
            amountCents = json.getLong("amountCents"),
            note = json.optString("note"),
            categoryId = json.optLongOrNull("categoryId"),
            frequency = json.getString("frequency"),
            startAt = json.getLong("startAt"),
            occurrencesCreated = json.getInt("occurrencesCreated"),
            isStopped = json.optBoolean("isStopped"),
        )
}
