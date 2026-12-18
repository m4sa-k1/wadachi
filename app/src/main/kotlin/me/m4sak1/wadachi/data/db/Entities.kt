package me.m4sak1.wadachi.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** 科目。未分類は科目ではなく「subjectId が空の記録」で表す（docs/spec.md §3 F4）。 */
@Entity(tableName = "subject")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** 色の名前（プリセット18色のどれか）。16進の色は持たない。 */
    val colorKey: String,
    val sortOrder: Int,
    val archived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

enum class SessionSource { STOPWATCH, POMODORO, MANUAL }

/** 勉強の記録。時刻はミリ秒（UTC の epoch）。削除は deletedAt を入れるだけ（取り消せるように）。 */
@Entity(
    tableName = "session",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("subjectId"), Index("startedAt")],
)
data class SessionEntity(
    @PrimaryKey val id: String,
    val subjectId: String?,
    val startedAt: Long,
    val endedAt: Long,
    /** 休憩や一時停止を除いた、勉強した秒数。 */
    val durationSec: Long,
    val source: SessionSource,
    val memo: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null,
    /** ポモドーロの計画のセット数と、集中を終えたセット数（ポモドーロ以外は null）。 */
    val plannedSets: Int? = null,
    val completedSets: Int? = null,
)

enum class GoalPeriod { DAILY, WEEKLY }

@Entity(tableName = "goal")
data class GoalEntity(
    @PrimaryKey val period: GoalPeriod,
    val targetMinutes: Int,
)

/** リマインダー。time は 0 時からの分、daysOfWeek は月=bit0 … 日=bit6。 */
@Entity(tableName = "reminder")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val minuteOfDay: Int,
    val daysOfWeek: Int,
    val enabled: Boolean = true,
)
