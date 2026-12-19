package me.m4sak1.wadachi.data.settings

import java.time.DayOfWeek

enum class DarkMode { AUTO, LIGHT, DARK }

data class PomodoroSettings(
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val setsUntilLong: Int = 4,
    /** 切り替わったら自動で次へ進む（既定はオフ）。 */
    val autoAdvance: Boolean = false,
    val sound: Boolean = true,
)

/** 設定（docs/spec.md §6）。DataStore に保存する。 */
data class AppSettings(
    /** 1日が始まる時刻（0時からの分）。既定は午前4時（240）。1分単位で選べる。 */
    val dayStartMinute: Int = 240,
    val weekStartDay: DayOfWeek = DayOfWeek.MONDAY,
    val pomodoro: PomodoroSettings = PomodoroSettings(),
    /** 目標を達成したときのお祝いを見せる。 */
    val celebrate: Boolean = true,
    /** 目標に届いた日は、リマインダーを出さない。 */
    val muteRemindersWhenGoalMet: Boolean = true,
    /** 止め忘れの確認までの時間（時間）。 */
    val overrunCheckHours: Int = 3,
    val darkMode: DarkMode = DarkMode.AUTO,
    val splash: Boolean = true,
    /** FAB の色（ARGB）。既定はコーラル。 */
    val fabColor: Long = 0xFFFF6F61,
    val vibration: Boolean = true,
    val updateCheckEnabled: Boolean = true,
    val lastUpdateCheckAt: Long = 0L,
    val onboardingDone: Boolean = false,
    /** 画面の動きを減らす。null は「端末の設定（アニメーションを削除）に合わせる」。 */
    val reduceMotion: Boolean? = null,
)
