package me.m4sak1.wadachi.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.service.TimerController

/** 記録・科目・目標・計測が変わったら、ウィジェットを更新する。計測中は1分ごと。 */
@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timer: TimerController,
    private val sessions: SessionRepository,
    private val subjects: SubjectRepository,
    private val goals: GoalRepository,
    private val settings: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            combine(timer.state, sessions.all, subjects.active, goals.goals, settings.settings) { t, _, _, _, _ -> t }
                .debounce(500)
                .collectLatest { t ->
                    while (true) {
                        updateAll()
                        if (t == null || !t.isRunning) break
                        delay(60_000)
                    }
                }
        }
    }

    private suspend fun updateAll() {
        runCatching {
            SmallWidget().updateAll(context)
            MediumWidget().updateAll(context)
            LargeWidget().updateAll(context)
        }
    }
}
