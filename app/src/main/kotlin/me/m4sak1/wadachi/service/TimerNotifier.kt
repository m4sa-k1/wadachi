package me.m4sak1.wadachi.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import me.m4sak1.wadachi.MainActivity
import me.m4sak1.wadachi.R
import me.m4sak1.wadachi.domain.timer.ActiveTimer
import me.m4sak1.wadachi.domain.timer.Phase
import me.m4sak1.wadachi.domain.timer.PomodoroBar
import me.m4sak1.wadachi.domain.timer.TimerMode

/** 今日の、この計測より前の合計（秒）と、1日の目標（秒。0 なら目標なし）。 */
data class TodayInfo(val beforeSec: Long, val goalSec: Long)

/** 計測中の通知（docs/spec.md §3 F1・F2 共通）。時計は通知の Chronometer に任せる。 */
class TimerNotifier(private val context: Context, private val subjectName: (String?) -> String) {
    companion object {
        const val CH_TIMER = "timer"
        const val CH_ALERT = "timer_alert"
        const val ID_TIMER = 1001
        const val ID_ALERT = 1002
        const val ID_OVERRUN = 1003
        const val ID_GOAL = 1004
        const val ACTION_PAUSE = "me.m4sak1.wadachi.PAUSE"
        const val ACTION_RESUME = "me.m4sak1.wadachi.RESUME"
        const val ACTION_FINISH = "me.m4sak1.wadachi.FINISH"
        const val ACTION_NEXT = "me.m4sak1.wadachi.NEXT"
        const val ACTION_KEEP = "me.m4sak1.wadachi.KEEP"
        const val EXTRA_ADJUST_END = "adjust_end"
        const val EXTRA_OPEN_TIMER = "open_timer"
        const val ACTION_GOAL_CLOSE = "me.m4sak1.wadachi.GOAL_CLOSE"
        private const val TERRACOTTA = 0xFFA8330F.toInt()
    }

    private val nm = context.getSystemService(NotificationManager::class.java)

    /** 次に来るのが休憩か。待機中は、終わった段階の次を見る。 */
    private fun upcomingBreak(t: ActiveTimer) = if (t.awaitingNext) t.phase == Phase.FOCUS else t.phase != Phase.FOCUS

    /** 次に来る休憩の長さ（分）。 */
    private fun upcomingBreakMinutes(t: ActiveTimer): Int {
        val long = if (t.awaitingNext) t.setIndex >= t.plan.sets else t.phase == Phase.LONG_BREAK
        return if (long) t.plan.longBreakMinutes else t.plan.shortBreakMinutes
    }

    /** 次の集中が何セット目か。 */
    private fun upcomingSet(t: ActiveTimer): Int = when {
        upcomingBreak(t) -> t.setIndex + 1
        t.awaitingNext -> if (t.phase == Phase.LONG_BREAK) 1 else t.setIndex + 1
        else -> t.setIndex
    }

    private fun hm(sec: Long) = me.m4sak1.wadachi.ui.common.hmText(sec)

