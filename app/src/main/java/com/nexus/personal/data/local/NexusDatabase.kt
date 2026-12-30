package com.nexus.personal.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nexus.personal.data.local.dao.GoalDao
import com.nexus.personal.data.local.dao.GoalProgressLogDao
import com.nexus.personal.data.local.dao.HabitDao
import com.nexus.personal.data.local.dao.MilestoneDao
import com.nexus.personal.data.local.dao.MonthlyObjectiveDao
import com.nexus.personal.data.local.dao.TaskDao
import com.nexus.personal.data.local.dao.WeeklyAvailabilityDao
import com.nexus.personal.data.local.entity.GoalEntity
import com.nexus.personal.data.local.entity.GoalProgressLogEntity
import com.nexus.personal.data.local.entity.HabitEntity
import com.nexus.personal.data.local.entity.HabitLogEntity
import com.nexus.personal.data.local.entity.MilestoneEntity
import com.nexus.personal.data.local.entity.MonthlyObjectiveEntity
import com.nexus.personal.data.local.entity.TaskEntity
import com.nexus.personal.data.local.entity.WeeklyAvailabilityEntity

/**
 * Local-first SQLite database for Nexus planning & execution data (Phase 02).
 *
 * Note on encryption honesty: This uses standard Room/SQLite and is NOT yet encrypted at the
 * file level with SQLCipher. See docs/DATA_AND_PRIVACY.md for status and open decisions.
 *
 * Finance entities are intentionally deferred to Phase 05.
 */
@Database(
    entities = [
        GoalEntity::class,
        MilestoneEntity::class,
        GoalProgressLogEntity::class,
        MonthlyObjectiveEntity::class,
        TaskEntity::class,
        HabitEntity::class,
        HabitLogEntity::class,
        WeeklyAvailabilityEntity::class
    ],
    version = NexusDatabase.CURRENT_VERSION,
    exportSchema = true
)
@TypeConverters(NexusConverters::class)
abstract class NexusDatabase : RoomDatabase() {
    abstract fun goalDao(): GoalDao
    abstract fun milestoneDao(): MilestoneDao
    abstract fun goalProgressLogDao(): GoalProgressLogDao
    abstract fun monthlyObjectiveDao(): MonthlyObjectiveDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun weeklyAvailabilityDao(): WeeklyAvailabilityDao

    companion object {
        const val DATABASE_NAME = "nexus.db"
        const val CURRENT_VERSION = 2

        fun create(context: Context): NexusDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                NexusDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(*NexusMigrations.ALL)
                .build()
    }
}
