package me.m4sak1.wadachi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.Stats
import me.m4sak1.wadachi.domain.Streak
import me.m4sak1.wadachi.domain.StudyDays

data class WeekCell(val date: LocalDate, val level: Int, val isToday: Boolean, val isFuture: Boolean)

data class HomeState(
    val today: LocalDate,
    val todaySec: Long = 0,
    val goalMinutes: Int = 180,
    val week: List<WeekCell> = emptyList(),
    val streak: Int = 0,
    val omamori: Int = 0,
    val subjects: List<SubjectEntity> = emptyList(),
    val todaySessions: List<SessionEntity> = emptyList(),
    val fabColor: Long = 0xFFFF6F61,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    sessions: SessionRepository,
    subjects: SubjectRepository,
    goals: GoalRepository,
    settings: SettingsRepository,
    private val clock: Clock,
    updates: me.m4sak1.wadachi.data.update.UpdateChecker,
) : ViewModel() {
    val update = updates.available


    val state: StateFlow<HomeState> = combine(
        sessions.all, subjects.active, goals.goals, settings.settings,
    ) { all, subs, g, s ->
        val zone = clock.zone
        val today = StudyDays.dayOf(Instant.ofEpochMilli(clock.millis()), zone, s.dayStartMinute)
        val totals = Stats.dailyTotals(all, zone, s.dayStartMinute)
        val weekStart = StudyDays.weekStart(today, s.weekStartDay)
        val week = (0L until 7L).map { i ->
            val d = weekStart.plusDays(i)
            val frac = Stats.progress(totals[d] ?: 0L, g.dailyMinutes)
            val level = when {
                (totals[d] ?: 0L) < Stats.STUDIED_MIN_SECONDS -> 0
                frac >= 1f -> 4
                frac >= 0.66f -> 3
                frac >= 0.33f -> 2
                else -> 1
            }
            WeekCell(d, level, d == today, d.isAfter(today))
        }
        val streak = Streak.compute(Stats.studiedDays(totals), today, s.weekStartDay)
        HomeState(
            today = today,
            todaySec = totals[today] ?: 0L,
            goalMinutes = g.dailyMinutes,
            week = week,
            streak = streak.current,
            omamori = streak.omamori,
            subjects = subs,
            todaySessions = all.filter {
                StudyDays.dayOf(Instant.ofEpochMilli(it.startedAt), zone, s.dayStartMinute) == today
            }.sortedByDescending { it.startedAt },
            fabColor = s.fabColor,
        )
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000),
        HomeState(today = LocalDate.now(clock)),
    )
}
