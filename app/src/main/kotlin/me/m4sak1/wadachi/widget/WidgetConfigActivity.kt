package me.m4sak1.wadachi.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.SettingRow
import me.m4sak1.wadachi.ui.common.Sym
import me.m4sak1.wadachi.ui.common.groupShape
import me.m4sak1.wadachi.ui.settings.Segmented
import me.m4sak1.wadachi.ui.settings.SwitchRow
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

/**
 * ウィジェットの設定（置いたときと、長押しの「設定」から）。ウィジェットごとに別の設定を持つ。
 * 設計書 design/canvas/WidgetConfig.dc.html。上のプレビューは本物のウィジェットと同じ描き方（Glance）で描く。
 */
@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(me.m4sak1.wadachi.i18n.AppLanguage.wrap(newBase))
    }

    @javax.inject.Inject lateinit var store: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>
    @javax.inject.Inject lateinit var subjectRepo: me.m4sak1.wadachi.data.repo.SubjectRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val placed = when (AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider?.className) {
            WidgetSmallReceiver::class.java.name -> WidgetSize.SMALL
            WidgetLargeReceiver::class.java.name -> WidgetSize.LARGE
            else -> WidgetSize.MEDIUM
        }

        setContent {
            WadachiTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val scope = rememberCoroutineScope()
                    var cfg by remember { mutableStateOf<WidgetConfig?>(null) }
                    var snap by remember { mutableStateOf<WidgetSnapshot?>(null) }
                    LaunchedEffect(Unit) {
                        cfg = WidgetConfig.load(store, id)
                        snap = runCatching { loadSnapshot() }.getOrNull() ?: WidgetSnapshot.sample()
                    }
                    val c = cfg ?: return@Surface
                    fun change(n: WidgetConfig) {
                        cfg = n
                        // 変えるとすぐに反映する
                        scope.launch { WidgetConfig.save(store, id, n); refresh() }
                    }
                    val subjects by subjectRepo.active.collectAsState(initial = emptyList())
                    Config(c, placed, snap, subjects, ::change, onClose = { finish() }) {
                        scope.launch {
                            WidgetConfig.save(store, id, c); refresh()
                            setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)); finish()
                        }
                    }
                }
            }
        }
    }

    private suspend fun refresh() {
        SmallWidget().updateAll(this); MediumWidget().updateAll(this); LargeWidget().updateAll(this)
    }
}

/** 設定画面のプレビューだけに使う、値を渡して描くウィジェット。 */
private class ConfigPreviewWidget(private val size: WidgetSize, private val snap: WidgetSnapshot, private val cfg: WidgetConfig) : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { WidgetContent(size, snap, cfg) }
    }
}

private fun designSize(size: WidgetSize) = when (size) {
    WidgetSize.SMALL -> DpSize(170.dp, 170.dp)
    WidgetSize.MEDIUM -> DpSize(358.dp, 170.dp)
    WidgetSize.LARGE -> DpSize(358.dp, 358.dp)
}

@Composable
private fun Config(
    c: WidgetConfig, placed: WidgetSize, snap: WidgetSnapshot?, subjects: List<SubjectEntity>,
    onChange: (WidgetConfig) -> Unit, onClose: () -> Unit, onSave: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var size by remember { mutableStateOf(placed) }
    var running by remember { mutableStateOf(snap?.timer != null) }
    var pickSubjects by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClose) { Icon(Sym.Close, "閉じる") }
            Column {
                Text("ウィジェットの設定", style = MaterialTheme.typography.headlineSmall)
                Text("WIDGET", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
            }
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item { Preview(size, previewSnapshot(snap, running, subjects), c) }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle("プレビュー")
                    Choice(groupShape(0, 2), "大きさ", "ほかの大きさで置いたときの見た目も確かめられます") {
                        Segmented(listOf(WidgetSize.SMALL to "小 2×2", WidgetSize.MEDIUM to "中 4×2", WidgetSize.LARGE to "大 4×4"), size) { size = it }
                    }
                    Choice(groupShape(1, 2), "表示の例", "計測中はウィジェットから一時停止と終了ができます") {
                        Segmented(listOf(false to "待機中", true to "計測中"), running) { running = it }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle("表示する内容")
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SwitchRow(groupShape(0, 5), Sym.Flag, "目標の達成度", "波線で今日の進み具合を出す", c.showGoal) { onChange(c.copy(showGoal = it)) }
                        SwitchRow(groupShape(1, 5), Sym.LocalFireDepartment, "連続記録", "何日続いているかを出す", c.showStreak) { onChange(c.copy(showStreak = it)) }
                        SwitchRow(groupShape(2, 5), Sym.PlayArrow, "科目のボタン", "中と大。押すとすぐに計測を始める", c.showButtons) { onChange(c.copy(showButtons = it)) }
                        SwitchRow(groupShape(3, 5), Sym.GridView, "轍ヒートマップ", "大のみ。直近5週間の轍", c.showHeatmap) { onChange(c.copy(showHeatmap = it)) }
                        val chosen = c.fixedSubjects.mapNotNull { id -> subjects.firstOrNull { it.id == id }?.name }
                        SettingRow(
                            groupShape(4, 5), { Icon(Sym.Book, null, tint = colors.onSurfaceVariant) },
                            "ボタンに出す科目", "最近使った科目か、決まった科目を選ぶ", iconPrimary = false,
                            onClick = { pickSubjects = !pickSubjects },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(if (chosen.isEmpty()) "最近の3つ" else chosen.joinToString("・"), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant, maxLines = 1)
                                Icon(if (pickSubjects) Sym.KeyboardArrowUp else Sym.ChevronRight, null, tint = colors.onSurfaceVariant)
                            }
                        }
                    }
                    AnimatedVisibility(pickSubjects) { SubjectPicker(c, subjects, onChange) }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle("見た目")
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Choice(groupShape(0, 4), "背景", "ダークと透明は、壁紙が暗いときに読みやすい") {
                            Segmented(listOf(WidgetBg.APP to "アプリ", WidgetBg.PEACH to "ピーチ", WidgetBg.DARK to "ダーク", WidgetBg.TRANSPARENT to "透明"), c.bg) { onChange(c.copy(bg = it)) }
                        }
                        Choice(groupShape(1, 4), "背景の濃さ", "透明を選んだときは、文字が読める濃さまでにします") {
                            Segmented(listOf(25 to "25%", 50 to "50%", 75 to "75%", 100 to "100%"), (c.alphaPct / 25 * 25).coerceIn(25, 100)) { onChange(c.copy(alphaPct = it)) }
                        }
                        Choice(groupShape(2, 4), "形", "クッキーは小のときだけ。中と大は角丸になります") {
                            Segmented(listOf(WidgetShape.ROUND to "角丸", WidgetShape.LARGE to "丸み大", WidgetShape.COOKIE to "クッキー"), c.shape) { onChange(c.copy(shape = it)) }
                        }
                        Choice(groupShape(3, 4), "文字の大きさ", "時間の数字を大きくします") {
                            Segmented(listOf(false to "標準", true to "大きい"), c.textLarge) { onChange(c.copy(textLarge = it)) }
                        }
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Button(onSave, Modifier.fillMaxWidth().height(56.dp)) { Text("ウィジェットを保存する", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

/** 名前と説明の下に、つながったボタンを置く行。 */
@Composable
private fun Choice(shape: RoundedCornerShape, title: String, sub: String, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLow).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        content()
    }
}

