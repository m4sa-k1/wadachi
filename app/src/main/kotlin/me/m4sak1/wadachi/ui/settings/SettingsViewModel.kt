package me.m4sak1.wadachi.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.AppSettings
import me.m4sak1.wadachi.data.settings.SettingsRepository

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repo: SettingsRepository,
    subjects: SubjectRepository,
    reminders: me.m4sak1.wadachi.data.repo.ReminderRepository,
) : ViewModel() {
    /** 設定の行に出す、リマインダーの時刻（最初の時刻と、ほかの件数）。なければ null。 */
    val reminderLabel: StateFlow<Pair<Int, Int>?> = kotlinx.coroutines.flow.flow {
        reminders.all.collect { l ->
            val on = l.filter { it.enabled }.sortedBy { it.minuteOfDay }
            emit(if (on.isEmpty()) null else on[0].minuteOfDay to on.size - 1)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<AppSettings> =
        repo.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())
    val subjectCount: StateFlow<Int> = kotlinx.coroutines.flow.flow {
        subjects.active.collect { emit(it.size) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun update(transform: (AppSettings) -> AppSettings) { viewModelScope.launch { repo.update(transform) } }
}
