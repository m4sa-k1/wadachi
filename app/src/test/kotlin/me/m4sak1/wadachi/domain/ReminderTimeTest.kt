package me.m4sak1.wadachi.domain

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderTimeTest {
    private val zone = ZoneId.of("Asia/Tokyo")
    private fun at(d: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 5, d, h, m).atZone(zone).toInstant()

    @Test fun laterToday() {
        // 2026-05-11 は月曜
        val n = ReminderTime.next(19 * 60, ReminderTime.WEEKDAYS, at(11, 9), zone)!!
        assertEquals(11, n.dayOfMonth); assertEquals(19, n.hour)
    }

    @Test fun passedGoesToNextMatchingDay() {
        val n = ReminderTime.next(19 * 60, ReminderTime.WEEKDAYS, at(15, 20), zone)!! // 金の夜 → 月
        assertEquals(18, n.dayOfMonth)
    }

    @Test fun exactNowIsNotNext() {
        val n = ReminderTime.next(19 * 60, ReminderTime.ALL, at(11, 19), zone)!!
        assertEquals(12, n.dayOfMonth)
    }

    @Test fun noDays() = assertNull(ReminderTime.next(0, 0, at(11, 9), zone))

    @Test fun labels() {
        assertEquals("平日", ReminderTime.label(ReminderTime.WEEKDAYS))
        assertEquals("月・水", ReminderTime.label(ReminderTime.toggle(ReminderTime.toggle(0, DayOfWeek.MONDAY), DayOfWeek.WEDNESDAY)))
    }
}
