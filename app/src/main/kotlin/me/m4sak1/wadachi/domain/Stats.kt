package me.m4sak1.wadachi.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import me.m4sak1.wadachi.data.db.SessionEntity

/** 集計（日ごと・週ごとの合計、目標の達成）。 */
object Stats {
    /** 1分以上の記録がある日を「勉強した日」とする（§3 F5）。 */
    const val STUDIED_MIN_SECONDS = 60L

    /** 記録を、日ごとの勉強秒数にまとめる。日をまたぐ記録は分ける。 */
    fun dailyTotals(
        sessions: List<SessionEntity>,
        zone: ZoneId,
        dayStartMinute: Int,
    ): Map<LocalDate, Long> {
        val totals = HashMap<LocalDate, Long>()
        for (s in sessions) {
            if (s.deletedAt != null) continue
            val split = StudyDays.splitByDay(
                Instant.ofEpochMilli(s.startedAt),
                Instant.ofEpochMilli(s.endedAt),
                s.durationSec,
                zone,
                dayStartMinute,
            )
            for ((day, sec) in split) totals[day] = (totals[day] ?: 0L) + sec
        }
        return totals
    }

    fun studiedDays(dailyTotals: Map<LocalDate, Long>): Set<LocalDate> =
        dailyTotals.filterValues { it >= STUDIED_MIN_SECONDS }.keys

    /** [date] を含む週の合計（秒）。 */
    fun weekTotal(dailyTotals: Map<LocalDate, Long>, date: LocalDate, weekStartDay: DayOfWeek): Long {
        val start = StudyDays.weekStart(date, weekStartDay)
        return (0L until 7L).sumOf { dailyTotals[start.plusDays(it)] ?: 0L }
    }

    /** 目標に対する達成度（0.0〜1.0 を超えてもよい）。目標が0なら0。 */
    fun progress(totalSec: Long, targetMinutes: Int): Float =
        if (targetMinutes <= 0) 0f else totalSec / 60f / targetMinutes

    fun isGoalMet(totalSec: Long, targetMinutes: Int): Boolean =
        targetMinutes > 0 && totalSec >= targetMinutes * 60L

    /** 勉強した日のうち、1日の目標に届いた日の数。 */
    fun goalMetDays(dailyTotals: Map<LocalDate, Long>, dailyTargetMinutes: Int): Pair<Int, Int> {
        val studied = dailyTotals.filterValues { it >= STUDIED_MIN_SECONDS }
        return studied.count { isGoalMet(it.value, dailyTargetMinutes) } to studied.size
    }
}
