package me.m4sak1.wadachi.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** リマインダーの時刻の計算。曜日は月曜をビット0、日曜をビット6にした値で持つ。 */
object ReminderTime {
    const val WEEKDAYS = 0b0011111
    const val WEEKEND = 0b1100000
    const val ALL = 0b1111111

    fun isOn(mask: Int, day: DayOfWeek): Boolean = mask and (1 shl (day.value - 1)) != 0
    fun toggle(mask: Int, day: DayOfWeek): Int = mask xor (1 shl (day.value - 1))

    /** [now] より後で、いちばん近い通知の時刻。曜日が1つもなければ null。 */
    fun next(minuteOfDay: Int, mask: Int, now: Instant, zone: ZoneId): ZonedDateTime? {
        if (mask and ALL == 0) return null
        val start = now.atZone(zone)
        for (i in 0..7) {
            val d = start.toLocalDate().plusDays(i.toLong())
            if (!isOn(mask, d.dayOfWeek)) continue
            val t = d.atTime(minuteOfDay / 60, minuteOfDay % 60).atZone(zone)
            if (t.toInstant().isAfter(now)) return t
        }
        return null
    }

    /** 「平日」「土日」「毎日」「月・水」のような短い言い方。 */
    fun label(mask: Int): String {
        val m = mask and ALL
        val names = "月火水木金土日"
        return when (m) {
            ALL -> "毎日"; WEEKDAYS -> "平日"; WEEKEND -> "土日"; 0 -> "曜日なし"
            else -> names.filterIndexed { i, _ -> m and (1 shl i) != 0 }.toList().joinToString("・")
        }
    }
}
