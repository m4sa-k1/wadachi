package me.m4sak1.wadachi.ui.subjects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.data.repo.SessionRepository
import me.m4sak1.wadachi.data.repo.SubjectRepository

data class SubjectRow(val subject: SubjectEntity, val monthSec: Long, val totalSec: Long)

data class SubjectsState(
    val active: List<SubjectRow> = emptyList(),
    val archived: List<SubjectRow> = emptyList(),
)

@HiltViewModel
class SubjectsViewModel @Inject constructor(
    private val subjects: SubjectRepository,
    sessions: SessionRepository,
    private val clock: Clock,
) : ViewModel() {

    val state: StateFlow<SubjectsState> = combine(subjects.active, subjects.archived, sessions.all) { a, ar, all ->
        val month = YearMonth.now(clock)
        val total = HashMap<String, Long>()
        val thisMonth = HashMap<String, Long>()
        for (s in all) {
            val id = s.subjectId ?: continue
            total[id] = (total[id] ?: 0L) + s.durationSec
            if (YearMonth.from(Instant.ofEpochMilli(s.startedAt).atZone(clock.zone)) == month) {
                thisMonth[id] = (thisMonth[id] ?: 0L) + s.durationSec
            }
        }
        fun row(s: SubjectEntity) = SubjectRow(s, thisMonth[s.id] ?: 0L, total[s.id] ?: 0L)
        SubjectsState(a.map(::row), ar.map(::row))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SubjectsState())

    fun add(name: String, colorKey: String) { viewModelScope.launch { subjects.add(name, colorKey) } }
    fun edit(id: String, name: String, colorKey: String) { viewModelScope.launch { subjects.edit(id, name, colorKey) } }
    fun archive(id: String, archived: Boolean) { viewModelScope.launch { subjects.setArchived(id, archived) } }
    fun delete(id: String) { viewModelScope.launch { subjects.delete(id) } }

    /** ドラッグで並べ替えたあとの順を保存する。 */
    fun reorder(ids: List<String>) { viewModelScope.launch { subjects.reorder(ids) } }

    /** 1つ上・下へ動かす（読み上げ操作用）。 */
    fun move(id: String, delta: Int) {
        val list = state.value.active.map { it.subject.id }.toMutableList()
        val i = list.indexOf(id)
        val j = i + delta
        if (i < 0 || j !in list.indices) return
        list.add(j, list.removeAt(i))
        viewModelScope.launch { subjects.reorder(list) }
    }
}
