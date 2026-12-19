package me.m4sak1.wadachi.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SessionSource
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.Stats
import me.m4sak1.wadachi.domain.Streak
import me.m4sak1.wadachi.domain.StudyDays

/** 絞り込みで「未分類」を表す印。 */
const val FILTER_NONE = "__none__"

enum class DayKind { RECORDS, REST, OMAMORI }

data class DayGroup(
    val date: LocalDate,
    val kind: DayKind,
    val totalSec: Long,
    val rows: List<SessionEntity>,
    /** 1日の目標に届いた日（お祝いをもう一度見られる）。 */
    val goalMet: Boolean = false,
)

data class SubjectTotal(val subject: SubjectEntity?, val monthSec: Long)

data class LogState(
    val today: LocalDate,
    val groups: List<DayGroup> = emptyList(),
    val subjects: List<SubjectEntity> = emptyList(),
    val allSubjects: Map<String, SubjectEntity> = emptyMap(),
    val totals: List<SubjectTotal> = emptyList(),
    val uncategorizedSec: Long = 0,
    val filter: String? = null,
    val hasAny: Boolean = false,
    val dayStartMinute: Int = 240,
    /** 1日の目標（分）。その日の画面で、目標に対する割合を出す。 */
    val dailyGoalMinutes: Int = 0,
    /** 日ごとのすべての記録（絞り込みをかけない）。その日の画面で使う。 */
    val allByDay: Map<LocalDate, List<SessionEntity>> = emptyMap(),
)

@HiltViewModel
class LogViewModel @Inject constructor(
    private val sessions: SessionRepository,
    subjects: SubjectRepository,
    private val settingsRepo: SettingsRepository,
    goals: me.m4sak1.wadachi.data.repo.GoalRepository,
    private val clock: Clock,
    private val celebration: me.m4sak1.wadachi.service.CelebrationManager,
) : ViewModel() {
    private val filter = MutableStateFlow<String?>(null)

    val state: StateFlow<LogState> = combine(
        sessions.all, subjects.active, subjects.archived, combine(settingsRepo.settings, goals.goals) { a, b -> a to b }, filter,
    ) { all, active, archived, sg, f ->
        val (s, goal) = sg
        val zone = clock.zone
        val today = StudyDays.dayOf(Instant.ofEpochMilli(clock.millis()), zone, s.dayStartMinute)
        fun dayOf(x: SessionEntity) = StudyDays.dayOf(Instant.ofEpochMilli(x.startedAt), zone, s.dayStartMinute)
        val shown = all.filter { f == null || (f == FILTER_NONE && it.subjectId == null) || it.subjectId == f }
        val byDay = shown.groupBy(::dayOf)

        val totals = Stats.dailyTotals(all, zone, s.dayStartMinute)
        val streak = Streak.compute(Stats.studiedDays(totals), today, s.weekStartDay)
        val special = if (f == null) {
            streak.restDays.associateWith { DayKind.REST } + streak.omamoriDays.associateWith { DayKind.OMAMORI }
        } else emptyMap()

        val groups = (byDay.keys + special.keys).toSortedSet(compareByDescending { it }).map { d ->
            val rows = byDay[d].orEmpty().sortedByDescending { it.startedAt }
            DayGroup(
                d, if (rows.isEmpty()) special.getValue(d) else DayKind.RECORDS, rows.sumOf { it.durationSec }, rows,
                goalMet = Stats.isGoalMet(totals[d] ?: 0L, goal.dailyMinutes),
            )
        }

        val month = today.withDayOfMonth(1)
        val monthTotals = HashMap<String?, Long>()
        for (x in all) if (!dayOf(x).isBefore(month)) monthTotals[x.subjectId] = (monthTotals[x.subjectId] ?: 0L) + x.durationSec

        LogState(
            today = today, groups = groups, subjects = active,
            allSubjects = (active + archived).associateBy { it.id },
            totals = active.map { SubjectTotal(it, monthTotals[it.id] ?: 0L) },
            uncategorizedSec = monthTotals[null] ?: 0L,
            filter = f, hasAny = all.isNotEmpty(), dayStartMinute = s.dayStartMinute,
            dailyGoalMinutes = goal.dailyMinutes,
            allByDay = all.groupBy(::dayOf),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LogState(today = LocalDate.now(clock)))

    fun setFilter(f: String?) { filter.value = f }

    fun saveEdit(id: String, subjectId: String?, startedAt: Long, endedAt: Long, durationSec: Long, memo: String?) {
        viewModelScope.launch {
            sessions.edit(id, subjectId, startedAt, endedAt, durationSec, memo)
            celebration.check(dayOf(startedAt))
        }
    }

    fun addManual(subjectId: String?, startedAt: Long, endedAt: Long, memo: String?) {
        viewModelScope.launch {
            sessions.add(subjectId, startedAt, endedAt, (endedAt - startedAt) / 1000, SessionSource.MANUAL, memo)
            // 手で足した記録で目標に届いたときも、計測と同じお祝いを見せる
            celebration.check(dayOf(startedAt))
        }
    }

    /** 目標に届いた日のお祝いを、もう一度見る。 */
    fun showCelebration(day: LocalDate) { viewModelScope.launch { celebration.replay(day) } }

    private suspend fun dayOf(at: Long): LocalDate {
        val dayStart = settingsRepo.settings.first().dayStartMinute
        return StudyDays.dayOf(Instant.ofEpochMilli(at), clock.zone, dayStart)
    }

    fun delete(id: String) { viewModelScope.launch { sessions.delete(id) } }
    fun undoDelete(id: String) { viewModelScope.launch { sessions.undoDelete(id) } }
}
