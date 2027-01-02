package com.nexus.personal.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Versioned Room migrations for Nexus.
 *
 * Policy:
 * - Never use fallbackToDestructiveMigration() in production builds.
 * - Whenever [NexusDatabase] version is bumped, add an explicit Migration(old, new) here,
 *   export the new schema JSON to `app/schemas/`, and add a MigrationTestHelper test.
 */
object NexusMigrations {

    /**
     * v1 -> v2: Adds `goal_progress_logs` table for manual goal progress history.
     * Existing goals, milestones, objectives, tasks, habits, logs, and availability are untouched.
     */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `goal_progress_logs` (
                    `id` TEXT NOT NULL,
                    `goal_id` TEXT NOT NULL,
                    `recorded_date` TEXT NOT NULL,
                    `value` REAL NOT NULL,
                    `note` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`goal_id`) REFERENCES `goals`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_goal_progress_logs_goal_id` ON `goal_progress_logs` (`goal_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_goal_progress_logs_recorded_date` ON `goal_progress_logs` (`recorded_date`)"
            )
        }
    }

    /**
     * v2 -> v3: Adds personal finance tables (strictly integer paisa Long amounts).
     * Existing planning tables are completely untouched.
     */
    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `finance_accounts` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `opening_balance_paisa` INTEGER NOT NULL,
                    `opening_balance_date` TEXT NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_accounts_is_archived` ON `finance_accounts` (`is_archived`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `finance_categories` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_categories_type` ON `finance_categories` (`type`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_categories_is_archived` ON `finance_categories` (`is_archived`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `debts` (
                    `id` TEXT NOT NULL,
                    `direction` TEXT NOT NULL,
                    `person_name` TEXT NOT NULL,
                    `principal_paisa` INTEGER NOT NULL,
                    `issue_date` TEXT NOT NULL,
                    `due_date` TEXT,
                    `status` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_direction` ON `debts` (`direction`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_debts_status` ON `debts` (`status`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `finance_transactions` (
                    `id` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `amount_paisa` INTEGER NOT NULL,
                    `account_id` TEXT NOT NULL,
                    `destination_account_id` TEXT,
                    `transfer_group_id` TEXT,
                    `category_id` TEXT,
                    `debt_id` TEXT,
                    `refund_of_transaction_id` TEXT,
                    `transaction_date` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`account_id`) REFERENCES `finance_accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`destination_account_id`) REFERENCES `finance_accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`category_id`) REFERENCES `finance_categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`refund_of_transaction_id`) REFERENCES `finance_transactions`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_account_id` ON `finance_transactions` (`account_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_destination_account_id` ON `finance_transactions` (`destination_account_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_category_id` ON `finance_transactions` (`category_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_debt_id` ON `finance_transactions` (`debt_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_refund_of_transaction_id` ON `finance_transactions` (`refund_of_transaction_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_transaction_date` ON `finance_transactions` (`transaction_date`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_type` ON `finance_transactions` (`type`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `category_budgets` (
                    `id` TEXT NOT NULL,
                    `category_id` TEXT NOT NULL,
                    `year` INTEGER NOT NULL,
                    `month` INTEGER NOT NULL,
                    `limit_paisa` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`category_id`) REFERENCES `finance_categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent()
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_category_budgets_category_id_year_month` ON `category_budgets` (`category_id`, `year`, `month`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_budgets_year_month` ON `category_budgets` (`year`, `month`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `savings_goals` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `target_paisa` INTEGER NOT NULL,
                    `target_date` TEXT,
                    `linked_account_id` TEXT,
                    `manual_progress_paisa` INTEGER,
                    `note` TEXT NOT NULL,
                    `is_archived` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`linked_account_id`) REFERENCES `finance_accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_linked_account_id` ON `savings_goals` (`linked_account_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_is_archived` ON `savings_goals` (`is_archived`)")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
}
