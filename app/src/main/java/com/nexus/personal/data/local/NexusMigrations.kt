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

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
