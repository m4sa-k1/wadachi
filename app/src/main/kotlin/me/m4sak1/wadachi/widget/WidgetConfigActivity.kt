package me.m4sak1.wadachi.widget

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
                    Config(c, ::change) {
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
private fun Config(c: WidgetConfig, onChange: (WidgetConfig) -> Unit, onDone: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconButton(onDone) { Icon(Icons.Rounded.Close, "閉じる") }
                Column {
                    Text("ウィジェットの設定", style = MaterialTheme.typography.headlineSmall)
                    Text("WIDGET", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("表示する内容")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SwitchRow(groupShape(0, 4), Icons.Rounded.Flag, "目標の達成度", "波線と、目標までの残り", c.showGoal) { onChange(c.copy(showGoal = it)) }
                    SwitchRow(groupShape(1, 4), Icons.Rounded.LocalFireDepartment, "連続記録", "連続した日数", c.showStreak) { onChange(c.copy(showStreak = it)) }
                    SwitchRow(groupShape(2, 4), Icons.Rounded.PlayArrow, "科目のボタン", "中と大。押すとすぐ計測を始める", c.showButtons) { onChange(c.copy(showButtons = it)) }
                    SwitchRow(groupShape(3, 4), Icons.Rounded.GridView, "轍ヒートマップ", "大のみ。直近5週間", c.showHeatmap) { onChange(c.copy(showHeatmap = it)) }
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
