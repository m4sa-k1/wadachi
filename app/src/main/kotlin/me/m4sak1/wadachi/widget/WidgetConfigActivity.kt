package me.m4sak1.wadachi.widget

import me.m4sak1.wadachi.ui.common.Sym

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.SettingRow
import me.m4sak1.wadachi.ui.common.groupShape
import me.m4sak1.wadachi.ui.settings.Segmented
import me.m4sak1.wadachi.ui.settings.SwitchRow
import me.m4sak1.wadachi.ui.theme.WadachiTheme
import me.m4sak1.wadachi.data.settings.AppSettings
import me.m4sak1.wadachi.data.settings.DarkMode
import androidx.compose.foundation.isSystemInDarkTheme

/** ウィジェットの設定（置いたときと、長押しの「設定」から）。ウィジェットごとに別の設定を持つ。 */
@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {
    @Inject lateinit var store: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>
    @Inject lateinit var subjectRepo: me.m4sak1.wadachi.data.repo.SubjectRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        setContent {
            WadachiTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val scope = rememberCoroutineScope()
                    var cfg by remember { mutableStateOf<WidgetConfig?>(null) }
                    LaunchedEffect(Unit) { cfg = WidgetConfig.load(store, id) }
                    val c = cfg ?: return@Surface
                    fun change(n: WidgetConfig) {
                        cfg = n
                        // 変えるとすぐに反映する
                        scope.launch { WidgetConfig.save(store, id, n); refresh() }
                    }
                    val subjects by subjectRepo.active.collectAsState(initial = emptyList())
                    Config(c, subjects, ::change) {
                        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)); finish()
                    }
                }
            }
        }
    }

    private suspend fun refresh() {
        SmallWidget().updateAll(this); MediumWidget().updateAll(this); LargeWidget().updateAll(this)
    }
}

@Composable
private fun Config(c: WidgetConfig, subjects: List<me.m4sak1.wadachi.data.db.SubjectEntity>, onChange: (WidgetConfig) -> Unit, onDone: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(onDone) { Icon(Sym.Close, "閉じる") }
                Column {
                    Text("ウィジェットの設定", style = MaterialTheme.typography.headlineSmall)
                    Text("WIDGET", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                }
            }
        }
        item { Preview(c) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("表示する内容")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SwitchRow(groupShape(0, 4), Sym.Flag, "目標の達成度", "波線と、目標までの残り", c.showGoal) { onChange(c.copy(showGoal = it)) }
                    SwitchRow(groupShape(1, 4), Sym.LocalFireDepartment, "連続記録", "連続した日数", c.showStreak) { onChange(c.copy(showStreak = it)) }
                    SwitchRow(groupShape(2, 4), Sym.PlayArrow, "科目のボタン", "中と大。押すとすぐ計測を始める", c.showButtons) { onChange(c.copy(showButtons = it)) }
                    SwitchRow(groupShape(3, 4), Sym.GridView, "轍ヒートマップ", "大のみ。直近5週間", c.showHeatmap) { onChange(c.copy(showHeatmap = it)) }
                }
            }
        }
        if (c.showButtons && subjects.isNotEmpty()) item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("科目のボタン")
                Text(
                    if (c.fixedSubjects.isEmpty()) "いまは、最近使った3つを出します。決めたい科目を選ぶと固定できます（最大3つ）"
                    else "選んだ科目を出します（最大3つ）。すべて外すと、最近使った3つに戻ります",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                )
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { sub ->
                        val on = sub.id in c.fixedSubjects
                        androidx.compose.foundation.layout.Row(
                            Modifier.height(44.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (on) colors.primaryContainer else colors.surfaceContainerHigh)
                                .clickable {
                                    val next = if (on) c.fixedSubjects - sub.id else (c.fixedSubjects + sub.id).takeLast(3)
                                    onChange(c.copy(fixedSubjects = next))
                                }.padding(horizontal = 16.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            androidx.compose.foundation.layout.Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(me.m4sak1.wadachi.ui.theme.SubjectColors.color(sub.colorKey, false)))
                            Text(sub.name, style = MaterialTheme.typography.labelLarge, color = if (on) colors.onPrimaryContainer else colors.onSurface)
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GroupTitle("見た目")
                Text("背景", style = MaterialTheme.typography.titleSmall)
                Segmented(listOf(WidgetBg.APP to "アプリの色", WidgetBg.PEACH to "ピーチ", WidgetBg.DARK to "ダーク", WidgetBg.TRANSPARENT to "透明"), c.bg) { onChange(c.copy(bg = it)) }
                Text("背景の濃さ ${c.alphaPct}%", style = MaterialTheme.typography.titleSmall)
                Slider(c.alphaPct / 25f, { onChange(c.copy(alphaPct = (it.toInt() * 25).coerceIn(25, 100))) }, valueRange = 1f..4f, steps = 2)
                Text("形", style = MaterialTheme.typography.titleSmall)
                Segmented(listOf(WidgetShape.ROUND to "角丸", WidgetShape.LARGE to "丸み大", WidgetShape.COOKIE to "クッキー"), c.shape) { onChange(c.copy(shape = it)) }
                Text("文字の大きさ", style = MaterialTheme.typography.titleSmall)
                Segmented(listOf(false to "標準", true to "大きい"), c.textLarge) { onChange(c.copy(textLarge = it)) }
            }
        }
        item { Button(onDone, Modifier.fillMaxWidth()) { Text("完了") } }
    }
}

