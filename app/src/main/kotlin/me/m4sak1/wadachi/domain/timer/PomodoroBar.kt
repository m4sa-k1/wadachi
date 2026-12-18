package me.m4sak1.wadachi.domain.timer

/** 通知の帯に描く、ポモドーロ1巡の流れ。区切りの長さと、いまの位置（どちらも分）。 */
data class PomodoroBar(val segments: List<Segment>, val positionMin: Int) {
    data class Segment(val phase: Phase, val minutes: Int)
    val totalMin: Int get() = segments.sumOf { it.minutes }

    companion object {
        /** 集中、休憩、集中、…、最後は長い休憩。いまの位置は、いまの段階の経過までを含める。 */
        fun of(plan: PomodoroPlan, setIndex: Int, phase: Phase, phaseElapsedMs: Long): PomodoroBar {
            val segs = buildList {
                for (i in 1..plan.sets) {
                    add(Segment(Phase.FOCUS, plan.focusMinutes))
                    add(if (i == plan.sets) Segment(Phase.LONG_BREAK, plan.longBreakMinutes) else Segment(Phase.SHORT_BREAK, plan.shortBreakMinutes))
                }
            }
            val idx = (setIndex - 1).coerceIn(0, plan.sets - 1) * 2 + if (phase == Phase.FOCUS) 0 else 1
            val before = segs.take(idx).sumOf { it.minutes }
            val within = (phaseElapsedMs / 60_000L).toInt().coerceAtMost(segs[idx].minutes)
            return PomodoroBar(segs, before + within)
        }
    }
}
