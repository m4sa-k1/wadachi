package me.m4sak1.wadachi.widget

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.flow.first
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.Stats
import me.m4sak1.wadachi.domain.Streak
import me.m4sak1.wadachi.domain.StudyDays
import me.m4sak1.wadachi.domain.TrailCalc
import me.m4sak1.wadachi.domain.timer.Phase
import me.m4sak1.wadachi.domain.timer.TimerMode
import me.m4sak1.wadachi.service.TimerController

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun timer(): TimerController
    fun sessions(): SessionRepository
    fun subjects(): SubjectRepository
    fun goals(): GoalRepository
    fun settings(): SettingsRepository
    fun store(): DataStore<Preferences>
    fun clock(): Clock
}

fun Context.widgetEntry(): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)

enum class WidgetBg { APP, PEACH, DARK, TRANSPARENT }
enum class WidgetShape { ROUND, LARGE, COOKIE }

/** ウィジェットごとの設定（docs/spec.md §3 F7）。 */
data class WidgetConfig(
    val showGoal: Boolean = true,
    val showStreak: Boolean = true,
    val showButtons: Boolean = true,
    val showHeatmap: Boolean = true,
    val bg: WidgetBg = WidgetBg.APP,
    val alphaPct: Int = 100,
    val shape: WidgetShape = WidgetShape.ROUND,
    val textLarge: Boolean = false,
    /** 空なら最近使った3つ。決まった科目を選ぶときは、その id（最大3）。 */
    val fixedSubjects: List<String> = emptyList(),
) {
    fun encode() = listOf(showGoal, showStreak, showButtons, showHeatmap, bg.name, alphaPct, shape.name, textLarge, fixedSubjects.joinToString(",")).joinToString("|")

    companion object {
        fun decode(s: String?): WidgetConfig = runCatching {
            val p = s!!.split("|")
            WidgetConfig(p[0].toBoolean(), p[1].toBoolean(), p[2].toBoolean(), p[3].toBoolean(), WidgetBg.valueOf(p[4]), p[5].toInt(),
                WidgetShape.valueOf(p[6]), p[7].toBoolean(), p[8].split(",").filter { it.isNotEmpty() })
        }.getOrDefault(WidgetConfig())

        private fun key(id: Int) = stringPreferencesKey("widget_$id")
        suspend fun load(store: DataStore<Preferences>, id: Int) = decode(store.data.first()[key(id)])
        suspend fun save(store: DataStore<Preferences>, id: Int, c: WidgetConfig) { store.edit { it[key(id)] = c.encode() } }
    }
}

data class WidgetSubject(val id: String, val name: String, val colorKey: String)

data class WidgetTimer(val subjectName: String, val focusSec: Long, val label: String, val paused: Boolean)

data class WidgetSnapshot(
    val todaySec: Long, val goalMinutes: Int,
    val streak: Int, val best: Int,
    /** 直近5週間（週の始まりから7日ずつ）の濃さ。 */
    val heat: List<Int>, val todayIndex: Int,
    val recent: List<WidgetSubject>, val all: List<WidgetSubject>,
    val timer: WidgetTimer?,
) {
    val progress: Float get() = if (goalMinutes > 0) (todaySec / 60f / goalMinutes).coerceIn(0f, 1f) else 0f
}

suspend fun Context.loadSnapshot(): WidgetSnapshot {
    val e = widgetEntry()
    val s = e.settings().settings.first()
    val g = e.goals().goals.first()
    val sessions = e.sessions().all.first()
    val subjects = e.subjects().active.first()
    val zone = e.clock().zone
    val now = e.clock().millis()
    val today = StudyDays.dayOf(Instant.ofEpochMilli(now), zone, s.dayStartHour)
    val totals = Stats.dailyTotals(sessions, zone, s.dayStartHour)
    val streak = Streak.compute(Stats.studiedDays(totals), today, s.weekStartDay)
    val thisWeek = StudyDays.weekStart(today, s.weekStartDay)
    val first = thisWeek.minusWeeks(4)
    val heat = (0L until 35L).map { i ->
        val d = first.plusDays(i)
        if (d.isAfter(today)) -1 else TrailCalc.level(totals[d] ?: 0L, g.dailyMinutes)
    }
    val byId = subjects.associateBy { it.id }
    val recent = sessions.mapNotNull { it.subjectId }.distinct().mapNotNull { byId[it] }.take(3)
        .let { r -> if (r.size >= 3) r else (r + subjects.filter { it !in r }).take(3) }
    fun ws(x: me.m4sak1.wadachi.data.db.SubjectEntity) = WidgetSubject(x.id, x.name, x.colorKey)

    val t = e.timer().state.value
    val timer = t?.let {
        val label = when {
            it.awaitingNext -> "待機中"
            it.isPaused -> "一時停止中"
            it.mode == TimerMode.POMODORO -> when (it.phase) {
                Phase.FOCUS -> "集中 ${it.setIndex} / ${it.plan.sets}"
                Phase.SHORT_BREAK -> "休憩"
                Phase.LONG_BREAK -> "長い休憩"
            }
            else -> "計測中"
        }
        WidgetTimer(byId[it.subjectId]?.name ?: "科目なし", it.focusMs(now) / 1000, label, it.isPaused)
    }
    return WidgetSnapshot(
        totals[today] ?: 0L, g.dailyMinutes, streak.current, streak.best, heat,
        (today.toEpochDay() - first.toEpochDay()).toInt(), recent.map(::ws), subjects.map(::ws), timer,
    )
}
