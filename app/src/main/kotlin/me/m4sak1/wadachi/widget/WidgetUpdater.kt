package me.m4sak1.wadachi.widget

import android.content.Context
import android.os.Build
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.first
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
    private val store: DataStore<Preferences>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch { publishPreviews() }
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

    /**
     * ウィジェットを選ぶ画面のプレビューを、Glance で描いて登録する（Android 15 以上）。
     * 回数に制限がある（1時間に2回ほど）ので、アプリの版ごとに1回だけ。失敗したものは次に起動したときにやり直す。
     * Android 14 以下は、widget_*_info.xml の previewLayout が使われる。
     */
    private suspend fun publishPreviews() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode }.getOrDefault(0L)
        val manager = GlanceAppWidgetManager(context)
        val receivers: List<KClass<out GlanceAppWidgetReceiver>> =
            listOf(WidgetSmallReceiver::class, WidgetMediumReceiver::class, WidgetLargeReceiver::class)
        for (r in receivers) {
            val key = longPreferencesKey("widget_preview_${r.simpleName}")
            if (store.data.first()[key] == version) continue
            val ok = runCatching { manager.setWidgetPreviews(r) == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS }.getOrDefault(false)
            if (ok) store.edit { it[key] = version } else break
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
