package me.m4sak1.wadachi.data.backup

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.m4sak1.wadachi.data.db.BackupDao
import me.m4sak1.wadachi.reminder.ReminderScheduler

/** 書き出しと読み込み。読み込みは、同じ ID の記録を上書きし、ほかの記録は消さない。 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: BackupDao,
    private val scheduler: ReminderScheduler,
    private val clock: Clock,
) {
    private suspend fun load() = BackupData(dao.allSubjects(), dao.allSessions(), dao.allGoals(), dao.allReminders())

    private suspend fun write(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("開けませんでした")
        out.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
    }

    suspend fun exportJson(uri: Uri) = write(uri, BackupCodec.encode(load(), clock.millis()))

    suspend fun exportCsv(uri: Uri) {
        val d = load()
        write(uri, BackupCodec.csv(d.subjects, d.sessions, clock.zone))
    }

    /** 戻り値は読み込んだ記録の数（削除済みを除く）。 */
    suspend fun importJson(uri: Uri): Int {
        val text = withContext(Dispatchers.IO) {
            val input = context.contentResolver.openInputStream(uri) ?: error("開けませんでした")
            input.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        val data = BackupCodec.decode(text)
        dao.restoreAll(data.subjects, data.sessions, data.goals, data.reminders)
        scheduler.rescheduleAll()
        return data.sessions.count { it.deletedAt == null }
    }
}
