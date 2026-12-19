package me.m4sak1.wadachi.ui.trail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.Stats
import me.m4sak1.wadachi.domain.Streak
import me.m4sak1.wadachi.domain.StudyDays
import me.m4sak1.wadachi.domain.TrailCalc

enum class Period { WEEK, MONTH, YEAR }

data class DayCell(
    val date: LocalDate, val sec: Long, val level: Int,
    val isToday: Boolean, val isFuture: Boolean, val isRest: Boolean, val inRange: Boolean = true,
)

data class BreakItem(val subject: SubjectEntity?, val sec: Long)

data class TrailState(
    val period: Period = Period.MONTH,
    val title: String = "",
    val today: LocalDate = LocalDate.now(),
    val canNext: Boolean = false,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val cells: List<DayCell> = emptyList(),
    /** 週: 日ごとの科目の内訳（積み上げ用）。 */
    val weekParts: Map<LocalDate, List<Pair<String?, Long>>> = emptyMap(),
    val totalSec: Long = 0,
    val prevSec: Long = 0,
    val dailyGoalMin: Int = 180,
    val weeklyGoalMin: Int = 1200,
    val streak: Int = 0, val best: Int = 0, val omamori: Int = 0,
    val breakdown: List<BreakItem> = emptyList(),
    val subjects: Map<String, SubjectEntity> = emptyMap(),
    val studiedDaysInRange: Int = 0, val daysInRange: Int = 0,
    val monthTotals: List<Long> = emptyList(),
    // 分析
    val hasAnalysis: Boolean = false,
    val allStudiedDays: Int = 0,
    val goalMet: Int = 0, val goalStudied: Int = 0,
    val hours: LongArray = LongArray(24),
    val weekdayAvg: Map<DayOfWeek, Long> = emptyMap(),
    val focus: TrailCalc.Focus = TrailCalc.Focus(0, 0, 0),
    val setRate: TrailCalc.SetRate? = null,
    val bestDay: Pair<LocalDate, Long>? = null,
)

