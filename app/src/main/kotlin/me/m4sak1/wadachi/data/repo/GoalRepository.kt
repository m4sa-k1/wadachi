package me.m4sak1.wadachi.data.repo

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import me.m4sak1.wadachi.data.db.GoalDao
import me.m4sak1.wadachi.data.db.GoalEntity
import me.m4sak1.wadachi.data.db.GoalPeriod

/** 目標（分）。既定は1日3時間、1週間20時間。 */
data class Goals(val dailyMinutes: Int = 180, val weeklyMinutes: Int = 1200)

@Singleton
class GoalRepository @Inject constructor(private val dao: GoalDao) {
    val goals: Flow<Goals> = dao.observeAll().map { list ->
        val d = Goals()
        Goals(
            dailyMinutes = list.firstOrNull { it.period == GoalPeriod.DAILY }?.targetMinutes ?: d.dailyMinutes,
            weeklyMinutes = list.firstOrNull { it.period == GoalPeriod.WEEKLY }?.targetMinutes ?: d.weeklyMinutes,
        )
    }

    suspend fun setDaily(minutes: Int) = dao.upsert(GoalEntity(GoalPeriod.DAILY, minutes))
    suspend fun setWeekly(minutes: Int) = dao.upsert(GoalEntity(GoalPeriod.WEEKLY, minutes))
}
