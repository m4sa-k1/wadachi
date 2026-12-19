package me.m4sak1.wadachi.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.domain.StudyDays

/**
 * 日付が変わる時刻（設定の「日付が変わる時刻」）にウィジェットを描き直す。
 * アプリが閉じていても、「今日の合計」や轍が前の日のまま残らないようにする。
 */
class WidgetTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                updateAllWidgets(context)
                scheduleNextDay(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        suspend fun updateAllWidgets(context: Context) {
            runCatching {
                SmallWidget().updateAll(context)
                MediumWidget().updateAll(context)
                LargeWidget().updateAll(context)
            }
        }

        /** 次の「1日の始まり」に起こす。正確でなくてよい（数分の遅れは許す）ので、権限の要らない目覚ましを使う。 */
        suspend fun scheduleNextDay(context: Context) {
            runCatching {
                val e = context.widgetEntry()
                val s = e.settings().settings.first()
                val zone = e.clock().zone
                val now = Instant.ofEpochMilli(e.clock().millis())
                val today = StudyDays.dayOf(now, zone, s.dayStartMinute)
                val next = StudyDays.startOf(today.plusDays(1), zone, s.dayStartMinute).toEpochMilli() + 5_000
                val pi = PendingIntent.getBroadcast(
                    context, 7, Intent(context, WidgetTickReceiver::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                context.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, next, pi)
            }
        }
    }
}
