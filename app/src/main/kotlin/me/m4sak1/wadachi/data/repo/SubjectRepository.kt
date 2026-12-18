package me.m4sak1.wadachi.data.repo

import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import me.m4sak1.wadachi.data.db.SubjectDao
import me.m4sak1.wadachi.data.db.SubjectEntity

@Singleton
class SubjectRepository @Inject constructor(
    private val dao: SubjectDao,
    private val clock: Clock,
) {
    val active: Flow<List<SubjectEntity>> = dao.observeActive()
    val archived: Flow<List<SubjectEntity>> = dao.observeArchived()

    suspend fun add(name: String, colorKey: String): SubjectEntity {
        val now = clock.millis()
        val subject = SubjectEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            colorKey = colorKey,
            sortOrder = dao.maxSortOrder() + 1,
            createdAt = now,
            updatedAt = now,
        )
        dao.upsert(subject)
        return subject
    }

    suspend fun edit(id: String, name: String, colorKey: String) {
        val current = dao.get(id) ?: return
        dao.upsert(current.copy(name = name.trim(), colorKey = colorKey, updatedAt = clock.millis()))
    }

    /** アーカイブ（過去の記録は残り、選択肢からは外れる）と、その取り消し。 */
    suspend fun setArchived(id: String, archived: Boolean) {
        val current = dao.get(id) ?: return
        dao.upsert(current.copy(archived = archived, updatedAt = clock.millis()))
    }

    /** 削除。記録は消えず、未分類になる。 */
    suspend fun delete(id: String) = dao.delete(id)

    /** 並べ替え。[orderedIds] の順に sortOrder を振り直す。 */
    suspend fun reorder(orderedIds: List<String>) {
        val now = clock.millis()
        val updated = orderedIds.mapIndexedNotNull { index, id ->
            dao.get(id)?.copy(sortOrder = index, updatedAt = now)
        }
        dao.upsertAll(updated)
    }
}
