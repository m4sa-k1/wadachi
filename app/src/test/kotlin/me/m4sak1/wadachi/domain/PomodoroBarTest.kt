package me.m4sak1.wadachi.domain

import me.m4sak1.wadachi.domain.timer.Phase
import me.m4sak1.wadachi.domain.timer.PomodoroBar
import me.m4sak1.wadachi.domain.timer.PomodoroPlan
import org.junit.Assert.assertEquals
import org.junit.Test

class PomodoroBarTest {
    private val plan = PomodoroPlan(25, 5, 15, 4)

    @Test fun layout() {
        val bar = PomodoroBar.of(plan, 1, Phase.FOCUS, 0)
        assertEquals(8, bar.segments.size)
        assertEquals(25 * 4 + 5 * 3 + 15, bar.totalMin)
        assertEquals(Phase.LONG_BREAK, bar.segments.last().phase)
    }

    @Test fun position() {
        assertEquals(10, PomodoroBar.of(plan, 1, Phase.FOCUS, 10 * 60_000L).positionMin)
        assertEquals(25 + 2, PomodoroBar.of(plan, 1, Phase.SHORT_BREAK, 2 * 60_000L).positionMin)
        assertEquals(30 + 25 + 3, PomodoroBar.of(plan, 2, Phase.SHORT_BREAK, 3 * 60_000L).positionMin)
        // 段階より長い経過は、その段階の終わりで止める
        assertEquals(25, PomodoroBar.of(plan, 1, Phase.FOCUS, 99 * 60_000L).positionMin)
    }
}
