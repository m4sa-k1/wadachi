package me.m4sak1.wadachi.data.backup

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import me.m4sak1.wadachi.data.db.GoalEntity
import me.m4sak1.wadachi.data.db.GoalPeriod
import me.m4sak1.wadachi.data.db.ReminderEntity
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SessionSource
import me.m4sak1.wadachi.data.db.SubjectEntity
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** 書き出しと読み込みに使う、全データのまとまり。 */
data class BackupData(
    val subjects: List<SubjectEntity>,
    val sessions: List<SessionEntity>,
    val goals: List<GoalEntity>,
    val reminders: List<ReminderEntity>,
)

class BackupFormatException(val reason: Reason, message: String) : Exception(message) {
    enum class Reason { NOT_WADACHI, TOO_NEW, UNREADABLE }
}

/** JSON と CSV への変換（docs/spec.md §3 F9）。Android に依存しないので、単体テストできる。 */
object BackupCodec {
    const val FORMAT = "wadachi-backup"
    const val VERSION = 1

    fun encode(data: BackupData, exportedAt: Long): String = JSONObject().apply {
        put("format", FORMAT)
        put("version", VERSION)
        put("exportedAt", exportedAt)
        put("subjects", JSONArray().also { a ->
            data.subjects.forEach { s ->
                a.put(JSONObject().put("id", s.id).put("name", s.name).put("colorKey", s.colorKey)
                    .put("sortOrder", s.sortOrder).put("archived", s.archived)
                    .put("createdAt", s.createdAt).put("updatedAt", s.updatedAt))
            }
        })
        put("sessions", JSONArray().also { a ->
            data.sessions.forEach { s ->
                a.put(JSONObject().put("id", s.id).put("subjectId", s.subjectId ?: JSONObject.NULL)
                    .put("startedAt", s.startedAt).put("endedAt", s.endedAt).put("durationSec", s.durationSec)
                    .put("source", s.source.name).put("memo", s.memo ?: JSONObject.NULL)
                    .put("createdAt", s.createdAt).put("updatedAt", s.updatedAt)
                    .put("deletedAt", s.deletedAt ?: JSONObject.NULL)
                    .put("plannedSets", s.plannedSets ?: JSONObject.NULL).put("completedSets", s.completedSets ?: JSONObject.NULL))
            }
        })
        put("goals", JSONArray().also { a ->
            data.goals.forEach { g -> a.put(JSONObject().put("period", g.period.name).put("targetMinutes", g.targetMinutes)) }
        })
        put("reminders", JSONArray().also { a ->
            data.reminders.forEach { r ->
                a.put(JSONObject().put("id", r.id).put("minuteOfDay", r.minuteOfDay)
                    .put("daysOfWeek", r.daysOfWeek).put("enabled", r.enabled))
            }
        })
    }.toString(2)

    fun decode(text: String): BackupData {
        try {
            val root = JSONObject(text)
            if (root.optString("format") != FORMAT) throw BackupFormatException(BackupFormatException.Reason.NOT_WADACHI, "not a wadachi backup")
            if (root.optInt("version", 0) !in 1..VERSION) throw BackupFormatException(BackupFormatException.Reason.TOO_NEW, "backup from a newer version")
            fun JSONObject.str(key: String): String? = if (isNull(key)) null else getString(key)
            fun JSONObject.lng(key: String): Long? = if (isNull(key)) null else getLong(key)
            val subjects = root.getJSONArray("subjects").objects().map {
                SubjectEntity(it.getString("id"), it.getString("name"), it.getString("colorKey"), it.getInt("sortOrder"),
                    it.optBoolean("archived", false), it.getLong("createdAt"), it.getLong("updatedAt"))
            }
            val ids = subjects.map { it.id }.toSet()
            val sessions = root.getJSONArray("sessions").objects().map {
                val subjectId = it.str("subjectId")
                SessionEntity(it.getString("id"), subjectId?.takeIf { id -> id in ids },
                    it.getLong("startedAt"), it.getLong("endedAt"), it.getLong("durationSec"),
                    SessionSource.valueOf(it.getString("source")), it.str("memo"),
                    it.getLong("createdAt"), it.getLong("updatedAt"), it.lng("deletedAt"),
                    it.lng("plannedSets")?.toInt(), it.lng("completedSets")?.toInt())
            }
            val goals = root.getJSONArray("goals").objects().map {
                GoalEntity(GoalPeriod.valueOf(it.getString("period")), it.getInt("targetMinutes"))
            }
            val reminders = root.getJSONArray("reminders").objects().map {
                ReminderEntity(it.getString("id"), it.getInt("minuteOfDay"), it.getInt("daysOfWeek"), it.optBoolean("enabled", true))
            }
            return BackupData(subjects, sessions, goals, reminders)
        } catch (e: BackupFormatException) {
            throw e
        } catch (e: JSONException) {
            throw BackupFormatException(BackupFormatException.Reason.UNREADABLE, "unreadable")
        } catch (e: IllegalArgumentException) {
            throw BackupFormatException(BackupFormatException.Reason.UNREADABLE, "unreadable")
        }
    }

    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }

    private val csvTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /** 記録の一覧。削除した記録は含めない。表計算ソフトで開けるよう、先頭に BOM を付ける。 */
    fun csv(subjects: List<SubjectEntity>, sessions: List<SessionEntity>, zone: ZoneId): String {
        val names = subjects.associate { it.id to it.name }
        fun cell(v: String) = if (v.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + v.replace("\"", "\"\"") + "\"" else v
        fun time(ms: Long) = csvTime.format(Instant.ofEpochMilli(ms).atZone(zone))
        val sb = StringBuilder("\uFEFF")
        sb.append("開始,終了,勉強した秒数,勉強した分,科目,計測の方法,メモ\r\n")
        sessions.filter { it.deletedAt == null }.sortedBy { it.startedAt }.forEach { s ->
            val source = when (s.source) { SessionSource.STOPWATCH -> "ストップウォッチ"; SessionSource.POMODORO -> "ポモドーロ"; SessionSource.MANUAL -> "手入力" }
            sb.append(listOf(time(s.startedAt), time(s.endedAt), s.durationSec.toString(), (s.durationSec / 60).toString(),
                s.subjectId?.let { names[it] } ?: "未分類", source, s.memo.orEmpty()).joinToString(",") { cell(it) })
            sb.append("\r\n")
        }
        return sb.toString()
    }
}
