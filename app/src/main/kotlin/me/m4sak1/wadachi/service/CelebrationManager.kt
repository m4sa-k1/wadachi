package me.m4sak1.wadachi.service

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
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
    private val dailyKey = stringPreferencesKey("celebrated_daily")
    private val weeklyKey = stringPreferencesKey("celebrated_weekly")
    private val _pending = MutableStateFlow<Celebration?>(null)
    val pending: StateFlow<Celebration?> = _pending.asStateFlow()

    fun dismiss() { _pending.value = null }

    /** 記録を保存したあとに呼ぶ。お祝いするものがあれば返す。 */
    suspend fun check(): Celebration? {
        val s = settings.settings.first()
        val g = goals.goals.first()
        val zone = clock.zone
        val all = sessions.all.first()
        val today = StudyDays.dayOf(Instant.ofEpochMilli(clock.millis()), zone, s.dayStartMinute)
        val totals = Stats.dailyTotals(all, zone, s.dayStartMinute)
        val prefs = store.data.first()
        val weekStart = StudyDays.weekStart(today, s.weekStartDay)
        val weekTotal = Stats.weekTotal(totals, today, s.weekStartDay)
        val todayTotal = totals[today] ?: 0L

        val kind = when {
            Stats.isGoalMet(todayTotal, g.dailyMinutes) && prefs[dailyKey] != today.toString() -> GoalKind.DAILY
            Stats.isGoalMet(weekTotal, g.weeklyMinutes) && prefs[weeklyKey] != weekStart.toString() -> GoalKind.WEEKLY
            else -> return null
        }
        store.edit { if (kind == GoalKind.DAILY) it[dailyKey] = today.toString() else it[weeklyKey] = weekStart.toString() }
        if (!s.celebrate) return null

        val streak = Streak.compute(Stats.studiedDays(totals), today, s.weekStartDay)
        val c = Celebration(
            kind = kind, date = today,
            totalSec = if (kind == GoalKind.DAILY) todayTotal else weekTotal,
            goalMinutes = if (kind == GoalKind.DAILY) g.dailyMinutes else g.weeklyMinutes,
            streak = streak.current,
            weekLevels = (0L..6L).map { TrailCalc.level(totals[weekStart.plusDays(it)] ?: 0L, g.dailyMinutes) },
            todayIndex = (today.toEpochDay() - weekStart.toEpochDay()).toInt(),
            weekStart = s.weekStartDay,
            sessionsToday = all.count { StudyDays.dayOf(Instant.ofEpochMilli(it.startedAt), zone, s.dayStartMinute) == today },
            weekTotalSec = weekTotal,
        )
        _pending.value = c
        return c
    }
}
