package com.sameerasw.balance.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// v2: adds categories and links transactions to them. SQLite can't add a foreign key to an
// existing table, so transactions is rebuilt and every row is copied across unchanged.
val MIGRATION_1_2 =
    object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `categories` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`image_uri` TEXT)",
            )

            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `transactions_new` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`amount_cents` INTEGER NOT NULL, " +
                    "`note` TEXT NOT NULL, " +
                    "`timestamp` INTEGER NOT NULL, " +
                    "`category_id` INTEGER, " +
                    "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
            )
            db.execSQL(
                "INSERT INTO `transactions_new` (`id`, `type`, `amount_cents`, `note`, `timestamp`) " +
                    "SELECT `id`, `type`, `amount_cents`, `note`, `timestamp` FROM `transactions`",
            )
            db.execSQL("DROP TABLE `transactions`")
            db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_timestamp` ON `transactions` (`timestamp`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category_id` ON `transactions` (`category_id`)")
        }
    }

// v3: optional per-category color. A plain nullable column, so ALTER TABLE is enough.
val MIGRATION_2_3 =
    object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `categories` ADD COLUMN `color` INTEGER")
        }
    }

// v4: user-defined order for categories. Existing ones keep their creation order.
val MIGRATION_3_4 =
    object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `categories` ADD COLUMN `sort_order` INTEGER NOT NULL DEFAULT 0")
            db.execSQL("UPDATE `categories` SET `sort_order` = `id`")
        }
    }

// v5: repeating transactions. A new table only; existing data is untouched.
val MIGRATION_4_5 =
    object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `recurring_transactions` (" +
                    "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`type` TEXT NOT NULL, " +
                    "`amount_cents` INTEGER NOT NULL, " +
                    "`note` TEXT NOT NULL, " +
                    "`category_id` INTEGER, " +
                    "`frequency` TEXT NOT NULL, " +
                    "`start_at` INTEGER NOT NULL, " +
                    "`occurrences_created` INTEGER NOT NULL, " +
                    "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_transactions_category_id` ON `recurring_transactions` (`category_id`)",
            )
        }
    }

val MIGRATION_5_6 =
    object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `recurring_transactions` ADD COLUMN `is_stopped` INTEGER NOT NULL DEFAULT 0")
        }
    }

val MIGRATION_6_7 =
    object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `categories` ADD COLUMN `group_name` TEXT")
        }
    }

// v8: transactions logged from bank SMS, plus the balance the bank reported, used to drop repeated messages.
val MIGRATION_7_8 =
    object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `source` TEXT")
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `sms_balance_cents` INTEGER")
        }
    }

// v9: Gumroad payouts, and the deposit each one arrived as.
val MIGRATION_8_9 =
    object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `transactions` ADD COLUMN `payout_key` TEXT")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `gumroad_payouts` (" +
                    "`payout_key` TEXT NOT NULL, " +
                    "`amount_cents` INTEGER NOT NULL, " +
                    "`currency` TEXT NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`created_at` INTEGER NOT NULL, " +
                    "`processed_at` INTEGER, " +
                    "`processor` TEXT, " +
                    "`destination` TEXT, " +
                    "`is_upcoming` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`payout_key`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `gumroad_dismissed_payouts` (`payout_key` TEXT NOT NULL, PRIMARY KEY(`payout_key`))",
            )
        }
    }
