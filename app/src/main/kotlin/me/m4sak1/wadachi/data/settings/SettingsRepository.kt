package me.m4sak1.wadachi.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.time.DayOfWeek
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepository @Inject constructor(
    private val store: DataStore<Preferences>,
) {
    val settings: Flow<AppSettings> = store.data.map { it.toSettings() }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs -> prefs.write(transform(prefs.toSettings())) }
    }

    private object K {
        /** 以前の「時」だけの設定。読むだけ（新しい値は day_start_minute に保存する）。 */
        val dayStartHourOld = intPreferencesKey("day_start_hour")
        val dayStartMinute = intPreferencesKey("day_start_minute")
        val weekStartDay = intPreferencesKey("week_start_day")
        val focus = intPreferencesKey("pomodoro_focus")
        val shortBreak = intPreferencesKey("pomodoro_short")
        val longBreak = intPreferencesKey("pomodoro_long")
        val sets = intPreferencesKey("pomodoro_sets")
        val autoAdvance = booleanPreferencesKey("pomodoro_auto_advance")
        val sound = booleanPreferencesKey("pomodoro_sound")
        val celebrate = booleanPreferencesKey("celebrate")
        val muteReminders = booleanPreferencesKey("mute_reminders_when_goal_met")
        val overrunHours = intPreferencesKey("overrun_check_hours")
        val darkMode = stringPreferencesKey("dark_mode")
        val splash = booleanPreferencesKey("splash")
        val fabColor = longPreferencesKey("fab_color")
        val vibration = booleanPreferencesKey("vibration")
        val updateCheck = booleanPreferencesKey("update_check")
        val lastUpdateCheck = longPreferencesKey("last_update_check_at")
        val onboardingDone = booleanPreferencesKey("onboarding_done")
        val reduceMotion = booleanPreferencesKey("reduce_motion")
    }

    private fun Preferences.toSettings(): AppSettings {
        val d = AppSettings()
        val dp = d.pomodoro
        return AppSettings(
            dayStartMinute = this[K.dayStartMinute] ?: this[K.dayStartHourOld]?.let { it * 60 } ?: d.dayStartMinute,
            weekStartDay = this[K.weekStartDay]?.let { DayOfWeek.of(it) } ?: d.weekStartDay,
            pomodoro = PomodoroSettings(
                focusMinutes = this[K.focus] ?: dp.focusMinutes,
                shortBreakMinutes = this[K.shortBreak] ?: dp.shortBreakMinutes,
                longBreakMinutes = this[K.longBreak] ?: dp.longBreakMinutes,
                setsUntilLong = this[K.sets] ?: dp.setsUntilLong,
                autoAdvance = this[K.autoAdvance] ?: dp.autoAdvance,
                sound = this[K.sound] ?: dp.sound,
            ),
            celebrate = this[K.celebrate] ?: d.celebrate,
            muteRemindersWhenGoalMet = this[K.muteReminders] ?: d.muteRemindersWhenGoalMet,
            overrunCheckHours = this[K.overrunHours] ?: d.overrunCheckHours,
            darkMode = this[K.darkMode]?.let { runCatching { DarkMode.valueOf(it) }.getOrNull() } ?: d.darkMode,
            splash = this[K.splash] ?: d.splash,
            fabColor = this[K.fabColor] ?: d.fabColor,
            vibration = this[K.vibration] ?: d.vibration,
            updateCheckEnabled = this[K.updateCheck] ?: d.updateCheckEnabled,
            lastUpdateCheckAt = this[K.lastUpdateCheck] ?: d.lastUpdateCheckAt,
            onboardingDone = this[K.onboardingDone] ?: d.onboardingDone,
            reduceMotion = this[K.reduceMotion],
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.write(s: AppSettings) {
        this[K.dayStartMinute] = s.dayStartMinute
        this[K.weekStartDay] = s.weekStartDay.value
        this[K.focus] = s.pomodoro.focusMinutes
        this[K.shortBreak] = s.pomodoro.shortBreakMinutes
        this[K.longBreak] = s.pomodoro.longBreakMinutes
        this[K.sets] = s.pomodoro.setsUntilLong
        this[K.autoAdvance] = s.pomodoro.autoAdvance
        this[K.sound] = s.pomodoro.sound
        this[K.celebrate] = s.celebrate
        this[K.muteReminders] = s.muteRemindersWhenGoalMet
        this[K.overrunHours] = s.overrunCheckHours
        this[K.darkMode] = s.darkMode.name
        this[K.splash] = s.splash
        this[K.fabColor] = s.fabColor
        this[K.vibration] = s.vibration
        this[K.updateCheck] = s.updateCheckEnabled
        this[K.lastUpdateCheck] = s.lastUpdateCheckAt
        this[K.onboardingDone] = s.onboardingDone
        // 選んでいないあいだは保存せず、端末の設定に合わせ続ける
        if (s.reduceMotion == null) remove(K.reduceMotion) else this[K.reduceMotion] = s.reduceMotion
    }
}