@HiltViewModel
class TrailViewModel @Inject constructor(
    sessions: SessionRepository,
    subjects: SubjectRepository,
    goals: GoalRepository,
    settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    private val period = MutableStateFlow(Period.MONTH)
    private val offset = MutableStateFlow(0)

    val state: StateFlow<TrailState> = combine(
        sessions.all, subjects.active, subjects.archived, goals.goals, settings.settings,
    ) { all, active, archived, g, s -> arrayOf(all, active, archived, g, s) }
        .combine(period) { a, p -> a to p }
        .combine(offset) { (a, p), off ->
            @Suppress("UNCHECKED_CAST")
            compute(a[0] as List<me.m4sak1.wadachi.data.db.SessionEntity>, (a[1] as List<SubjectEntity>) + (a[2] as List<SubjectEntity>),
                a[3] as me.m4sak1.wadachi.data.repo.Goals, a[4] as me.m4sak1.wadachi.data.settings.AppSettings, p, off)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TrailState())

    fun setPeriod(p: Period) { period.value = p; offset.value = 0 }
    fun move(delta: Int) { offset.value = (offset.value + delta).coerceAtMost(0) }

    private fun compute(
        all: List<me.m4sak1.wadachi.data.db.SessionEntity>, subs: List<SubjectEntity>,
        g: me.m4sak1.wadachi.data.repo.Goals, s: me.m4sak1.wadachi.data.settings.AppSettings, p: Period, off: Int,
    ): TrailState {
        val zone = clock.zone
        val today = StudyDays.dayOf(Instant.ofEpochMilli(clock.millis()), zone, s.dayStartMinute)
        val totals = Stats.dailyTotals(all, zone, s.dayStartMinute)
        val perSubject = TrailCalc.perDaySubject(all, zone, s.dayStartMinute)
        val studied = Stats.studiedDays(totals)
        val streak = Streak.compute(studied, today, s.weekStartDay)

        val (from, to, prevFrom, prevTo, title) = when (p) {
            Period.WEEK -> {
                val f = StudyDays.weekStart(today, s.weekStartDay).plusWeeks(off.toLong())
                val t = f.plusDays(6)
                Range(f, t, f.minusWeeks(1), f.minusDays(1), "${f.monthValue}/${f.dayOfMonth} – ${t.monthValue}/${t.dayOfMonth}")
            }
            Period.MONTH -> {
                val f = today.withDayOfMonth(1).plusMonths(off.toLong())
                val t = f.plusMonths(1).minusDays(1)
                Range(f, t, f.minusMonths(1), f.minusDays(1), java.time.format.DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(java.util.Locale.getDefault(), "yMMMM"), java.util.Locale.getDefault()).format(f))
            }
            Period.YEAR -> {
                val f = LocalDate.of(today.year + off, 1, 1)
                Range(f, f.plusYears(1).minusDays(1), f.minusYears(1), f.minusDays(1), java.time.format.DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(java.util.Locale.getDefault(), "y"), java.util.Locale.getDefault()).format(f))
            }
        }
        fun sum(a: LocalDate, b: LocalDate): Long { var x = 0L; var d = a; while (!d.isAfter(b)) { x += totals[d] ?: 0L; d = d.plusDays(1) }; return x }
        fun cell(d: LocalDate, inRange: Boolean = true) = DayCell(
            d, totals[d] ?: 0L, TrailCalc.level(totals[d] ?: 0L, g.dailyMinutes), d == today, d.isAfter(today),
            d in streak.restDays || d in streak.omamoriDays, inRange,
        )

        val cells = when (p) {
            Period.WEEK -> (0L..6L).map { cell(from.plusDays(it)) }
            Period.MONTH -> {
                val lead = (from.dayOfWeek.value - s.weekStartDay.value + 7) % 7
                (-lead.toLong() until (to.dayOfMonth).toLong()).map { cell(from.plusDays(it), it >= 0) }
            }
            Period.YEAR -> {
                val first = StudyDays.weekStart(from, s.weekStartDay)
                generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.map { cell(it, !it.isBefore(from)) }.toList()
            }
        }

        val rangeEnd = minOf(to, today)
        val inRange = all.filter {
            val d = StudyDays.dayOf(Instant.ofEpochMilli(it.startedAt), zone, s.dayStartMinute)
            !d.isBefore(from) && !d.isAfter(to)
        }
        val bySubject = HashMap<String?, Long>()
        var d = from
        while (!d.isAfter(to)) { perSubject[d]?.forEach { (k, v) -> bySubject[k] = (bySubject[k] ?: 0L) + v }; d = d.plusDays(1) }
        val dayCount = if (rangeEnd.isBefore(from)) 0 else (rangeEnd.toEpochDay() - from.toEpochDay() + 1).toInt()
        val studiedInRange = (0 until dayCount).count { from.plusDays(it.toLong()) in studied }
        val (met, ms) = Stats.goalMetDays(totals.filterKeys { !it.isBefore(from) && !it.isAfter(to) }, g.dailyMinutes)

        return TrailState(
            period = p, title = title, today = today, canNext = off < 0, weekStart = s.weekStartDay,
            cells = cells,
            weekParts = if (p == Period.WEEK) (0L..6L).associate { from.plusDays(it) to (perSubject[from.plusDays(it)]?.toList()?.sortedByDescending { x -> x.second } ?: emptyList()) } else emptyMap(),
            totalSec = sum(from, to), prevSec = sum(prevFrom, prevTo),
            dailyGoalMin = g.dailyMinutes, weeklyGoalMin = g.weeklyMinutes,
            streak = streak.current, best = streak.best, omamori = streak.omamori,
            breakdown = bySubject.filterValues { it > 0 }.map { (k, v) -> BreakItem(subs.firstOrNull { it.id == k }, v) }.sortedByDescending { it.sec },
            subjects = subs.associateBy { it.id },
            studiedDaysInRange = studiedInRange, daysInRange = dayCount,
            monthTotals = if (p == Period.YEAR) (1..12).map { m -> sum(LocalDate.of(from.year, m, 1), LocalDate.of(from.year, m, 1).plusMonths(1).minusDays(1)) } else emptyList(),
            hasAnalysis = studied.size >= 7, allStudiedDays = studied.size,
            goalMet = met, goalStudied = ms,
            hours = TrailCalc.hourHistogram(inRange, zone),
            weekdayAvg = if (dayCount > 0) TrailCalc.weekdayAverages(totals, from, rangeEnd) else emptyMap(),
            focus = TrailCalc.focus(inRange),
            setRate = TrailCalc.setRate(inRange),
            bestDay = totals.filterKeys { !it.isBefore(from) && !it.isAfter(to) }.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.toPair(),
        )
    }

    private data class Range(val from: LocalDate, val to: LocalDate, val prevFrom: LocalDate, val prevTo: LocalDate, val title: String)
}
