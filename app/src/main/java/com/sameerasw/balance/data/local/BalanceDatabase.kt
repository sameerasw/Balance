package com.sameerasw.balance.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Bumping the version needs a Migration added to the builder below; schemas are exported to app/schemas.
@Database(
    entities = [TransactionEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class BalanceDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        private const val DATABASE_NAME = "balance.db"

        @Volatile
        private var instance: BalanceDatabase? = null

        fun getInstance(context: Context): BalanceDatabase =
            instance ?: synchronized(this) {
                instance ?: Room
                    .databaseBuilder(context.applicationContext, BalanceDatabase::class.java, DATABASE_NAME)
                    .build()
                    .also { instance = it }
            }
    }
}
