package me.m4sak1.wadachi.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SubjectEntity::class, SessionEntity::class, GoalEntity::class, ReminderEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class WadachiDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun sessionDao(): SessionDao
    abstract fun goalDao(): GoalDao
    abstract fun reminderDao(): ReminderDao
    abstract fun backupDao(): BackupDao
}
