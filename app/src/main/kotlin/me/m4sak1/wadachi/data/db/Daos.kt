package me.m4sak1.wadachi.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subject WHERE archived = 0 ORDER BY sortOrder")
    fun observeActive(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subject WHERE archived = 1 ORDER BY sortOrder")
    fun observeArchived(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subject WHERE id = :id")
    suspend fun get(id: String): SubjectEntity?

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM subject")
    suspend fun maxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(subject: SubjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(subjects: List<SubjectEntity>)

    /** 削除。記録は残り、subjectId が空（未分類）になる（外部キーの SET_NULL）。 */
    @Query("DELETE FROM subject WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface SessionDao {
    /** [fromMillis, toMillis) に少しでも重なる記録（日をまたぐ記録を含める）。新しい順。 */
    @Query(
        "SELECT * FROM session WHERE deletedAt IS NULL AND endedAt > :fromMillis AND startedAt < :toMillis " +
            "ORDER BY startedAt DESC",
    )
    fun observeOverlapping(fromMillis: Long, toMillis: Long): Flow<List<SessionEntity>>

    @Query("SELECT * FROM session WHERE deletedAt IS NULL ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM session WHERE id = :id")
    suspend fun get(id: String): SessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: SessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sessions: List<SessionEntity>)

    @Update
    suspend fun update(session: SessionEntity)

    @Query("UPDATE session SET deletedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun softDelete(id: String, now: Long)

    /** 「元に戻す」（スナックバーの取り消し）。 */
    @Query("UPDATE session SET deletedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restore(id: String, now: Long)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goal")
    fun observeAll(): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminder ORDER BY minuteOfDay")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminder ORDER BY minuteOfDay")
    suspend fun getAll(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Query("DELETE FROM reminder WHERE id = :id")
    suspend fun delete(id: String)
}

/** 書き出し・読み込みで、全データをまとめて扱う。 */
@Dao
interface BackupDao {
    @Query("SELECT * FROM subject") suspend fun allSubjects(): List<SubjectEntity>
    @Query("SELECT * FROM session") suspend fun allSessions(): List<SessionEntity>
    @Query("SELECT * FROM goal") suspend fun allGoals(): List<GoalEntity>
    @Query("SELECT * FROM reminder") suspend fun allReminders(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSubjects(items: List<SubjectEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putSessions(items: List<SessionEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putGoals(items: List<GoalEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putReminders(items: List<ReminderEntity>)

    /** 科目を先に入れる（記録が科目を参照するため）。 */
    @Transaction
    suspend fun restoreAll(
        subjects: List<SubjectEntity>,
        sessions: List<SessionEntity>,
        goals: List<GoalEntity>,
        reminders: List<ReminderEntity>,
    ) {
        putSubjects(subjects)
        putSessions(sessions)
        putGoals(goals)
        putReminders(reminders)
    }
}