    fun createChannels() {
        nm.createNotificationChannel(
            NotificationChannel(CH_TIMER, context.getString(R.string.ch_timer), NotificationManager.IMPORTANCE_LOW).apply {
                description = context.getString(R.string.ch_timer_desc)
                setShowBadge(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERT, context.getString(R.string.ch_alert), NotificationManager.IMPORTANCE_HIGH).apply {
                description = context.getString(R.string.ch_alert_desc)
            },
        )
    }

    private fun action(name: String, label: String): NotificationCompat.Action {
        val pi = PendingIntent.getService(
            context, name.hashCode(),
            Intent(context, TimerService::class.java).setAction(name),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Action.Builder(0, label, pi).build()
    }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_TIMER, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun base(channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_wadachi)
        .setColor(TERRACOTTA)
        .setContentIntent(openApp())
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setCategory(NotificationCompat.CATEGORY_STOPWATCH)

    /** 計測中・一時停止中・待機中の通知（消せない）。 */
    fun timerNotification(t: ActiveTimer, now: Long, today: TodayInfo? = null): Notification {
        val subject = subjectName(t.subjectId)
        // Android 16 以上では、ステータスバーのチップに出す
        val b = base(CH_TIMER).setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setRequestPromotedOngoing(true)
        when {
            t.awaitingNext -> {
                val toBreak = upcomingBreak(t)
                b.setSubText(context.getString(if (toBreak) R.string.n_focus_done else R.string.n_break_done))
                b.setContentTitle(if (toBreak) context.getString(R.string.n_take_break, upcomingBreakMinutes(t)) else context.getString(R.string.n_focus_for, t.plan.focusMinutes))
                b.setContentText(context.getString(R.string.n_next_set, subject, upcomingSet(t).coerceAtMost(t.plan.sets), t.plan.sets))
                b.addAction(action(ACTION_NEXT, context.getString(if (toBreak) R.string.n_start_break else R.string.n_start_focus))).addAction(action(ACTION_FINISH, context.getString(R.string.finish)))
            }
            t.isPaused -> {
                // 時間は止まったまま。止めた時点の時間を出す
                val shown = t.remainingMs(now) ?: t.focusMs(now)
                b.setSubText(context.getString(R.string.paused))
                b.setContentTitle(context.getString(R.string.n_paused_title, subject))
                b.setContentText(context.getString(R.string.n_paused_text, me.m4sak1.wadachi.ui.common.clockText(shown)))
                b.setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(R.string.n_paused_text, me.m4sak1.wadachi.ui.common.clockText(shown))))
                b.addAction(action(ACTION_RESUME, context.getString(R.string.resume))).addAction(action(ACTION_FINISH, context.getString(R.string.finish)))
            }
            t.mode == TimerMode.POMODORO -> {
                val phaseLabel = when (t.phase) {
                    Phase.FOCUS -> context.getString(R.string.n_focus_set, t.setIndex, t.plan.sets)
                    Phase.SHORT_BREAK -> context.getString(R.string.pomo_break)
                    Phase.LONG_BREAK -> context.getString(R.string.pomo_long)
                }
                val next = if (t.phase == Phase.FOCUS) context.getString(R.string.n_next_break, upcomingBreakMinutes(t)) else context.getString(R.string.n_next_focus, t.plan.focusMinutes)
                b.setSubText(phaseLabel).setContentTitle(context.getString(R.string.n_subject_pomo, subject)).setContentText(next)
                b.setStyle(pomodoroStyle(t, now))
                b.setUsesChronometer(true).setChronometerCountDown(true)
                    .setWhen(t.phaseEndsAt() ?: now).setShowWhen(true)
                b.addAction(action(ACTION_PAUSE, context.getString(R.string.pause)))
                    .addAction(action(ACTION_FINISH, context.getString(R.string.finish)))
                    .addAction(action(ACTION_NEXT, context.getString(if (t.phase == Phase.FOCUS) R.string.to_break else R.string.to_focus)))
            }
            else -> {
                b.setSubText(context.getString(R.string.timing)).setContentTitle(context.getString(R.string.n_subject_sw, subject)).setContentText(todayLine(t, now, today) ?: context.getString(R.string.n_counting))
                if (today != null && today.goalSec > 0) {
                    val total = today.beforeSec + t.focusMs(now) / 1000
                    b.setStyle(
                        NotificationCompat.ProgressStyle()
                            .setProgressSegments(listOf(NotificationCompat.ProgressStyle.Segment(today.goalSec.toInt()).setColor(TERRACOTTA)))
                            .setProgress(total.coerceAtMost(today.goalSec).toInt()),
                    )
                }
                // 一時停止をはさんでも合うように、いまの経過に合わせた開始時刻を置く
                b.setUsesChronometer(true).setWhen(now - t.focusMs(now)).setShowWhen(true)
                b.addAction(action(ACTION_PAUSE, context.getString(R.string.pause))).addAction(action(ACTION_FINISH, context.getString(R.string.finish)))
            }
        }
        return b.build()
    }

    /** 今日の合計と、目標までの残り。 */
    private fun todayLine(t: ActiveTimer, now: Long, today: TodayInfo?): String? {
        today ?: return null
        val total = today.beforeSec + t.focusMs(now) / 1000
        val goal = hm(today.goalSec).replace(" 0m", "")
        return if (today.goalSec <= 0) context.getString(R.string.n_today, hm(total))
        else if (total >= today.goalSec) context.getString(R.string.n_today_met, hm(total), goal)
        else context.getString(R.string.n_today_left, hm(total), goal, hm(today.goalSec - total))
    }

