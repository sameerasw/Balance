package com.sameerasw.balance.data

import androidx.sqlite.db.SupportSQLiteDatabase
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sameerasw.balance.data.local.MIGRATION_8_9
import java.io.File
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.DriverManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MigrationTest {
    private fun schema(version: Int): JsonObject =
        JsonParser
            .parseString(File("schemas/com.sameerasw.balance.data.local.BalanceDatabase/$version.json").readText())
            .asJsonObject
            .getAsJsonObject("database")

    private fun Connection.create(version: Int) =
        schema(version).getAsJsonArray("entities").map { it.asJsonObject }.forEach { entity ->
            val table = entity.get("tableName").asString
            createStatement().use { it.execute(entity.get("createSql").asString.replace("\${TABLE_NAME}", table)) }
        }

    private fun Connection.columns(): Map<String, Set<List<Any?>>> {
        val tables =
            createStatement().use { statement ->
                val rows = statement.executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'")
                buildList { while (rows.next()) add(rows.getString(1)) }
            }
        return tables.associateWith { table ->
            createStatement().use { statement ->
                val rows = statement.executeQuery("PRAGMA table_info(`$table`)")
                buildSet { while (rows.next()) add(listOf(rows.getString("name"), rows.getString("type"), rows.getInt("notnull"), rows.getInt("pk"))) }
            }
        }
    }

    private fun Connection.asRoomDatabase(): SupportSQLiteDatabase =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SupportSQLiteDatabase::class.java)) { _, method, args ->
            check(method.name == "execSQL") { "Unexpected ${method.name}" }
            createStatement().use { it.execute(args[0] as String) }
            null
        } as SupportSQLiteDatabase

    @Test
    fun version9MatchesAFreshInstallAndKeepsTransactions() {
        DriverManager.getConnection("jdbc:sqlite::memory:").use { upgraded ->
            upgraded.create(8)
            upgraded.createStatement().use {
                it.execute("INSERT INTO transactions (type, amount_cents, note, timestamp) VALUES ('DEPOSIT', 1250, 'kept', 42)")
            }
            MIGRATION_8_9.migrate(upgraded.asRoomDatabase())

            DriverManager.getConnection("jdbc:sqlite::memory:").use { fresh ->
                fresh.create(9)
                assertEquals(fresh.columns(), upgraded.columns())
            }
            upgraded.createStatement().use {
                val row = it.executeQuery("SELECT amount_cents, note, payout_key FROM transactions")
                row.next()
                assertEquals(1250L, row.getLong(1))
                assertEquals("kept", row.getString(2))
                assertNull(row.getString(3))
            }
        }
    }
}
