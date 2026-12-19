package me.m4sak1.wadachi.screenshot

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.service.Celebration
import me.m4sak1.wadachi.service.GoalKind
import me.m4sak1.wadachi.share.ShareImage
import me.m4sak1.wadachi.share.ShareShape
import me.m4sak1.wadachi.ui.celebrate.CelebrationScreen
import me.m4sak1.wadachi.ui.celebrate.ShareSheetContent
import me.m4sak1.wadachi.ui.log.EditSheet
import me.m4sak1.wadachi.ui.theme.WadachiTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 見た目を PNG に描き出す（docs/screenshots.md）。合否は見ない。CI が build/outputs/screenshots を
 * 「screenshots」として保存するので、それを開いて目で確かめる。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class, qualifiers = "ja-w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    private val out = File("build/outputs/screenshots").apply { mkdirs() }

    @get:Rule val rule = createComposeRule()
    private var content by mutableStateOf<@Composable () -> Unit>({})
    private var started = false

    /** 描いてから撮る。終わらない動き（お祝いの回転など）は、テストの仕組みが止めてくれる。 */
    private fun shot(name: String, ui: @Composable () -> Unit) {
        if (!started) {
            rule.setContent { content() }
            started = true
        }
        content = ui
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("${out.path}/$name.png")
    }

    private fun celebration(totalSec: Long, goal: Int, kind: GoalKind = GoalKind.DAILY, replay: Boolean = false) = Celebration(
        kind = kind, date = LocalDate.of(2026, 12, 20), totalSec = totalSec, goalMinutes = goal, streak = 2,
        weekLevels = listOf(0, 0, 0, 0, 3, 0, 4), todayIndex = 6, weekStart = DayOfWeek.MONDAY,
        sessionsToday = 3, weekTotalSec = 5 * 3600L + 20 * 60, replay = replay,
    )

    private val cases = mapOf(
        "3h" to celebration(3 * 3600L, 180),
        "12h45m" to celebration(12 * 3600L + 45 * 60, 600),
        "weekly" to celebration(25 * 3600L + 5 * 60, 1200, GoalKind.WEEKLY),
    )

    private fun save(name: String, bmp: Bitmap) {
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun shareImages() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        cases.forEach { (name, c) ->
            ShareShape.entries.forEach { s -> save("share-${s.name.lowercase()}-$name", ShareImage.render(ctx, c, s)) }
        }
    }

    @Test
    fun celebrationScreen() {
        cases.forEach { (name, c) ->
            shot("celebration-$name") { WadachiTheme(darkTheme = false) { CelebrationScreen(c, {}, {}) } }
        }
        shot("celebration-replay-dark") {
            WadachiTheme(darkTheme = true) { CelebrationScreen(celebration(3 * 3600L + 5 * 60, 180, replay = true), {}, {}) }
        }
    }

    @Test
    fun shareSheet() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val c = cases.getValue("3h")
        val images = ShareShape.entries.associateWith { ShareImage.render(ctx, c, it) }
        ShareShape.entries.forEach { s ->
            shot("sheet-${s.name.lowercase()}") {
                WadachiTheme(darkTheme = false) {
                    Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) { ShareSheetContent(c, s, {}, images) }
                }
            }
        }
    }

    @Test
    fun addRecord() {
        val subjects = listOf(
            SubjectEntity("a", "数学", "terracotta", 0, createdAt = 0, updatedAt = 0),
            SubjectEntity("b", "英語", "olive", 1, createdAt = 0, updatedAt = 0),
        )
        shot("add-record") {
            WadachiTheme(darkTheme = false) {
                Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                    EditSheet(null, subjects, LocalDate.of(2026, 12, 19), {}, { _, _, _, _, _ -> }, inline = true)
                }
            }
        }
    }

    /** 言語ごとの見た目（英語・簡体字・繁体字）。日本語は上のテストで撮る。 */
    private fun localized(tag: String) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val c = cases.getValue("3h")
        val images = ShareShape.entries.associateWith { ShareImage.render(ctx, c, it) }
        images.forEach { (s, b) -> save("$tag-share-${s.name.lowercase()}", b) }
        shot("$tag-celebration") { WadachiTheme(darkTheme = false) { CelebrationScreen(c, {}, {}) } }
        shot("$tag-sheet-post") {
            WadachiTheme(darkTheme = false) {
                Box(Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow)) { ShareSheetContent(c, ShareShape.POST, {}, images) }
            }
        }
        stages.forEach { (n, wh) -> shot("$tag-onb-start-$n") { onbStart(wh.first, wh.second) } }
        shot("$tag-pomo-toggle") { pomoToggle() }
        dayShots(tag)
        shot("$tag-language") {
            WadachiTheme(darkTheme = false) {
                Box(Modifier.background(MaterialTheme.colorScheme.background)) { me.m4sak1.wadachi.i18n.LanguageList(tag, {}) }
            }
        }
    }

    /** 計測を始めるシートの、集中・休憩・長い休憩のボタン（2段で分が切れないか）。 */
    @androidx.compose.runtime.Composable
    private fun pomoToggle() = WadachiTheme(darkTheme = false) {
        Box(Modifier.size(411.dp, 100.dp).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp)) {
            val labels = listOf(me.m4sak1.wadachi.R.string.pomo_focus, me.m4sak1.wadachi.R.string.pomo_break, me.m4sak1.wadachi.R.string.pomo_long)
            me.m4sak1.wadachi.ui.common.ConnectedToggleGroup(
                labels.map { it to androidx.compose.ui.res.stringResource(it) }, labels[0], height = 60.dp,
                secondary = mapOf(labels[0] to "25m", labels[1] to "5m", labels[2] to "15m"),
            ) {}
        }
    }

    @androidx.compose.runtime.Composable
    private fun onbStart(w: androidx.compose.ui.unit.Dp, h: androidx.compose.ui.unit.Dp) = WadachiTheme(darkTheme = false) {
        // 使い方の枠は端末と言語で大きさが変わる。いくつかの枠の大きさで、はみ出さないか見る
        Box(Modifier.background(MaterialTheme.colorScheme.background).padding(8.dp)) {
            Box(Modifier.size(w, h).clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainer)) {
                me.m4sak1.wadachi.ui.onboarding.StartDemo()
            }
        }
    }

    /** 小さい端末・ふつう・大きい端末の枠。 */
    private val stages = listOf("s" to (280.dp to 330.dp), "m" to (328.dp to 420.dp), "l" to (379.dp to 520.dp))

    /** 起動画面（轍が敷かれている途中と、落ち着いたところ）。 */
    @Test
    fun splash() {
        listOf("mid" to 0.36f, "end" to 0.58f).forEach { (n, t) ->
            shot("splash-$n") { WadachiTheme(darkTheme = false) { me.m4sak1.wadachi.ui.splash.SplashContent({ t }) } }
        }
    }

    @Test
    fun onboardingAndLogos() {
        stages.forEach { (n, wh) -> shot("ja-onb-start-$n") { onbStart(wh.first, wh.second) } }
        shot("ja-pomo-toggle") { pomoToggle() }
        // GitHub のロゴ（明るいテーマは黒、暗いテーマは白）
        listOf(false, true).forEach { dark ->
            shot("github-${if (dark) "dark" else "light"}") {
                WadachiTheme(darkTheme = dark) {
                    Box(Modifier.size(120.dp).background(MaterialTheme.colorScheme.surfaceContainerLow), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Box(Modifier.size(64.dp).background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            androidx.compose.material3.Icon(
                                androidx.compose.ui.res.painterResource(me.m4sak1.wadachi.R.drawable.ic_github_mark), null, Modifier.size(40.dp),
                                tint = if (dark) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black,
                            )
                        }
                    }
                }
            }
        }
    }


    /** その日の記録の見本（朝から夜まで、短い記録が続くところも入れる）。時刻は UTC で作る。 */
    private fun dayReport(): me.m4sak1.wadachi.ui.log.DayReport {
        val zone = java.time.ZoneId.of("UTC")
        val d = LocalDate.of(2026, 12, 19)
        val subs = listOf(
            SubjectEntity("a", "数学", "terracotta", 0, createdAt = 0, updatedAt = 0),
            SubjectEntity("b", "英語", "olive", 1, createdAt = 0, updatedAt = 0),
            SubjectEntity("c", "デジタル回路", "indigo", 2, createdAt = 0, updatedAt = 0),
            SubjectEntity("d", "物理", "teal", 3, createdAt = 0, updatedAt = 0),
        ).associateBy { it.id }
        fun at(h: Int, m: Int) = d.atTime(h, m).atZone(zone).toInstant().toEpochMilli()
        var n = 0
        fun s(sub: String?, h0: Int, m0: Int, h1: Int, m1: Int, src: me.m4sak1.wadachi.data.db.SessionSource = me.m4sak1.wadachi.data.db.SessionSource.STOPWATCH) =
            me.m4sak1.wadachi.data.db.SessionEntity("s${n++}", sub, at(h0, m0), at(h1, m1), (at(h1, m1) - at(h0, m0)) / 1000, src, createdAt = 0, updatedAt = 0)
        val rows = listOf(
            s("a", 7, 10, 8, 0),
            s("b", 9, 30, 11, 5, me.m4sak1.wadachi.data.db.SessionSource.POMODORO),
            s("c", 13, 0, 13, 20),
            s(null, 13, 25, 13, 40),
            s("d", 13, 45, 14, 30),
            s("a", 19, 0, 21, 15),
            s("b", 22, 0, 22, 40),
        )
        return me.m4sak1.wadachi.ui.log.DayReport.of(d, rows, subs, 300, zone)
    }

    private fun dayShots(tag: String) {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val r = dayReport()
        ShareShape.entries.forEach { save("$tag-day-${it.name.lowercase()}", me.m4sak1.wadachi.share.DayShareImage.render(ctx, r, it)) }
        shot("$tag-day-screen") {
            WadachiTheme(darkTheme = false) {
                androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
                    me.m4sak1.wadachi.ui.log.DayScreen(r, LocalDate.of(2026, 12, 20), {}, {}, {}, Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }

    // 1日のタイムラインが全部入るよう、縦に長い画面で撮る
    @Test @Config(qualifiers = "+h1900dp")
    fun day() {
        dayShots("ja")
        shot("ja-day-screen-dark") {
            WadachiTheme(darkTheme = true) {
                androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.background) {
                    me.m4sak1.wadachi.ui.log.DayScreen(dayReport(), LocalDate.of(2026, 12, 20), {}, {}, {}, Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }

    @Test @Config(qualifiers = "+en") fun english() = localized("en")
    @Test @Config(qualifiers = "+zh-rCN") fun simplifiedChinese() = localized("zh-Hans")
    @Test @Config(qualifiers = "+zh-rTW") fun traditionalChinese() = localized("zh-Hant")
}
