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
            NotificationChannel(CH_TIMER, "計測中", NotificationManager.IMPORTANCE_LOW).apply {
                description = "計測中の経過時間を表示します"
                setShowBadge(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERT, "切り替えと確認", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "集中と休憩の切り替え、止め忘れの確認"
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
                b.setSubText(if (toBreak) "集中おわり" else "休憩おわり")
                b.setContentTitle(if (toBreak) "${upcomingBreakMinutes(t)}分 休憩しましょう" else "${t.plan.focusMinutes}分 集中しましょう")
                b.setContentText("$subject · 次は ${upcomingSet(t).coerceAtMost(t.plan.sets)} / ${t.plan.sets} セット目です")
                b.addAction(action(ACTION_NEXT, if (toBreak) "休憩を始める" else "集中を始める")).addAction(action(ACTION_FINISH, "終了"))
            }
            t.isPaused -> {
                // 時間は止まったまま。止めた時点の時間を出す
                val shown = t.remainingMs(now) ?: t.focusMs(now)
                b.setSubText("一時停止中")
                b.setContentTitle("$subject · 一時停止中")
                b.setContentText("${me.m4sak1.wadachi.ui.common.clockText(shown)} で止めています。再開すると、続きから数えます")
                b.setStyle(NotificationCompat.BigTextStyle().bigText("${me.m4sak1.wadachi.ui.common.clockText(shown)} で止めています。再開すると、続きから数えます"))
                b.addAction(action(ACTION_RESUME, "再開")).addAction(action(ACTION_FINISH, "終了"))
            }
            t.mode == TimerMode.POMODORO -> {
                val phaseLabel = when (t.phase) {
                    Phase.FOCUS -> "集中 ${t.setIndex} / ${t.plan.sets}"
                    Phase.SHORT_BREAK -> "休憩"
                    Phase.LONG_BREAK -> "長い休憩"
                }
                val next = if (t.phase == Phase.FOCUS) "次は ${upcomingBreakMinutes(t)}分 の休憩" else "次は ${t.plan.focusMinutes}分 の集中"
                b.setSubText(phaseLabel).setContentTitle("$subject · ポモドーロ").setContentText(next)
                b.setStyle(pomodoroStyle(t, now))
                b.setUsesChronometer(true).setChronometerCountDown(true)
                    .setWhen(t.phaseEndsAt() ?: now).setShowWhen(true)
                b.addAction(action(ACTION_PAUSE, "一時停止"))
                    .addAction(action(ACTION_FINISH, "終了"))
                    .addAction(action(ACTION_NEXT, if (t.phase == Phase.FOCUS) "休憩へ" else "集中へ"))
            }
            else -> {
                b.setSubText("計測中").setContentTitle("$subject · ストップウォッチ").setContentText(todayLine(t, now, today) ?: "経過時間を数えています")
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
                b.addAction(action(ACTION_PAUSE, "一時停止")).addAction(action(ACTION_FINISH, "終了"))
            }
        }
        return b.build()
    }

    /** 今日の合計と、目標までの残り。 */
    private fun todayLine(t: ActiveTimer, now: Long, today: TodayInfo?): String? {
        today ?: return null
        val total = today.beforeSec + t.focusMs(now) / 1000
        val goal = hm(today.goalSec).replace(" 0m", "")
        return if (today.goalSec <= 0) "今日の合計 ${hm(total)}"
        else if (total >= today.goalSec) "今日の合計 ${hm(total)} · 目標 $goal を達成"
        else "今日の合計 ${hm(total)} · 目標 $goal まで あと ${hm(today.goalSec - total)}"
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
        val title = if (toBreak) "${upcomingBreakMinutes(t)}分 休憩しましょう" else "${t.plan.focusMinutes}分 集中しましょう"
        val text = when {
            toBreak && set > t.plan.sets -> "おつかれさまです。これで 1巡 終わりです"
            toBreak -> "おつかれさまです。次は $set / ${t.plan.sets} セット目です"
            else -> "$set / ${t.plan.sets} セット目を始めましょう"
        }
        val b = base(CH_ALERT).setAutoCancel(true).setOnlyAlertOnce(false)
            .setSubText(if (toBreak) "集中おわり" else "休憩おわり")
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        var defaults = 0
        if (sound) defaults = defaults or Notification.DEFAULT_SOUND
        if (vibrate) defaults = defaults or Notification.DEFAULT_VIBRATE
        b.setDefaults(defaults)
        if (t.awaitingNext) {
            b.addAction(action(ACTION_NEXT, if (toBreak) "休憩を始める" else "集中を始める"))
                .addAction(action(ACTION_FINISH, "終了"))
        }
        nm.notify(ID_ALERT, b.build())
    }

    /** 止め忘れの確認（1回だけ）。 */
    fun overrun(hours: Int, subjectId: String? = null) {
        val subject = subjectId?.let(subjectName)?.takeIf { it.isNotBlank() && it != "未分類" }
        val text = (if (subject != null) "まだ${subject}を勉強していますか？" else "まだ勉強していますか？") + "終わっていたら、終えた時刻を直せます"
        val n = base(CH_ALERT).setAutoCancel(true)
            .setSubText("確認")
            .setContentTitle("${hours}時間たちました")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .addAction(action(ACTION_KEEP, "続ける"))
            .addAction(action(ACTION_FINISH, "ここで終える"))
            .addAction(
                NotificationCompat.Action.Builder(
                    0, "時刻を直す",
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
        val text = if (daily) "${hm(c.totalSec)}。轍は今日で ${c.streak}日 続いています" else "今週 ${hm(c.weekTotalSec)}。轍は今日で ${c.streak}日 続いています"
        val n = base(CH_ALERT).setAutoCancel(true)
            .setSubText("おめでとう")
            .setContentTitle(if (daily) "今日の目標を達成しました" else "今週の目標を達成しました")
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .addAction(NotificationCompat.Action.Builder(0, "画像で共有", openApp()).build())
            .addAction(
                NotificationCompat.Action.Builder(
                    0, "閉じる",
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
