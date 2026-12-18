package me.m4sak1.wadachi.data.repo

import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import me.m4sak1.wadachi.data.db.SessionDao
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SessionSource

@Singleton
class SessionRepository @Inject constructor(
    private val dao: SessionDao,
    private val clock: Clock,
) {
    val all: Flow<List<SessionEntity>> = dao.observeAll()

    fun overlapping(fromMillis: Long, toMillis: Long): Flow<List<SessionEntity>> =
        dao.observeOverlapping(fromMillis, toMillis)

    /** 計測の終了や手動入力で、記録を1件足す。 */
    suspend fun add(
        subjectId: String?,
        startedAt: Long,
        endedAt: Long,
        durationSec: Long,
        source: SessionSource,
        memo: String? = null,
        plannedSets: Int? = null,
        completedSets: Int? = null,
    ): SessionEntity {
        val now = clock.millis()
        val session = SessionEntity(
            id = UUID.randomUUID().toString(),
            subjectId = subjectId,
            startedAt = startedAt,
            endedAt = endedAt,
            durationSec = durationSec,
            source = source,
            memo = memo?.takeIf { it.isNotBlank() },
            createdAt = now,
            updatedAt = now,
            plannedSets = plannedSets,
            completedSets = completedSets,
        )
        dao.upsert(session)
        return session
    }

    suspend fun edit(
        id: String,
        subjectId: String?,
        startedAt: Long,
        endedAt: Long,
        durationSec: Long,
        memo: String?,
    ) {
        val current = dao.get(id) ?: return
        dao.update(
            current.copy(
                subjectId = subjectId,
                startedAt = startedAt,
                endedAt = endedAt,
                durationSec = durationSec,
                memo = memo?.takeIf { it.isNotBlank() },
                updatedAt = clock.millis(),
            ),
        )
    }

    /** 削除（スナックバーの「元に戻す」で取り消せる）。 */
    suspend fun delete(id: String) = dao.softDelete(id, clock.millis())

    suspend fun undoDelete(id: String) = dao.restore(id, clock.millis())
}