/** 設定の見た目を、すぐ確かめられる小さな見本（本物のウィジェットとは、細かい形が少し違います）。 */
@Composable
private fun Preview(c: WidgetConfig) {
    val a = c.alphaPct / 100f
    val (bg, fg, sub) = when (c.bg) {
        WidgetBg.APP -> Triple(androidx.compose.ui.graphics.Color(0xFFFBF6EE), androidx.compose.ui.graphics.Color(0xFF1F1A16), androidx.compose.ui.graphics.Color(0xFF54463D))
        WidgetBg.PEACH -> Triple(androidx.compose.ui.graphics.Color(0xFFFFDBCF), androidx.compose.ui.graphics.Color(0xFF3B0900), androidx.compose.ui.graphics.Color(0xFF5C2A17))
        WidgetBg.DARK -> Triple(androidx.compose.ui.graphics.Color(0xFF1A1310), androidx.compose.ui.graphics.Color(0xFFEFE0D7), androidx.compose.ui.graphics.Color(0xFFD8C2B7))
        WidgetBg.TRANSPARENT -> Triple(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.3f), androidx.compose.ui.graphics.Color.White, androidx.compose.ui.graphics.Color(0xFFE0E0E0))
    }
    val radius = when (c.shape) { WidgetShape.ROUND -> 24.dp; WidgetShape.LARGE -> 36.dp; WidgetShape.COOKIE -> 28.dp }
    val big = if (c.textLarge) 1.2f else 1f
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).background(androidx.compose.ui.graphics.Color(0xFFB8A99E)).padding(16.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(radius)).background(bg.copy(alpha = if (c.bg == WidgetBg.TRANSPARENT) bg.alpha else a)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("今日", style = MaterialTheme.typography.labelMedium, color = sub)
            Text("1h 20m", style = MaterialTheme.typography.headlineMedium.copy(fontSize = (28 * big).sp), color = fg)
            if (c.showGoal) Text("目標 3h まで、あと 1h 40m", style = MaterialTheme.typography.bodySmall.copy(fontSize = (12 * big).sp), color = sub)
            if (c.showStreak) Text("連続 12日", style = MaterialTheme.typography.bodySmall.copy(fontSize = (12 * big).sp), color = sub)
            if (c.showButtons) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("数学", "英語", "物理").forEach { Text(it, style = MaterialTheme.typography.labelMedium, color = fg, modifier = Modifier.clip(androidx.compose.foundation.shape.CircleShape).background(sub.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 5.dp)) }
            }
            if (c.showHeatmap) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(0.2f, 0.5f, 0.8f, 0.4f, 1f, 0.6f, 0.3f).forEach { androidx.compose.foundation.layout.Box(Modifier.size(14.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).background(androidx.compose.ui.graphics.Color(0xFFA8330F).copy(alpha = it))) }
            }
        }
    }
}
