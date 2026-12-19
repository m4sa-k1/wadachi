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

/** 曜日の一文字（日本語 月、英語 M、中国語 一）。 */
fun weekdayNarrow(day: java.time.DayOfWeek, locale: Locale): String =
    day.getDisplayName(java.time.format.TextStyle.NARROW, locale)

/** 月日と曜日（日本語 12月20日(日)、英語 Sun, Dec 20）。言語ごとの並びは OS に任せる。 */
fun monthDayWeek(date: LocalDate, locale: Locale): String =
    DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMdEEE"), locale).format(date)

/** 月日（日本語 12月20日、英語 Dec 20）。 */
fun monthDay(date: LocalDate, locale: Locale): String =
    DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMd"), locale).format(date)

/** いまの表示言語。 */
val android.content.Context.appLocale: Locale get() = resources.configuration.locales[0]

/** いまの表示言語（画面の中で使う。言語が変わると読み直される）。 */
@androidx.compose.runtime.Composable
@androidx.compose.runtime.ReadOnlyComposable
fun currentLocale(): Locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
