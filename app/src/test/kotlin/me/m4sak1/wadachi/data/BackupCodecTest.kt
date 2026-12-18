package me.m4sak1.wadachi.data

import java.time.ZoneId
import me.m4sak1.wadachi.data.backup.BackupCodec
import me.m4sak1.wadachi.data.backup.BackupData
import me.m4sak1.wadachi.data.backup.BackupFormatException
import me.m4sak1.wadachi.data.db.GoalEntity
import me.m4sak1.wadachi.data.db.GoalPeriod
import me.m4sak1.wadachi.data.db.ReminderEntity
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SessionSource
import me.m4sak1.wadachi.data.db.SubjectEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val subject = SubjectEntity("s1", "数学", "indigo", 0, false, 1, 2)
    private val data = BackupData(
        listOf(subject),
        listOf(
            SessionEntity("a", "s1", 1_000, 61_000, 60, SessionSource.POMODORO, "メモ, \"引用\"\n改行", 1, 2, null),
            SessionEntity("b", null, 2_000, 3_000, 1, SessionSource.MANUAL, null, 1, 2, 9),
        ),
        listOf(GoalEntity(GoalPeriod.DAILY, 180)),
        listOf(ReminderEntity("r", 1200, 127, true)),
    )

    @Test fun roundTrip() {
        assertEquals(data, BackupCodec.decode(BackupCodec.encode(data, 5)))
    }

    @Test fun unknownSubjectBecomesNull() {
        val broken = data.copy(subjects = emptyList())
        val back = BackupCodec.decode(BackupCodec.encode(broken, 5))
        assertNull(back.sessions[0].subjectId)
    }

    @Test fun rejectsOtherFiles() {
        listOf("{}", "not json", "{\"format\":\"wadachi-backup\",\"version\":99}").forEach {
            try { BackupCodec.decode(it); throw AssertionError("読めてはいけない: $it") } catch (_: BackupFormatException) {}
        }
    }

    @Test fun csvSkipsDeletedAndEscapes() {
        val csv = BackupCodec.csv(data.subjects, data.sessions, ZoneId.of("UTC"))
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("数学,ポモドーロ,\"メモ, \"\"引用\"\"\n改行\""))
        assertEquals(3, csv.trimEnd().lines().size) // 見出し + 記録1件（メモの改行で2行）
    }
}
