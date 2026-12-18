package me.m4sak1.wadachi.domain.timer

import me.m4sak1.wadachi.data.db.SessionSource

enum class TimerMode { STOPWATCH, POMODORO }

enum class Phase { FOCUS, SHORT_BREAK, LONG_BREAK }

/** ポモドーロの計画（計測を始めた時点の設定を固定して持つ）。 */
data class PomodoroPlan(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val sets: Int = 4,
    val autoAdvance: Boolean = false,
) {
    fun durationMs(phase: Phase): Long = 60_000L * when (phase) {
        Phase.FOCUS -> focusMinutes
        Phase.SHORT_BREAK -> shortBreakMinutes
        Phase.LONG_BREAK -> longBreakMinutes
    }
}

/** 終わった計測。保存するときの材料。 */
data class SessionDraft(
    val subjectId: String?,
    val startedAt: Long,
    val endedAt: Long,
    val durationSec: Long,
    val source: SessionSource,
    val plannedSets: Int? = null,
    val completedSets: Int? = null,
)

/**
 * 計測中の状態（docs/spec.md §3 F1・F2、§6）。
 * 時刻は引数で受け取る純粋な計算なので、プロセスが終了しても保存した値から経過時間を復元できる。
 */
data class ActiveTimer(
    val mode: TimerMode,
    val subjectId: String?,
    /** 計測を始めた時刻。 */
    val startedAt: Long,
    val plan: PomodoroPlan = PomodoroPlan(),
    val phase: Phase = Phase.FOCUS,
    /** ポモドーロで、いま何セット目か（1から）。 */
    val setIndex: Int = 1,
    /** 今の段階を動かし始めた時刻（一時停止・待機中は意味を持たない）。 */
    val runStartedAt: Long = startedAt,
    /** 今の段階で、これまでに積んだ時間。 */
    val phaseBeforeMs: Long = 0L,
    /** 一時停止した時刻。動いていれば null。 */
    val pausedAt: Long? = null,
    /** 終わった集中の合計（休憩は含めない）。 */
    val focusDoneMs: Long = 0L,
    /** 段階が終わって、次へ進むのを待っている（自動で進めない設定のとき）。 */
    val awaitingNext: Boolean = false,
    /** 止め忘れの確認を出した。 */
    val overrunNotified: Boolean = false,
) {
    val isPaused get() = pausedAt != null
    val isRunning get() = pausedAt == null && !awaitingNext

    /** 今の段階の長さ。ストップウォッチは決まっていない（null）。 */
    val phaseDurationMs: Long? get() =
        if (mode == TimerMode.POMODORO) plan.durationMs(phase) else null

    fun phaseElapsedMs(now: Long): Long {
        val running = if (isRunning) (now - runStartedAt).coerceAtLeast(0) else 0L
        val total = phaseBeforeMs + running
        return phaseDurationMs?.let { minOf(total, it) } ?: total
    }

    /** 勉強した時間（集中だけ）。 */
    fun focusMs(now: Long): Long =
        focusDoneMs + if (phase == Phase.FOCUS) phaseElapsedMs(now) else 0L

    /** 残り時間（ポモドーロだけ）。 */
    fun remainingMs(now: Long): Long? = phaseDurationMs?.let { (it - phaseElapsedMs(now)).coerceAtLeast(0) }

    /** 今の段階が終わる時刻。動いていないときは null。 */
    fun phaseEndsAt(): Long? {
        val d = phaseDurationMs ?: return null
        return if (isRunning) runStartedAt + (d - phaseBeforeMs) else null
    }

    /** 止め忘れの確認を出す時刻（ストップウォッチで、動いているとき）。 */
    fun overrunAt(thresholdHours: Int): Long? =
        if (mode == TimerMode.STOPWATCH && isRunning && !overrunNotified)
            runStartedAt + (thresholdHours * 3_600_000L - focusDoneMs - phaseBeforeMs)
        else null

    fun pause(now: Long): ActiveTimer {
        if (!isRunning) return this
        return copy(pausedAt = now, phaseBeforeMs = phaseElapsedMs(now))
    }

    fun resume(now: Long): ActiveTimer {
        if (pausedAt == null) return this
        return copy(pausedAt = null, runStartedAt = now)
    }

    /**
     * 段階の終わりを過ぎていたら進める。進めた段階（切り替わり）を返す。
     * 自動で進める設定なら次の段階へ、そうでなければ「待機」にして止める。
     */
    fun advance(now: Long): Pair<ActiveTimer, List<Phase>> {
        var t = this
        val changes = mutableListOf<Phase>()
        while (t.mode == TimerMode.POMODORO && t.isRunning) {
            val end = t.phaseEndsAt() ?: break
            if (now < end) break
            if (t.plan.autoAdvance) {
                t = t.moveToNext(end)
                changes += t.phase
            } else {
                t = t.copy(
                    awaitingNext = true,
                    phaseBeforeMs = t.plan.durationMs(t.phase),
                )
                changes += t.phase
                break
            }
        }
        return t to changes
    }

    /** 次の段階へ（待機中に「休憩を始める」「集中を始める」を押したとき）。 */
    fun startNext(now: Long): ActiveTimer =
        if (mode == TimerMode.POMODORO) moveToNext(now) else this

    /** 集中↔休憩を、今すぐ切り替える（「休憩へ」「集中へ」）。 */
    fun skipPhase(now: Long): ActiveTimer {
        if (mode != TimerMode.POMODORO) return this
        // 集中の途中で切り上げたときは、そこまでの集中を数える
        return moveToNext(now, elapsedOverride = phaseElapsedMs(now))
    }

    private fun moveToNext(at: Long, elapsedOverride: Long? = null): ActiveTimer {
        val elapsed = elapsedOverride ?: phaseDurationMs ?: phaseBeforeMs
        val done = focusDoneMs + if (phase == Phase.FOCUS) elapsed else 0L
        val (nextPhase, nextSet) = when (phase) {
            Phase.FOCUS ->
                if (setIndex >= plan.sets) Phase.LONG_BREAK to setIndex else Phase.SHORT_BREAK to setIndex
            Phase.SHORT_BREAK -> Phase.FOCUS to setIndex + 1
            Phase.LONG_BREAK -> Phase.FOCUS to 1
        }
        return copy(
            phase = nextPhase, setIndex = nextSet, runStartedAt = at, phaseBeforeMs = 0L,
            pausedAt = null, focusDoneMs = done, awaitingNext = false,
        )
    }

    /** 終える。集中が0なら null（保存するものがない）。 */
    fun finish(now: Long): SessionDraft {
        val ms = focusMs(now)
        val source = if (mode == TimerMode.POMODORO) SessionSource.POMODORO else SessionSource.STOPWATCH
        val pomodoro = mode == TimerMode.POMODORO
        // 集中を終えたセット: これまでのセットと、いまの集中が終わっていればそのセット
        val done = (setIndex - 1) + if (phase != Phase.FOCUS || phaseElapsedMs(now) >= plan.durationMs(Phase.FOCUS)) 1 else 0
        return SessionDraft(subjectId, startedAt, now, ms / 1000, source,
            plannedSets = if (pomodoro) plan.sets else null,
            completedSets = if (pomodoro) done.coerceAtMost(plan.sets) else null)
    }

    /** 保存用の文字列（DataStore）。 */
    fun encode(): String = listOf(
        mode.name, subjectId.orEmpty(), startedAt, plan.focusMinutes, plan.shortBreakMinutes,
        plan.longBreakMinutes, plan.sets, plan.autoAdvance, phase.name, setIndex, runStartedAt,
        phaseBeforeMs, pausedAt ?: -1L, focusDoneMs, awaitingNext, overrunNotified,
    ).joinToString("|")

    companion object {
        fun decode(s: String): ActiveTimer? = runCatching {
            val p = s.split("|")
            ActiveTimer(
                mode = TimerMode.valueOf(p[0]),
                subjectId = p[1].ifEmpty { null },
                startedAt = p[2].toLong(),
                plan = PomodoroPlan(p[3].toInt(), p[4].toInt(), p[5].toInt(), p[6].toInt(), p[7].toBoolean()),
                phase = Phase.valueOf(p[8]),
                setIndex = p[9].toInt(),
                runStartedAt = p[10].toLong(),
                phaseBeforeMs = p[11].toLong(),
                pausedAt = p[12].toLong().takeIf { it >= 0 },
                focusDoneMs = p[13].toLong(),
                awaitingNext = p[14].toBoolean(),
                overrunNotified = p[15].toBoolean(),
            )
        }.getOrNull()
    }
}
