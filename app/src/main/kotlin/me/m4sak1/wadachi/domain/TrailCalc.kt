package me.m4sak1.wadachi.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import me.m4sak1.wadachi.data.db.SessionEntity

/** Trail（統計）の計算。docs/spec.md §3 F5。 */
object TrailCalc {

    /** 日ごと・科目ごとの勉強秒数（日をまたぐ記録は分ける）。科目なしは null。 */
    fun perDaySubject(
        sessions: List<SessionEntity>, zone: ZoneId, dayStartMinute: Int,
    ): Map<LocalDate, Map<String?, Long>> {
        val out = HashMap<LocalDate, MutableMap<String?, Long>>()
        for (s in sessions) {
            if (s.deletedAt != null) continue
            val split = StudyDays.splitByDay(
                Instant.ofEpochMilli(s.startedAt), Instant.ofEpochMilli(s.endedAt), s.durationSec, zone, dayStartMinute,
            )
            for ((d, sec) in split) {
                val m = out.getOrPut(d) { HashMap() }
                m[s.subjectId] = (m[s.subjectId] ?: 0L) + sec
            }
        }
        return out
    }

    /** ヒートマップの濃さ（0〜4）。1日の目標に対する割合で決める。 */
    fun level(sec: Long, goalMinutes: Int): Int {
        if (sec < Stats.STUDIED_MIN_SECONDS) return 0
        val f = Stats.progress(sec, goalMinutes)
        return when {
            f >= 1f -> 4
            f >= 0.66f -> 3
            f >= 0.33f -> 2
            else -> 1
        }
    }

    /** 時間帯ごとの勉強秒数（0〜23時）。記録の実時間を1時間ごとに分けて、勉強した長さの比で割り振る。 */
    fun hourHistogram(sessions: List<SessionEntity>, zone: ZoneId): LongArray {
        val h = LongArray(24)
        for (s in sessions) {
            if (s.deletedAt != null || s.durationSec <= 0) continue
            val wall = s.endedAt - s.startedAt
            if (wall <= 0) { h[Instant.ofEpochMilli(s.startedAt).atZone(zone).hour] += s.durationSec; continue }
            var t = s.startedAt
            while (t < s.endedAt) {
                val z = Instant.ofEpochMilli(t).atZone(zone)
                val next = z.plusHours(1).withMinute(0).withSecond(0).withNano(0).toInstant().toEpochMilli()
                val end = minOf(next, s.endedAt)
                h[z.hour] += s.durationSec * (end - t) / wall
                t = end
            }
        }
        return h
    }

    /** 曜日ごとの平均（秒）。[from]〜[to] のすべての日（勉強しなかった日も0として）で平均する。 */
    fun weekdayAverages(totals: Map<LocalDate, Long>, from: LocalDate, to: LocalDate): Map<DayOfWeek, Long> {
        val sum = HashMap<DayOfWeek, Long>(); val n = HashMap<DayOfWeek, Int>()
        var d = from
        while (!d.isAfter(to)) {
            sum[d.dayOfWeek] = (sum[d.dayOfWeek] ?: 0L) + (totals[d] ?: 0L)
            n[d.dayOfWeek] = (n[d.dayOfWeek] ?: 0) + 1
            d = d.plusDays(1)
        }
        return DayOfWeek.entries.associateWith { (sum[it] ?: 0L) / (n[it] ?: 1) }
    }

    data class Focus(val count: Int, val avgSec: Long, val longestSec: Long)

    /** ポモドーロの完走: 集中を終えたセット数 / 計画のセット数。計画が分かる記録だけ数える。 */
    data class SetRate(val completed: Int, val planned: Int) {
        val percent: Int get() = if (planned == 0) 0 else completed * 100 / planned
    }

    fun setRate(sessions: List<SessionEntity>): SetRate? {
        val live = sessions.filter { it.deletedAt == null && (it.plannedSets ?: 0) > 0 }
        if (live.isEmpty()) return null
        return SetRate(live.sumOf { (it.completedSets ?: 0).coerceAtMost(it.plannedSets ?: 0) }, live.sumOf { it.plannedSets ?: 0 })
    }

    fun focus(sessions: List<SessionEntity>): Focus {
        val live = sessions.filter { it.deletedAt == null && it.durationSec > 0 }
        if (live.isEmpty()) return Focus(0, 0, 0)
        return Focus(live.size, live.sumOf { it.durationSec } / live.size, live.maxOf { it.durationSec })
    }
}
