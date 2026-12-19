package me.m4sak1.wadachi.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import dagger.hilt.android.AndroidEntryPoint
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.MainActivity
import me.m4sak1.wadachi.R
import me.m4sak1.wadachi.data.db.ReminderDao
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.domain.Stats
import me.m4sak1.wadachi.domain.StudyDays

/** リマインダーの時刻になったとき、と、再起動のあとに予約し直すとき。 */
@AndroidEntryPoint
class ReminderReceiver : BroadcastReceiver() {
    @Inject lateinit var dao: ReminderDao
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var sessions: SessionRepository
    @Inject lateinit var goals: GoalRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var clock: Clock

    companion object {
        const val ACTION_FIRE = "me.m4sak1.wadachi.REMINDER_FIRE"
        const val EXTRA_ID = "reminder_id"
        const val EXTRA_OPEN_START = "open_start"
        const val CHANNEL = "reminder"
        const val NOTIF_ID = 2001
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (intent.action == ACTION_FIRE) fire(context, intent.getStringExtra(EXTRA_ID))
                else scheduler.rescheduleAll() // 再起動・時刻や時間帯の変更のあと
            } finally { pending.finish() }
        }
    }

    private suspend fun fire(context: Context, id: String?) {
        val r = dao.getAll().firstOrNull { it.id == id } ?: return
        scheduler.schedule(r) // 次の回を予約する
        if (!r.enabled) return
        val s = settings.settings.first()
        val g = goals.goals.first()
        val zone = clock.zone
        val today = StudyDays.dayOf(Instant.ofEpochMilli(clock.millis()), zone, s.dayStartMinute)
        val total = Stats.dailyTotals(sessions.all.first(), zone, s.dayStartMinute)[today] ?: 0L
        // 目標に届いた日は通知しない（目標の設定で変えられる）
        if (s.muteRemindersWhenGoalMet && Stats.isGoalMet(total, g.dailyMinutes)) return

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.reminders), NotificationManager.IMPORTANCE_DEFAULT))
        fun hm(sec: Long) = if (sec >= 3600) "${sec / 3600}h ${sec % 3600 / 60}m" else "${sec / 60}m"
        val left = (g.dailyMinutes * 60L - total).coerceAtLeast(0)
        val start = PendingIntent.getActivity(
            context, 1, Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN_START, true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val later = PendingIntent.getBroadcast(
            context, 2, Intent(context, DismissReceiver::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_wadachi).setColor(0xFFA8330F.toInt())
            .setContentTitle(context.getString(R.string.rem_title))
            .setContentText(context.getString(R.string.rem_body, hm(total), hm(g.dailyMinutes * 60L), hm(left)))
            .setContentIntent(start).setAutoCancel(true)
            .addAction(0, context.getString(R.string.start_short), start).addAction(0, context.getString(R.string.later), later)
            .build()
        nm.notify(NOTIF_ID, n)
    }
}

/** 通知の「あとで」と、目標達成の通知の「閉じる」。通知を消すだけ。 */
class DismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = if (intent.action == me.m4sak1.wadachi.service.TimerNotifier.ACTION_GOAL_CLOSE) me.m4sak1.wadachi.service.TimerNotifier.ID_GOAL else ReminderReceiver.NOTIF_ID
        context.getSystemService(NotificationManager::class.java).cancel(id)
    }
}

/** 再起動、アプリの更新、時刻や時間帯の変更のあとに、リマインダーを予約し直す。 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var scheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try { scheduler.rescheduleAll() } finally { pending.finish() }
        }
    }
}
