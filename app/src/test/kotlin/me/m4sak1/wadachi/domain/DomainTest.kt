package me.m4sak1.wadachi.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
    private val zone = ZoneId.of("Asia/Tokyo")
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0): Instant =
        LocalDateTime.of(y, m, d, h, min).atZone(zone).toInstant()
    private fun d(m: Int, day: Int) = LocalDate.of(2026, m, day)

    @Test fun dayBoundary() {
        assertEquals(d(5, 9), StudyDays.dayOf(at(2026, 5, 10, 3, 59), zone, 240))
        assertEquals(d(5, 10), StudyDays.dayOf(at(2026, 5, 10, 4, 0), zone, 240))
    }

    @Test fun splitAcrossBoundary() {
        // 3:00〜5:00 の2時間 → 前の日1時間、新しい日1時間
        val r = StudyDays.splitByDay(at(2026, 5, 10, 3), at(2026, 5, 10, 5), 7200, zone, 240)
        assertEquals(3600L, r[d(5, 9)])
        assertEquals(3600L, r[d(5, 10)])
    }

    @Test fun splitKeepsTotal() {
        val r = StudyDays.splitByDay(at(2026, 5, 10, 3, 30), at(2026, 5, 10, 4, 40), 3001, zone, 240)
        assertEquals(3001L, r.values.sum())
    }

    @Test fun noSplitWithinDay() {
        val r = StudyDays.splitByDay(at(2026, 5, 10, 10), at(2026, 5, 10, 11), 3600, zone, 240)
        assertEquals(mapOf(d(5, 10) to 3600L), r)
    }

    @Test fun weekStart() {
        assertEquals(d(5, 4), StudyDays.weekStart(d(5, 10), DayOfWeek.MONDAY))
        assertEquals(d(5, 10), StudyDays.weekStart(d(5, 10), DayOfWeek.SUNDAY))
    }

    @Test fun goal() {
        assertTrue(Stats.isGoalMet(3600, 60))
        assertFalse(Stats.isGoalMet(3599, 60))
        assertFalse(Stats.isGoalMet(100, 0))
    }

    @Test fun streakSimple() {
        val studied = (4..10).map { d(5, it) }.toSet()
        val r = Streak.compute(studied, d(5, 10), DayOfWeek.MONDAY)
        assertEquals(7, r.current)
        assertEquals(1, r.omamori)
    }

    @Test fun todayPendingDoesNotBreak() {
        val studied = (4..9).map { d(5, it) }.toSet()
        assertEquals(6, Streak.compute(studied, d(5, 10), DayOfWeek.MONDAY).current)
    }

    @Test fun oneRestDayPerWeek() {
        // 月火 勉強、水 休み（お休み枠）、木金 勉強
        val studied = setOf(d(5, 4), d(5, 5), d(5, 7), d(5, 8))
        val r = Streak.compute(studied, d(5, 9), DayOfWeek.MONDAY)
        assertEquals(4, r.current)
        assertEquals(setOf(d(5, 6)), r.restDays)
    }

    @Test fun secondMissBreaksWithoutOmamori() {
        val studied = setOf(d(5, 4), d(5, 7))
        val r = Streak.compute(studied, d(5, 8), DayOfWeek.MONDAY)
        // 5/5 お休み、5/6 は枠切れで途切れ、5/7 から1日
        assertEquals(1, r.current)
        assertEquals(1, r.best)
    }

    @Test fun omamoriCoversSecondMiss() {
        // 7日続けておまもりを得て、翌週に2日休む
        val studied = (4..10).map { d(5, it) }.toSet() + setOf(d(5, 13), d(5, 14))
        val r = Streak.compute(studied, d(5, 14), DayOfWeek.MONDAY)
        // 5/11 お休み枠、5/12 おまもり
        assertEquals(9, r.current)
        assertEquals(0, r.omamori)
        assertEquals(setOf(d(5, 12)), r.omamoriDays)
    }

    @Test fun omamoriCappedAtThree() {
        val studied = (1..30).map { LocalDate.of(2026, 5, 1).plusDays(it - 1L) }.toSet()
        assertEquals(3, Streak.compute(studied, d(5, 30), DayOfWeek.MONDAY).omamori)
    }
}
