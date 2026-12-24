package com.sameerasw.balance.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

// Bumping the version needs a Migration in Migrations.kt added to the builder below; schemas are exported to app/schemas.
@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        RecurringTransactionEntity::class,
        GumroadPayoutEntity::class,
        DismissedPayoutEntity::class,
    ],
    version = 9,
    exportSchema = true,
)
abstract class BalanceDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    abstract fun categoryDao(): CategoryDao

    abstract fun recurringTransactionDao(): RecurringTransactionDao

    abstract fun gumroadDao(): GumroadDao

    abstract fun backupDao(): BackupDao

    companion object {
        private const val DATABASE_NAME = "balance.db"

        @Volatile
        private var instance: BalanceDatabase? = null

        fun getInstance(context: Context): BalanceDatabase =
            instance ?: synchronized(this) {
                instance ?: Room
                    .databaseBuilder(context.applicationContext, BalanceDatabase::class.java, DATABASE_NAME)
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                    )
                    .build()
                    .also { instance = it }
            }
    }
}
