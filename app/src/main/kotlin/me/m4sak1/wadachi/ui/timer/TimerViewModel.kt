package me.m4sak1.wadachi.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.AppSettings
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.timer.ActiveTimer
import me.m4sak1.wadachi.domain.timer.PomodoroPlan
import me.m4sak1.wadachi.domain.timer.TimerMode
import me.m4sak1.wadachi.service.TimerController

/** 計測まわり（開始シートと計測画面）で使う。 */
@HiltViewModel
class TimerViewModel @Inject constructor(
    private val controller: TimerController,
    subjects: SubjectRepository,
    private val settingsRepo: SettingsRepository,
    val celebration: me.m4sak1.wadachi.service.CelebrationManager,
) : ViewModel() {
    val timer: StateFlow<ActiveTimer?> = controller.state
    val subjects = subjects.active.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val settings: StateFlow<AppSettings> =
        settingsRepo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun now(): Long = controller.now()

    fun start(mode: TimerMode, subjectId: String?, plan: PomodoroPlan?) {
        viewModelScope.launch {
            controller.start(mode, subjectId, plan)
            // 開始シートで決めた時間を、次の初期値として覚える
            if (plan != null) settingsRepo.update {
                it.copy(pomodoro = it.pomodoro.copy(
                    focusMinutes = plan.focusMinutes, shortBreakMinutes = plan.shortBreakMinutes,
                    longBreakMinutes = plan.longBreakMinutes,
                ))
            }
        }
    }

    fun togglePause() { viewModelScope.launch { controller.togglePause() } }
    fun nextPhase() { viewModelScope.launch { controller.nextPhase() } }

    /** 終えて保存する。[onDone] には保存した秒数（捨てたときは null）を渡す。 */
    fun finish(save: Boolean, subjectId: String?, memo: String?, endAt: Long? = null, onDone: (Long?) -> Unit = {}) {
        viewModelScope.launch {
            onDone(controller.finish(save, subjectId, memo, useSubject = true, endAt = endAt))
        }
    }
}
