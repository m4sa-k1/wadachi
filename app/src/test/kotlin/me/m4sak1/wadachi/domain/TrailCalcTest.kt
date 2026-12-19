package me.m4sak1.wadachi.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SessionSource
import org.junit.Assert.assertEquals
import org.junit.Test

class TrailCalcTest {
    private val zone = ZoneId.of("Asia/Tokyo")
    private fun ms(d: Int, h: Int, m: Int = 0) =
        LocalDateTime.of(2026, 5, d, h, m).atZone(zone).toInstant().toEpochMilli()
    private fun s(subject: String?, start: Long, end: Long, sec: Long) =
        SessionEntity("x$start", subject, start, end, sec, SessionSource.STOPWATCH, null, 0, 0)

    @Test fun perDaySubject() {
        val r = TrailCalc.perDaySubject(listOf(s("a", ms(10, 10), ms(10, 11), 3600), s(null, ms(10, 12), ms(10, 12, 30), 1800)), zone, 240)
        assertEquals(3600L, r[LocalDate.of(2026, 5, 10)]!!["a"])
        assertEquals(1800L, r[LocalDate.of(2026, 5, 10)]!![null])
    }

    @Test fun levels() {
        assertEquals(0, TrailCalc.level(30, 180))
        assertEquals(1, TrailCalc.level(600, 180))
        assertEquals(4, TrailCalc.level(180 * 60, 180))
    }

    @Test fun hourHistogramSplitsAcrossHours() {
        val h = TrailCalc.hourHistogram(listOf(s("a", ms(10, 20, 30), ms(10, 21, 30), 3600)), zone)
        assertEquals(1800L, h[20]); assertEquals(1800L, h[21])
    }

    @Test fun weekdayAverage() {
        val t = mapOf(LocalDate.of(2026, 5, 4) to 3600L) // 月曜
        val a = TrailCalc.weekdayAverages(t, LocalDate.of(2026, 5, 4), LocalDate.of(2026, 5, 17))
        assertEquals(1800L, a[DayOfWeek.MONDAY]); assertEquals(0L, a[DayOfWeek.TUESDAY])
    }

    @Test fun focus() {
        val f = TrailCalc.focus(listOf(s("a", 0, 1, 600), s("a", 0, 1, 1800)))
        assertEquals(1200L, f.avgSec); assertEquals(1800L, f.longestSec); assertEquals(2, f.count)
    }

    @Test fun setRate() {
        fun p(planned: Int?, done: Int?) = s("a", 0, 1, 600).copy(plannedSets = planned, completedSets = done)
        assertEquals(null, TrailCalc.setRate(listOf(s("a", 0, 1, 600))))
        val r = TrailCalc.setRate(listOf(p(4, 4), p(4, 2), p(null, null)))!!
        assertEquals(6, r.completed); assertEquals(8, r.planned); assertEquals(75, r.percent)
    }
}
