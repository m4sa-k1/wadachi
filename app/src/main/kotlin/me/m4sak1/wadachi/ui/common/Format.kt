package me.m4sak1.wadachi.ui.common

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 時間の表し方。例: 2h 30m、40m、0m。 */
fun hm(seconds: Long): Pair<Long, Long> = (seconds / 3600) to (seconds % 3600 / 60)

fun hmText(seconds: Long): String {
    val (h, m) = hm(seconds)
    // ちょうどの時間は「3h」とし、「3h 0m」とは書かない
    return when { h > 0 && m == 0L -> "${h}h"; h > 0 -> "${h}h ${m}m"; else -> "${m}m" }
}

/** 計測の時計。1時間未満は 18:42、以上は 1:02:03。 */
fun clockText(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600
    val m = s % 3600 / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

private val eyebrowFormat = DateTimeFormatter.ofPattern("M/d EEE", Locale.ENGLISH)

/** 見出しの上の小さな日付。例: 12/18 FRI */
fun eyebrowDate(date: LocalDate): String = eyebrowFormat.format(date).uppercase(Locale.ENGLISH)
