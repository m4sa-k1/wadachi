package me.m4sak1.wadachi.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.Goals
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.Stats
import me.m4sak1.wadachi.domain.StudyDays

data class GoalState(
    val goals: Goals = Goals(),
    /** 最近1か月の、勉強した日の1日あたりの平均（秒）。 */
    val avgSec: Long = 0,
    val metDays: Int = 0,
    val studiedDays: Int = 0,
)

@HiltViewModel
class GoalViewModel @Inject constructor(
    private val goals: GoalRepository,
    sessions: SessionRepository,
    settings: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {
    val state: StateFlow<GoalState> = combine(goals.goals, sessions.all, settings.settings) { g, all, s ->
        val zone = clock.zone
        val today = StudyDays.dayOf(Instant.ofEpochMilli(clock.millis()), zone, s.dayStartMinute)
        val from = today.minusDays(29)
        val totals = Stats.dailyTotals(all, zone, s.dayStartMinute).filterKeys { !it.isBefore(from) && !it.isAfter(today) }
        val studied = Stats.studiedDays(totals)
        val (met, n) = Stats.goalMetDays(totals, g.dailyMinutes)
        GoalState(g, if (studied.isEmpty()) 0 else totals.filterKeys { it in studied }.values.sum() / studied.size, met, n)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalState())

    fun setDaily(min: Int) { viewModelScope.launch { goals.setDaily(min) } }
    fun setWeekly(min: Int) { viewModelScope.launch { goals.setWeekly(min) } }
}