@Composable
private fun SubjectPicker(c: WidgetConfig, subjects: List<SubjectEntity>, onChange: (WidgetConfig) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLow).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (c.fixedSubjects.isEmpty()) "いまは、最近使った3つを出しています。選ぶと、その科目に決まります（3つまで）"
            else "選んだ科目を出します（3つまで）。すべて外すと、最近使った3つに戻ります",
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
        )
        if (subjects.isEmpty()) Text("科目がまだありません", style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            subjects.forEach { sub ->
                val on = sub.id in c.fixedSubjects
                Row(
                    Modifier.height(44.dp).clip(CircleShape)
                        .background(if (on) colors.primaryContainer else colors.surfaceContainerHigh)
                        .clickable {
                            val next = if (on) c.fixedSubjects - sub.id else (c.fixedSubjects + sub.id).takeLast(3)
                            onChange(c.copy(fixedSubjects = next))
                        }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(SubjectColors.color(sub.colorKey, false)))
                    Text(sub.name, style = MaterialTheme.typography.labelLarge, color = if (on) colors.onPrimaryContainer else colors.onSurface)
                }
            }
        }
    }
}

/** 表示の例に合わせた値。計測中の例は、計測していなければ見本の値で出す。 */
private fun previewSnapshot(snap: WidgetSnapshot?, running: Boolean, subjects: List<SubjectEntity>): WidgetSnapshot {
    val base = snap ?: WidgetSnapshot.sample()
    if (!running) return base.copy(timer = null)
    if (base.timer != null) return base
    val first = subjects.firstOrNull()
    val sample = WidgetSnapshot.sample(running = true).timer!!
    return base.copy(timer = if (first != null) sample.copy(subjectName = first.name, subjectColorKey = first.colorKey) else sample)
}

/** 壁紙の上に、本物と同じ描き方のウィジェットを置く。押しても反応しない。 */
@OptIn(ExperimentalGlanceApi::class)
@Composable
private fun Preview(size: WidgetSize, snap: WidgetSnapshot, c: WidgetConfig) {
    val context = LocalContext.current
    val dp = designSize(size)
    var views by remember { mutableStateOf<android.widget.RemoteViews?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(size, snap, c) {
        runCatching { ConfigPreviewWidget(size, snap, c).compose(context = context, size = dp) }
            .onSuccess { views = it; failed = false }
            .onFailure { failed = true }
    }
    // 壁紙の代わり（設計書 Widgets と同じ色の流れ）
    val wall = Brush.linearGradient(listOf(Color(0xFFE7A27F), Color(0xFFB9623F), Color(0xFF6D3B3A), Color(0xFF3D2530)))
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(wall).padding(vertical = 24.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        val scale = minOf(1f, maxWidth / dp.width)
        Box(
            Modifier.size(dp.width * scale, dp.height * scale)
                .semantics { contentDescription = "ウィジェットのプレビュー" },
            contentAlignment = Alignment.Center,
        ) {
            if (failed) {
                Text("プレビューを表示できませんでした", color = Color.White, style = MaterialTheme.typography.bodyMedium)
            } else {
                AndroidView(
                    factory = { FrameLayout(it) },
                    update = { frame ->
                        frame.removeAllViews()
                        views?.let { rv -> runCatching { rv.apply(frame.context, frame) }.getOrNull()?.let(frame::addView) }
                    },
                    modifier = Modifier.requiredSize(dp.width, dp.height).graphicsLayer { scaleX = scale; scaleY = scale },
                )
            }
            // 見本なので、押しても計測などが始まらないようにする
            Box(Modifier.requiredSize(dp.width * scale, dp.height * scale).pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
            })
        }
    }
}
