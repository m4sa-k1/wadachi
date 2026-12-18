package me.m4sak1.wadachi.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import me.m4sak1.wadachi.data.db.ReminderDao
import me.m4sak1.wadachi.data.db.ReminderEntity
import me.m4sak1.wadachi.domain.ReminderTime

/** 指定した時刻ちょうどに通知するため、AlarmManager に予約する（USE_EXACT_ALARM）。 */
@Singleton
class ReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: ReminderDao,
    private val clock: Clock,
) {
    private val am = context.getSystemService(AlarmManager::class.java)

    private fun pending(id: String): PendingIntent = PendingIntent.getBroadcast(
        context, id.hashCode(),
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION_FIRE).putExtra(ReminderReceiver.EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun schedule(r: ReminderEntity) {
        val pi = pending(r.id)
        am.cancel(pi)
        if (!r.enabled) return
        val next = ReminderTime.next(r.minuteOfDay, r.daysOfWeek, clock.instant(), clock.zone) ?: return
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), pi)
    }

    fun cancel(id: String) = am.cancel(pending(id))

    /** 起動時や、時刻の変更のあとに、すべて予約し直す。 */
    suspend fun rescheduleAll() = dao.getAll().forEach(::schedule)
}
