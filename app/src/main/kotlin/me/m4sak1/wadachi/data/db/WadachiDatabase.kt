package me.m4sak1.wadachi.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SubjectEntity::class, SessionEntity::class, GoalEntity::class, ReminderEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class WadachiDatabase : RoomDatabase() {
    abstract fun subjectDao(): SubjectDao
    abstract fun sessionDao(): SessionDao
    abstract fun goalDao(): GoalDao
    abstract fun reminderDao(): ReminderDao
    abstract fun backupDao(): BackupDao
}

/** 1 → 2: ポモドーロのセット数を、記録に持つ。 */
val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE session ADD COLUMN plannedSets INTEGER")
        db.execSQL("ALTER TABLE session ADD COLUMN completedSets INTEGER")
    }
}
