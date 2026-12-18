package me.m4sak1.wadachi.domain

import java.time.DayOfWeek
import java.time.LocalDate

/** 連続記録の結果。 */
data class StreakResult(
    /** いまの連続日数（勉強した日の数。お休みの日は数えない）。 */
    val current: Int,
    /** これまでの最長。途切れても残す。 */
    val best: Int,
    /** いま持っているおまもりの数（0〜3）。 */
    val omamori: Int,
    /** 「週1日のお休み」で埋めた日。 */
    val restDays: Set<LocalDate>,
    /** おまもりを使って埋めた日。 */
    val omamoriDays: Set<LocalDate>,
)

/**
 * 連続記録日数（docs/spec.md §3 F5）。
 *
 * 1. 週に1日までは、勉強しなくても途切れない（週の区切りは設定の「週の始まり」）。
 * 2. 7日続けるごとにおまもりを1つもらえる（最大3つ）。お休みの枠を超えて休んだ日に自動で使う。
 * 3. どちらも使えないと途切れる。最長記録は残る。
 *
 * 今日はまだ終わっていないので、勉強していなくても途切れさせず、おまもりも使わない。
 */
object Streak {
    const val OMAMORI_EVERY = 7
    const val OMAMORI_MAX = 3

    fun compute(
        studiedDays: Set<LocalDate>,
        today: LocalDate,
        weekStartDay: DayOfWeek,
    ): StreakResult {
        val first = studiedDays.filter { !it.isAfter(today) }.minOrNull()
            ?: return StreakResult(0, 0, 0, emptySet(), emptySet())

        var current = 0
        var best = 0
        var omamori = 0
        val rest = linkedSetOf<LocalDate>()
        val used = linkedSetOf<LocalDate>()
        val restWeeks = hashSetOf<LocalDate>()

        var day = first
        while (!day.isAfter(today)) {
            when {
                day in studiedDays -> {
                    current++
                    if (current % OMAMORI_EVERY == 0) omamori = minOf(OMAMORI_MAX, omamori + 1)
                    best = maxOf(best, current)
                }
                day == today -> Unit // まだ終わっていない日は判定しない
                current == 0 -> Unit // もう途切れているので、何も使わない
                else -> {
                    val week = StudyDays.weekStart(day, weekStartDay)
                    if (restWeeks.add(week)) {
                        rest += day
                    } else if (omamori > 0) {
                        omamori--
                        used += day
                    } else {
                        current = 0
                    }
                }
            }
            day = day.plusDays(1)
        }
        return StreakResult(current, best, omamori, rest, used)
    }
}
