package me.m4sak1.wadachi.data.repo

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import me.m4sak1.wadachi.data.db.ReminderDao
import me.m4sak1.wadachi.data.db.ReminderEntity
import me.m4sak1.wadachi.domain.ReminderTime
import me.m4sak1.wadachi.reminder.ReminderScheduler

@Singleton
class ReminderRepository @Inject constructor(
    private val dao: ReminderDao,
    private val scheduler: ReminderScheduler,
) {
    val all: Flow<List<ReminderEntity>> = dao.observeAll()

    suspend fun add(minuteOfDay: Int, days: Int = ReminderTime.WEEKDAYS) = save(ReminderEntity(UUID.randomUUID().toString(), minuteOfDay, days, true))

    suspend fun save(r: ReminderEntity) { dao.upsert(r); scheduler.schedule(r) }

    suspend fun delete(id: String) { dao.delete(id); scheduler.cancel(id) }
}
