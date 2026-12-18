package me.m4sak1.wadachi.domain

import me.m4sak1.wadachi.domain.timer.ActiveTimer
import me.m4sak1.wadachi.domain.timer.Phase
import me.m4sak1.wadachi.domain.timer.PomodoroPlan
import me.m4sak1.wadachi.domain.timer.TimerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerTest {
    private val min = 60_000L
    private fun sw() = ActiveTimer(TimerMode.STOPWATCH, "s", startedAt = 0)
    private fun pomo(auto: Boolean = false, sets: Int = 2) = ActiveTimer(
        TimerMode.POMODORO, null, 0,
        plan = PomodoroPlan(25, 5, 15, sets, auto),
    )

    @Test fun stopwatchPauseResume() {
        val t = sw().pause(10 * min).resume(30 * min)
        assertEquals(10 * min, t.focusMs(30 * min))
        assertEquals(15 * min, t.focusMs(35 * min))
    }

    @Test fun finishUsesFocusOnly() {
        val d = sw().pause(10 * min).finish(50 * min)
        assertEquals(600L, d.durationSec)
        assertEquals(50 * min, d.endedAt)
    }

    @Test fun pomodoroWaitsWhenNotAuto() {
        val (t, changes) = pomo().advance(26 * min)
        assertTrue(t.awaitingNext)
        assertEquals(listOf(Phase.FOCUS), changes)
        assertEquals(25 * min, t.focusMs(100 * min)) // 待機中は増えない
    }

    @Test fun startNextGoesToShortBreakThenFocus() {
        var (t, _) = pomo().advance(26 * min)
        t = t.startNext(27 * min)
        assertEquals(Phase.SHORT_BREAK, t.phase)
        assertEquals(32 * min, t.phaseEndsAt())
        val (t2, _) = t.advance(33 * min)
        val t3 = t2.startNext(34 * min)
        assertEquals(Phase.FOCUS, t3.phase)
        assertEquals(2, t3.setIndex)
    }

    @Test fun longBreakAfterLastSet() {
        val (t, ch) = pomo(auto = true, sets = 1).advance(26 * min)
        assertEquals(Phase.LONG_BREAK, t.phase)
        assertEquals(listOf(Phase.LONG_BREAK), ch)
        assertEquals(25 * min, t.focusMs(26 * min))
    }

    @Test fun autoAdvanceCatchesUpAfterLongGap() {
        val (t, _) = pomo(auto = true, sets = 2).advance(25 * min + 5 * min + 10 * min)
        assertEquals(Phase.FOCUS, t.phase)
        assertEquals(2, t.setIndex)
        assertEquals(25 * min + 10 * min, t.focusMs(60 * min - 20 * min + 0))
    }

    @Test fun skipFocusKeepsElapsed() {
        val t = pomo().skipPhase(10 * min)
        assertEquals(Phase.SHORT_BREAK, t.phase)
        assertEquals(10 * min, t.focusMs(10 * min))
    }

    @Test fun overrun() {
        val t = sw()
        assertEquals(3 * 60 * min, t.overrunAt(3))
        assertNull(t.pause(min).overrunAt(3))
    }

    @Test fun encodeDecode() {
        val t = pomo(auto = true).pause(5 * min)
        assertEquals(t, ActiveTimer.decode(t.encode()))
    }

    @Test fun finishCountsCompletedSets() {
        val t0 = pomo(sets = 4)
        // 1セット目の途中で終える: 0セット
        assertEquals(0, t0.finish(10 * min).completedSets)
        assertEquals(4, t0.finish(10 * min).plannedSets)
        // 1セット目の集中が終わった直後（待機中）: 1セット
        assertEquals(1, t0.advance(25 * min).first.finish(25 * min).completedSets)
        // ストップウォッチには付かない
        assertNull(sw().finish(10 * min).plannedSets)
    }
}
