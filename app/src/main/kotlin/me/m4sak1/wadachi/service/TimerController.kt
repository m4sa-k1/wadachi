package me.m4sak1.wadachi.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.timer.ActiveTimer
import me.m4sak1.wadachi.domain.timer.Phase
import me.m4sak1.wadachi.domain.timer.PomodoroPlan
import me.m4sak1.wadachi.domain.timer.TimerMode

/** 計測中に起きた、通知や音で知らせたい出来事。 */
sealed interface TimerEvent {
    data class PhaseChanged(val phase: Phase, val timer: ActiveTimer) : TimerEvent
    data object Overrun : TimerEvent
}

/**
 * 計測の窓口。状態は DataStore に保存するので、プロセスが終了しても復元できる（§6）。
 * 同時に動かせる計測は1つだけ。
 */
@Singleton
class TimerController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: DataStore<Preferences>,
    private val sessions: SessionRepository,
    private val settings: SettingsRepository,
    private val celebration: CelebrationManager,
    private val clock: Clock,
) {
    private val key = stringPreferencesKey("active_timer")
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow<ActiveTimer?>(null)
    val state: StateFlow<ActiveTimer?> = _state.asStateFlow()

    private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<TimerEvent> = _events

    init {
        // 起動時に、保存してある計測を戻す
        val saved = runBlocking { store.data.first()[key] }?.let(ActiveTimer::decode)
        _state.value = saved
    }

    fun now(): Long = clock.millis()

    /** 保存してある計測があれば、サービスを起こす（アプリの起動時に呼ぶ）。 */
    fun resumeServiceIfNeeded() {
        if (_state.value != null) startService()
    }

    suspend fun start(mode: TimerMode, subjectId: String?, pomodoro: PomodoroPlan? = null): Boolean =
        mutate { current ->
            if (current != null) return@mutate current // 同時に1つだけ
            val s = settings.settings.first().pomodoro
            val plan = pomodoro ?: PomodoroPlan(
                s.focusMinutes, s.shortBreakMinutes, s.longBreakMinutes, s.setsUntilLong, s.autoAdvance,
            )
            ActiveTimer(mode, subjectId, startedAt = now(), plan = plan)
        }.also { if (it != null) startService() } != null

    suspend fun setSubject(subjectId: String?) = mutate { it?.copy(subjectId = subjectId) }

    suspend fun pause() = mutate { it?.pause(now()) }
    suspend fun resume() = mutate { it?.resume(now()) }
    suspend fun togglePause() = mutate { if (it?.isPaused == true) it.resume(now()) else it?.pause(now()) }

    /** 待機中なら次の段階を始める。集中・休憩の途中なら切り上げて切り替える。 */
    suspend fun nextPhase() = mutate { t ->
        t?.let { if (it.awaitingNext) it.startNext(now()) else it.skipPhase(now()) }
    }

    /** 段階の終わりや止め忘れの時刻が来たか確かめる。サービスが時刻に合わせて呼ぶ。 */
    suspend fun tick() = mutate { t ->
        t ?: return@mutate null
        val (advanced, changes) = t.advance(now())
        changes.forEach { _events.tryEmit(TimerEvent.PhaseChanged(it, advanced)) }
        val limit = settings.settings.first().overrunCheckHours
        val at = advanced.overrunAt(limit)
        if (at != null && now() >= at) {
            _events.tryEmit(TimerEvent.Overrun)
            advanced.copy(overrunNotified = true)
        } else advanced
    }

    /**
     * 終える。[save] が false なら捨てる。保存するときは、科目と一言を渡せる。
     * 保存した記録の長さ（秒）を返す。捨てた・計測がなかったときは null。
     */
    suspend fun finish(save: Boolean, subjectId: String? = null, memo: String? = null, useSubject: Boolean = false, endAt: Long? = null): Long? {
        val t = _state.value ?: return null
        val draft = t.finish(endAt ?: now())
        mutate { null }
        if (!save || draft.durationSec <= 0) return null
        sessions.add(
            subjectId = if (useSubject) subjectId else draft.subjectId,
            startedAt = draft.startedAt,
            endedAt = draft.endedAt,
            durationSec = draft.durationSec,
            source = draft.source,
            memo = memo,
            plannedSets = draft.plannedSets,
            completedSets = draft.completedSets,
        )
        celebration.check()
        return draft.durationSec
    }

    /** 通知の「終了」。1分未満は保存せずに捨てる。 */
    fun finishFromNotification() {
        scope.launch {
            val t = _state.value ?: return@launch
            finish(save = t.focusMs(now()) >= 60_000L)
            // アプリを閉じているときは、通知でお祝いを知らせる
            celebration.pending.value?.let { TimerNotifier(context) { "" }.goalReached(it.kind == GoalKind.DAILY) }
        }
    }

    private suspend fun mutate(transform: suspend (ActiveTimer?) -> ActiveTimer?): ActiveTimer? =
        mutex.withLock {
            val next = transform(_state.value)
            if (next != _state.value) {
                store.edit { p -> if (next == null) p.remove(key) else p[key] = next.encode() }
                _state.value = next
            }
            next
        }

    private fun startService() {
        ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
    }
}
