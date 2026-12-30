package com.nexus.personal.data.local

import androidx.room.migration.Migration

/**
 * Versioned Room migrations for Nexus.
 *
 * Policy:
 * - Never use fallbackToDestructiveMigration() in production builds.
 * - Whenever [NexusDatabase] version is bumped, add an explicit Migration(old, new) here,
 *   export the new schema JSON to `app/schemas/`, and add a MigrationTestHelper test.
 */
object NexusMigrations {
    val ALL: Array<Migration> = emptyArray()
}
