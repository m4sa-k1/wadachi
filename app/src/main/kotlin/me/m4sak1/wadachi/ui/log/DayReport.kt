package me.m4sak1.wadachi.ui.log

import java.time.LocalDate
import java.time.ZoneId
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SubjectEntity

/** その日の1つの記録。時刻は、その日の 0:00 からの分（日付が変わったあとは 1440 を超える）。 */
data class DaySlice(
    val session: SessionEntity,
    val subjectName: String?,
    val colorKey: String?,
    val startMin: Int,
    val endMin: Int,
)

/** 科目ごとの合計。 */
data class DaySubject(val name: String?, val colorKey: String?, val sec: Long)

/** その日の記録をまとめたもの（その日の画面と、共有の画像の両方で使う）。 */
data class DayReport(
    val date: LocalDate,
    val totalSec: Long,
    /** 始まった順。 */
    val slices: List<DaySlice>,
    /** 長い順。 */
    val subjects: List<DaySubject>,
    val goalMinutes: Int,
) {
    val firstStart: Int get() = slices.minOfOrNull { it.startMin } ?: 0
    val lastEnd: Int get() = slices.maxOfOrNull { it.endMin } ?: 0
    val longestSec: Long get() = slices.maxOfOrNull { it.session.durationSec } ?: 0L
    val goalFraction: Float get() = if (goalMinutes > 0) totalSec / (goalMinutes * 60f) else 0f
    val goalMet: Boolean get() = goalMinutes > 0 && totalSec >= goalMinutes * 60L

    companion object {
        /** 時刻（その日の 0:00 からの分）を「9:05」のように書く。24 時を過ぎたら日付をまたいだ時刻にする。 */
        fun clock(min: Int): String = "%d:%02d".format((min / 60) % 24, min % 60)

        fun of(
            date: LocalDate,
            rows: List<SessionEntity>,
            subjects: Map<String, SubjectEntity>,
            goalMinutes: Int,
            zone: ZoneId = ZoneId.systemDefault(),
        ): DayReport {
            val midnight = date.atStartOfDay(zone).toInstant().toEpochMilli()
            fun min(ms: Long) = ((ms - midnight) / 60_000L).toInt()
            val slices = rows.sortedBy { it.startedAt }.map { r ->
                val s = r.subjectId?.let { subjects[it] }
                val start = min(r.startedAt)
                // 手で足した記録などで終わりが始まりより前のときも、少なくとも勉強した時間ぶんの長さにする
                val end = maxOf(min(r.endedAt), start + (r.durationSec / 60L).toInt(), start + 1)
                DaySlice(r, s?.name, s?.colorKey, start, end)
            }
            val bySubject = rows.groupBy { it.subjectId }.map { (id, list) ->
                val s = id?.let { subjects[it] }
                DaySubject(s?.name, s?.colorKey, list.sumOf { it.durationSec })
            }.sortedByDescending { it.sec }
            return DayReport(date, rows.sumOf { it.durationSec }, slices, bySubject, goalMinutes)
        }

    }
}
