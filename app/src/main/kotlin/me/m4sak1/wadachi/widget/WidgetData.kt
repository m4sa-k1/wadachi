package me.m4sak1.wadachi.widget

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.debounce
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
        /** 設定が変わるたびに流れる。 */
        fun flow(store: DataStore<Preferences>, id: Int): kotlinx.coroutines.flow.Flow<WidgetConfig> =
            store.data.map { decode(it[key(id)]) }.distinctUntilChanged()
        suspend fun save(store: DataStore<Preferences>, id: Int, c: WidgetConfig) { store.edit { it[key(id)] = c.encode() } }
    }
}

data class WidgetSubject(val id: String, val name: String, val colorKey: String)

/**
 * 計測中の様子。sets は ポモドーロのセット数（ストップウォッチは 0）。
 * done は集中を終えたセット、current は いま集中しているセット（休憩中は -1）。どちらも0から数える。
 */
data class WidgetTimer(
    val subjectName: String,
    val subjectColorKey: String?,
    val focusSec: Long,
    val label: String,
    val paused: Boolean,
    val sets: Int = 0,
    val done: Int = 0,
    val current: Int = -1,
)

data class WidgetSnapshot(
    val todaySec: Long, val goalMinutes: Int,
    val streak: Int, val best: Int,
    /** 直近5週間（週の始まりから7日ずつ）の濃さ。 */
    val heat: List<Int>, val todayIndex: Int,
    val recent: List<WidgetSubject>, val all: List<WidgetSubject>,
    val timer: WidgetTimer?,
) {
    val progress: Float get() = if (goalMinutes > 0) (todaySec / 60f / goalMinutes).coerceIn(0f, 1f) else 0f

    companion object {
        /** ウィジェットを選ぶ画面のプレビューに出す見本（設計書 design/canvas/WidgetCard.dc.html と同じ値）。 */
        fun sample(context: android.content.Context, running: Boolean = false): WidgetSnapshot {
            val levels = listOf(0, 0, 2, 3, 1, 4, 3, 0, 2, 3, 3, 2, 4, 0, 1, 3, 4, 2, 0, 3, 2, 3, 1, 4, 3, 0, 2, 3, 3, 4, 2, 1, 4)
            val subjects = listOf(WidgetSubject("s1", context.getString(me.m4sak1.wadachi.R.string.subj_math), "terracotta"), WidgetSubject("s2", context.getString(me.m4sak1.wadachi.R.string.subj_english), "teal"), WidgetSubject("s3", context.getString(me.m4sak1.wadachi.R.string.subj_physics), "purple"))
            return WidgetSnapshot(
                todaySec = 9000, goalMinutes = 180, streak = 18, best = 41,
                heat = levels + listOf(-1, -1), todayIndex = 32,
                recent = subjects, all = subjects,
                timer = if (running) WidgetTimer(context.getString(me.m4sak1.wadachi.R.string.subj_math), "terracotta", 18 * 60L, context.getString(me.m4sak1.wadachi.R.string.pomo_focus), paused = false, sets = 4, done = 2, current = 2) else null,
            )
        }
    }
}

suspend fun Context.loadSnapshot(): WidgetSnapshot {
    val e = widgetEntry()
    val s = e.settings().settings.first()
    val g = e.goals().goals.first()
    val sessions = e.sessions().all.first()
    val subjects = e.subjects().active.first()
    val zone = e.clock().zone
    val now = e.clock().millis()
    val today = StudyDays.dayOf(Instant.ofEpochMilli(now), zone, s.dayStartMinute)
    val totals = Stats.dailyTotals(sessions, zone, s.dayStartMinute)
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
            it.awaitingNext -> getString(me.m4sak1.wadachi.R.string.w_idle)
            it.isPaused -> getString(me.m4sak1.wadachi.R.string.paused)
            it.mode == TimerMode.POMODORO -> when (it.phase) {
                Phase.FOCUS -> getString(me.m4sak1.wadachi.R.string.n_focus_set, it.setIndex, it.plan.sets)
                Phase.SHORT_BREAK -> getString(me.m4sak1.wadachi.R.string.pomo_break)
                Phase.LONG_BREAK -> getString(me.m4sak1.wadachi.R.string.pomo_long)
            }
            else -> getString(me.m4sak1.wadachi.R.string.timing)
        }
        val pomodoro = it.mode == TimerMode.POMODORO
        val done = if (!pomodoro) 0 else ((it.setIndex - 1) + if (it.phase != Phase.FOCUS) 1 else 0).coerceIn(0, it.plan.sets)
        val sub = byId[it.subjectId]
        WidgetTimer(
            sub?.name ?: getString(me.m4sak1.wadachi.R.string.no_subject), sub?.colorKey, it.focusMs(now) / 1000, label, it.isPaused,
            sets = if (pomodoro) it.plan.sets else 0, done = done,
            current = if (pomodoro && it.phase == Phase.FOCUS) it.setIndex - 1 else -1,
        )
    }
    return WidgetSnapshot(
        totals[today] ?: 0L, g.dailyMinutes, streak.current, streak.best, heat,
        (today.toEpochDay() - first.toEpochDay()).toInt(), recent.map(::ws), subjects.map(::ws), timer,
    )
}

/**
 * ウィジェットに出す値が変わるたびに流れる（記録・科目・目標・設定・計測）。
 * 計測中は1分ごと、そうでなくても日付が変わるのに合わせて5分ごとに流す。
 */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)
fun Context.snapshotFlow(): kotlinx.coroutines.flow.Flow<WidgetSnapshot> {
    val e = widgetEntry()
    return kotlinx.coroutines.flow.combine(
        e.timer().state, e.sessions().all, e.subjects().active, e.goals().goals, e.settings().settings,
    ) { t, _, _, _, _ -> t != null && t.isRunning }
        .debounce(300)
        .flatMapLatest { running ->
            kotlinx.coroutines.flow.flow {
                while (true) {
                    emit(Unit)
                    kotlinx.coroutines.delay(if (running) 60_000L else 300_000L)
                }
            }
        }
        .map { loadSnapshot() }
}
