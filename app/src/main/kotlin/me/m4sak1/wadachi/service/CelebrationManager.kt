package me.m4sak1.wadachi.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.Stats
import me.m4sak1.wadachi.domain.Streak
import me.m4sak1.wadachi.domain.StudyDays
import me.m4sak1.wadachi.domain.TrailCalc

enum class GoalKind { DAILY, WEEKLY }

/** お祝いの画面と、共有する画像の材料。 */
data class Celebration(
    val kind: GoalKind,
    val date: LocalDate,
    val totalSec: Long,
    val goalMinutes: Int,
    val streak: Int,
    /** 今週の7日分の濃さ（週の始まりから）。 */
    val weekLevels: List<Int>,
    val todayIndex: Int,
    val weekStart: DayOfWeek,
    val sessionsToday: Int,
    val weekTotalSec: Long,
    /** 記録の画面から、過去のお祝いをもう一度見ているとき。 */
    val replay: Boolean = false,
) {
    val overSec: Long get() = totalSec - goalMinutes * 60L
}

/**
 * 目標を達成したか確かめる（docs/spec.md §3 F6）。1日の目標と1週間の目標、それぞれ1回まで。
 * 達成していれば [pending] に入り、画面が出る。
 */
@Singleton
class CelebrationManager @Inject constructor(
    private val store: DataStore<Preferences>,
    private val sessions: SessionRepository,
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
    private val clock: Clock,
) {
    /** 以前の形（最後にお祝いした1日・1週だけ）。読むだけ。 */
    private val dailyKey = stringPreferencesKey("celebrated_daily")
    private val weeklyKey = stringPreferencesKey("celebrated_weekly")
    /** お祝いした日と週（手で過去の日に足したときも、同じ日を2回お祝いしないため）。直近のものだけ残す。 */
    private val dailySetKey = stringSetPreferencesKey("celebrated_days")
    private val weeklySetKey = stringSetPreferencesKey("celebrated_weeks")
    private val _pending = MutableStateFlow<Celebration?>(null)
    val pending: StateFlow<Celebration?> = _pending.asStateFlow()

    fun dismiss() { _pending.value = null }

    /**
     * 記録を保存したあとに呼ぶ。お祝いするものがあれば返す。
     * [day] は保存した記録の日（手で過去の日に足したとき）。省けば今日。
     */
    suspend fun check(day: LocalDate? = null): Celebration? {
        val s = settings.settings.first()
        val g = goals.goals.first()
        val zone = clock.zone
        val all = sessions.all.first()
        val today = StudyDays.dayOf(Instant.ofEpochMilli(clock.millis()), zone, s.dayStartMinute)
        val d = day ?: today
        if (d.isAfter(today)) return null
        val totals = Stats.dailyTotals(all, zone, s.dayStartMinute)
        val prefs = store.data.first()
        val weekStart = StudyDays.weekStart(d, s.weekStartDay)
        val weekTotal = Stats.weekTotal(totals, d, s.weekStartDay)
        val dayTotal = totals[d] ?: 0L
        val days = prefs[dailySetKey].orEmpty() + listOfNotNull(prefs[dailyKey])
        val weeks = prefs[weeklySetKey].orEmpty() + listOfNotNull(prefs[weeklyKey])

        val kind = when {
            Stats.isGoalMet(dayTotal, g.dailyMinutes) && d.toString() !in days -> GoalKind.DAILY
            Stats.isGoalMet(weekTotal, g.weeklyMinutes) && weekStart.toString() !in weeks -> GoalKind.WEEKLY
            else -> return null
        }
        store.edit {
            if (kind == GoalKind.DAILY) it[dailySetKey] = (it[dailySetKey].orEmpty() + d.toString()).sorted().takeLast(400).toSet()
            else it[weeklySetKey] = (it[weeklySetKey].orEmpty() + weekStart.toString()).sorted().takeLast(120).toSet()
        }
        if (!s.celebrate) return null
        val c = build(kind, d, replay = false) ?: return null
        _pending.value = c
        return c
    }

    /** 記録の画面から、目標に届いた日 [day] のお祝いをもう一度見る（お祝いの回数には数えない）。 */
    suspend fun replay(day: LocalDate) {
        build(GoalKind.DAILY, day, replay = true)?.let { _pending.value = it }
    }

    private suspend fun build(kind: GoalKind, d: LocalDate, replay: Boolean): Celebration? {
        val s = settings.settings.first()
        val g = goals.goals.first()
        val zone = clock.zone
        val all = sessions.all.first()
        val totals = Stats.dailyTotals(all, zone, s.dayStartMinute)
        val weekStart = StudyDays.weekStart(d, s.weekStartDay)
        val weekTotal = Stats.weekTotal(totals, d, s.weekStartDay)
        val dayTotal = totals[d] ?: 0L
        val streak = Streak.compute(Stats.studiedDays(totals.filterKeys { !it.isAfter(d) }), d, s.weekStartDay)
        return Celebration(
            kind = kind, date = d,
            totalSec = if (kind == GoalKind.DAILY) dayTotal else weekTotal,
            goalMinutes = if (kind == GoalKind.DAILY) g.dailyMinutes else g.weeklyMinutes,
            streak = streak.current,
            weekLevels = (0L..6L).map { TrailCalc.level(totals[weekStart.plusDays(it)] ?: 0L, g.dailyMinutes) },
            todayIndex = (d.toEpochDay() - weekStart.toEpochDay()).toInt(),
            weekStart = s.weekStartDay,
            sessionsToday = all.count { it.deletedAt == null && StudyDays.dayOf(Instant.ofEpochMilli(it.startedAt), zone, s.dayStartMinute) == d },
            weekTotalSec = weekTotal,
            replay = replay,
        )
    }
}