    /** ポモドーロ1巡の流れ（設計書 NotifyKinds）。集中はテラコッタ、休憩は薄いテラコッタ、長い休憩は灰色。 */
    private fun pomodoroStyle(t: ActiveTimer, now: Long): NotificationCompat.ProgressStyle {
        val bar = PomodoroBar.of(t.plan, t.setIndex, t.phase, t.phaseElapsedMs(now))
        val style = NotificationCompat.ProgressStyle()
        bar.segments.forEach { s ->
            style.addProgressSegment(
                NotificationCompat.ProgressStyle.Segment(s.minutes).setColor(
                    when (s.phase) { Phase.FOCUS -> TERRACOTTA; Phase.SHORT_BREAK -> 0xFFFFB59C.toInt(); Phase.LONG_BREAK -> 0xFFE4DACD.toInt() },
                ),
            )
        }
        return style.setProgress(bar.positionMin)
    }

    /** 集中と休憩の切り替え（ヘッズアップ。設計書 NotifyKinds の4）。音と振動の有無は [sound] [vibrate] に従う。 */
    fun phaseChanged(t: ActiveTimer, sound: Boolean, vibrate: Boolean) {
        val toBreak = upcomingBreak(t)
        val set = upcomingSet(t)
        val title = if (toBreak) context.getString(R.string.n_take_break, upcomingBreakMinutes(t)) else context.getString(R.string.n_focus_for, t.plan.focusMinutes)
        val text = when {
            toBreak && set > t.plan.sets -> context.getString(R.string.n_cycle_done)
            toBreak -> context.getString(R.string.n_good_next, set, t.plan.sets)
            else -> context.getString(R.string.n_start_set, set, t.plan.sets)
        }
        val b = base(CH_ALERT).setAutoCancel(true).setOnlyAlertOnce(false)
            .setSubText(context.getString(if (toBreak) R.string.n_focus_done else R.string.n_break_done))
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        var defaults = 0
        if (sound) defaults = defaults or Notification.DEFAULT_SOUND
        if (vibrate) defaults = defaults or Notification.DEFAULT_VIBRATE
        b.setDefaults(defaults)
        if (t.awaitingNext) {
            b.addAction(action(ACTION_NEXT, context.getString(if (toBreak) R.string.n_start_break else R.string.n_start_focus)))
                .addAction(action(ACTION_FINISH, context.getString(R.string.finish)))
        }
        nm.notify(ID_ALERT, b.build())
    }

    /** 止め忘れの確認（1回だけ）。 */
    fun overrun(hours: Int, subjectId: String? = null) {
        val subject = subjectId?.let(subjectName)?.takeIf { it.isNotBlank() && it != context.getString(R.string.uncategorized) && it != context.getString(R.string.no_subject) }
        val text = if (subject != null) context.getString(R.string.n_still_subject, subject) else context.getString(R.string.n_still)
        val n = base(CH_ALERT).setAutoCancel(true)
            .setSubText(context.getString(R.string.n_check))
            .setContentTitle(context.getString(R.string.n_hours_passed, hours))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .addAction(action(ACTION_KEEP, context.getString(R.string.keep)))
            .addAction(action(ACTION_FINISH, context.getString(R.string.end_here)))
            .addAction(
                NotificationCompat.Action.Builder(
                    0, context.getString(R.string.fix_time),
                    PendingIntent.getActivity(
                        context, 7, Intent(context, MainActivity::class.java).putExtra(EXTRA_ADJUST_END, true)
                            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                ).build(),
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        nm.notify(ID_OVERRUN, n)
    }

    /** 目標を達成した通知。押すとお祝いの画面が開く。 */
    fun goalReached(c: Celebration) {
        val daily = c.kind == GoalKind.DAILY
        val text = if (daily) context.getString(R.string.n_cele_daily, hm(c.totalSec), c.streak) else context.getString(R.string.n_cele_weekly, hm(c.weekTotalSec), c.streak)
        val n = base(CH_ALERT).setAutoCancel(true)
            .setSubText(context.getString(R.string.congrats))
            .setContentTitle(context.getString(if (daily) R.string.n_goal_daily else R.string.n_goal_weekly))
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .addAction(NotificationCompat.Action.Builder(0, context.getString(R.string.share_title), openApp()).build())
            .addAction(
                NotificationCompat.Action.Builder(
                    0, context.getString(R.string.close),
                    PendingIntent.getBroadcast(
                        context, ID_GOAL, Intent(context, me.m4sak1.wadachi.reminder.DismissReceiver::class.java).setAction(ACTION_GOAL_CLOSE),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                ).build(),
            )
            .build()
        nm.notify(ID_GOAL, n)
    }

    fun cancelAlerts() {
        nm.cancel(ID_ALERT)
        nm.cancel(ID_OVERRUN)
    }
}
