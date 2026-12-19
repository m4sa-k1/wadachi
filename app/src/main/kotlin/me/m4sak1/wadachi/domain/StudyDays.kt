package me.m4sak1.wadachi.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek

/**
 * 「1日の区切り」（docs/spec.md §3 F5）。
 * 夜遅くまで勉強する人のために、日付が変わる時刻を dayStartMinute（0時からの分。既定は240 = 午前4時）にする。1分単位で選べる。
 * 例: 午前3時59分は前の日、午前4時は新しい日。
 */
object StudyDays {

    fun dayOf(instant: Instant, zone: ZoneId, dayStartMinute: Int): LocalDate =
        instant.atZone(zone).toLocalDateTime().minusMinutes(dayStartMinute.toLong()).toLocalDate()

    /** [date] の「1日」が始まる瞬間。 */
    fun startOf(date: LocalDate, zone: ZoneId, dayStartMinute: Int): Instant =
        date.atTime(dayStartMinute / 60 % 24, dayStartMinute % 60).atZone(zone).toInstant()

    /** 日付 [date] の「1日」の終わり（次の日の始まり）。 */
    fun endOf(date: LocalDate, zone: ZoneId, dayStartMinute: Int): Instant =
        startOf(date.plusDays(1), zone, dayStartMinute)

    /** [date] を含む週の最初の日。 */
    fun weekStart(date: LocalDate, weekStartDay: DayOfWeek): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(weekStartDay))

    /**
     * 1つの記録を、日ごとの勉強秒数に分ける。
     * 区切りの時刻をまたいだ記録は2日に分けて数える（§3 F5）。
     * 休憩や一時停止があるので、[durationSec]（勉強した秒数）を、日ごとの実際の長さの比で割り振る。
     */
    fun splitByDay(
        startedAt: Instant,
        endedAt: Instant,
        durationSec: Long,
        zone: ZoneId,
        dayStartMinute: Int,
    ): Map<LocalDate, Long> {
        if (durationSec <= 0) return emptyMap()
        val firstDay = dayOf(startedAt, zone, dayStartMinute)
        val wallMillis = endedAt.toEpochMilli() - startedAt.toEpochMilli()
        if (wallMillis <= 0) return mapOf(firstDay to durationSec)

        val result = LinkedHashMap<LocalDate, Long>()
        var day = firstDay
        var assigned = 0L
        while (true) {
            val dayStart = maxOf(startedAt, startOf(day, zone, dayStartMinute))
            val dayEnd = minOf(endedAt, endOf(day, zone, dayStartMinute))
            val isLast = !endOf(day, zone, dayStartMinute).isBefore(endedAt)
            val share = if (isLast) {
                durationSec - assigned
            } else {
                val overlap = dayEnd.toEpochMilli() - dayStart.toEpochMilli()
                (durationSec * overlap / wallMillis)
            }
            if (share > 0) result[day] = (result[day] ?: 0L) + share
            assigned += share
            if (isLast) break
            day = day.plusDays(1)
        }
        return result
    }
}
