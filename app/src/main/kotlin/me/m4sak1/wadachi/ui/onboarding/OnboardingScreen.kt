package me.m4sak1.wadachi.ui.onboarding

import me.m4sak1.wadachi.ui.common.Sym

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.repo.GoalRepository
import me.m4sak1.wadachi.data.repo.ReminderRepository
import me.m4sak1.wadachi.data.repo.SubjectRepository
import me.m4sak1.wadachi.data.settings.SettingsRepository
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.SettingRow
import me.m4sak1.wadachi.ui.common.groupShape
import me.m4sak1.wadachi.ui.settings.GoalScreen
import me.m4sak1.wadachi.ui.settings.RemindersScreen
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val subjects: SubjectRepository,
    goals: GoalRepository,
    reminders: ReminderRepository,
) : ViewModel() {
    /** 設定を読み終えるまでは null。 */
    val done: StateFlow<Boolean?> =
        settings.settings.map<_, Boolean?> { it.onboardingDone }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val goalMinutes: StateFlow<Int> = goals.goals.map { it.dailyMinutes }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 180)
    val reminderLabel: StateFlow<String> = reminders.all
        .map { l -> l.firstOrNull { it.enabled }?.let { "%d:%02d".format(it.minuteOfDay / 60, it.minuteOfDay % 60) } ?: "なし" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    /** 選んだ科目を足して、説明を終える。同じ名前の科目が既にあれば足さない。 */
    fun finish(names: List<String>, onDone: () -> Unit) {
        viewModelScope.launch {
            val existing = subjects.active.first().map { it.name }.toSet()
            val keys = SubjectColors.presets.map { it.key }
            names.filter { it !in existing }.forEachIndexed { i, n ->
                subjects.add(n, keys[(existing.size + i) % keys.size])
            }
            settings.update { it.copy(onboardingDone = true) }
            onDone()
        }
    }
}

private class Page(val title: String, val label: String, val body: String, val bg: @Composable () -> Color, val shape: List<Int>)

private val pages = listOf(
    Page("wadachi へようこそ", "WELCOME", "毎日の勉強が、轍（わだち）のように積み重なっていくアプリです。まずは使い方を見てみましょう。", { MaterialTheme.colorScheme.primaryContainer }, listOf(200, 200, 48, 48)),
    Page("▶ で勉強を始める", "START", "右下の ▶ を押して、科目を選ぶだけ。ストップウォッチとポモドーロのどちらでも計れます。", { MaterialTheme.colorScheme.surfaceContainer }, listOf(48, 48, 48, 48)),
    Page("勉強が轍になる", "TRAIL", "勉強した日はマスが濃くなります。続けた日々が、ひと目で分かる轍になります。週に1日はお休みしても大丈夫です。", { MaterialTheme.colorScheme.primaryContainer }, listOf(48, 48, 120, 120)),
    Page("目標を達成しよう", "GOAL", "1日の目標に届いたらお祝いします。画像にして、Instagram のストーリーや X に共有できます。", { MaterialTheme.colorScheme.surfaceContainer }, listOf(48, 48, 160, 160)),
    Page("はじめの設定", "SETUP", "あとから設定でいつでも変えられます。", { MaterialTheme.colorScheme.background }, listOf(0, 0, 0, 0)),
)

private val subjectCandidates = listOf("数学", "英語", "国語", "物理", "化学", "生物")

private enum class Sub { NONE, GOAL, REMINDERS }

/** はじめての説明（docs/spec.md §5.3）。5枚。動きは「動きを減らす」がオンなら止める。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(onFinished: () -> Unit, modifier: Modifier = Modifier, vm: OnboardingViewModel = hiltViewModel()) {
    var step by rememberSaveable { mutableStateOf(0) }
    var sub by rememberSaveable { mutableStateOf(Sub.NONE) }
    var picked by rememberSaveable { mutableStateOf(listOf("数学", "英語")) }
    var custom by rememberSaveable { mutableStateOf(listOf<String>()) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    val goalMinutes by vm.goalMinutes.collectAsStateWithLifecycle()
    val reminder by vm.reminderLabel.collectAsStateWithLifecycle()
    val last = step == pages.lastIndex

    BackHandler { if (sub != Sub.NONE) sub = Sub.NONE else if (step > 0) step-- }

    when (sub) {
        Sub.GOAL -> { GoalScreen(onBack = { sub = Sub.NONE }, modifier = modifier); return }
        Sub.REMINDERS -> { RemindersScreen(onBack = { sub = Sub.NONE }, modifier = modifier); return }
        Sub.NONE -> Unit
    }

    if (adding) androidx.compose.material3.AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text("科目を追加") },
        text = { androidx.compose.material3.OutlinedTextField(newName, { newName = it.take(20) }, label = { Text("科目の名前") }, singleLine = true) },
        confirmButton = {
            TextButton({
                val n = newName.trim()
                if (n.isNotEmpty() && n !in subjectCandidates && n !in custom) { custom = custom + n; picked = picked + n }
                else if (n in subjectCandidates && n !in picked) picked = picked + n
                adding = false
            }) { Text("追加する") }
        },
        dismissButton = { TextButton({ adding = false }) { Text("やめる") } },
    )

    Column(modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) IconButton(
                { step-- }, Modifier.size(48.dp),
                colors = IconButtonDefaults.iconButtonColors(containerColor = colors.surfaceContainer, contentColor = colors.onSurface),
            ) { Icon(Sym.ArrowBack, "戻る") } else Box(Modifier.size(48.dp))
            if (!last) TextButton({ step = pages.lastIndex }) { Text("スキップ") }
        }

        if (!last) {
            val p = pages[step]
            val bg by animateColorAsState(p.bg(), spring(stiffness = Spring.StiffnessLow), label = "stageBg")
            val tl by animateDpAsState(p.shape[0].dp, spring(0.6f, Spring.StiffnessLow), label = "tl")
            val tr by animateDpAsState(p.shape[1].dp, spring(0.6f, Spring.StiffnessLow), label = "tr")
            val br by animateDpAsState(p.shape[2].dp, spring(0.6f, Spring.StiffnessLow), label = "br")
            val bl by animateDpAsState(p.shape[3].dp, spring(0.6f, Spring.StiffnessLow), label = "bl")
            Box(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(tl, tr, br, bl)).background(bg),
                contentAlignment = Alignment.Center,
            ) {
                when (step) {
                    0 -> Welcome()
                    1 -> StartDemo()
                    2 -> TrailDemo()
                    else -> GoalDemo()
                }
            }
        }

        Column(
            Modifier.then(if (last) Modifier.weight(1f).verticalScroll(rememberScrollState()) else Modifier).padding(top = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Text(pages[step].title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                Text(pages[step].label, style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
            }
            Text(pages[step].body, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
            if (last) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    GroupTitle("勉強")
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SettingRow(
                            groupShape(0, 2).let { RoundedCornerShape(20.dp, 20.dp, 4.dp, 4.dp) },
                            { Icon(Sym.Book, null, tint = colors.onPrimaryContainer) },
                            "科目", "勉強する科目を選ぶ",
                            trailing = { Text("${picked.size}件", style = MaterialTheme.typography.labelLarge) },
                        )
                        FlowRow(
                            Modifier.fillMaxWidth().background(colors.surfaceContainerLow).padding(start = 66.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            (subjectCandidates + custom).forEachIndexed { i, name ->
                                val on = name in picked
                                val radius by animateDpAsState(if (on) 12.dp else 20.dp, label = "chip")
                                Row(
                                    Modifier.height(40.dp).clip(RoundedCornerShape(radius))
                                        .background(if (on) colors.primaryContainer else colors.surfaceContainerHigh)
                                        .clickable { picked = if (on) picked - name else picked + name }
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(SubjectColors.color(SubjectColors.presets[i % SubjectColors.presets.size].key, false)))
                                    Text(name, style = MaterialTheme.typography.labelLarge, color = if (on) colors.onPrimaryContainer else colors.onSurface)
                                }
                            }
                            Row(
                                Modifier.height(40.dp).clip(CircleShape).clickable { newName = ""; adding = true }.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Sym.Add, null, Modifier.size(18.dp), tint = colors.primary)
                                Text("追加", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            }
                        }
                                        SettingRow(
                            RoundedCornerShape(4.dp, 4.dp, 20.dp, 20.dp),
                            { Icon(Sym.Flag, null, tint = colors.onPrimaryContainer) },
                            "目標", "1日の目標時間", onClick = { sub = Sub.GOAL },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${goalMinutes / 60}h" + if (goalMinutes % 60 != 0) " ${goalMinutes % 60}m" else "", style = MaterialTheme.typography.labelLarge)
                                    Icon(Sym.ChevronRight, null, tint = colors.onSurfaceVariant)
                                }
                            },
                        )
                    }
                    GroupTitle("通知")
                    SettingRow(
                        RoundedCornerShape(20.dp),
                        { Icon(Sym.Notifications, null, tint = colors.onPrimaryContainer) },
                        "リマインダー", "目標を達成した日は通知しない", onClick = { sub = Sub.REMINDERS },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(reminder, style = MaterialTheme.typography.labelLarge)
                                Icon(Sym.ChevronRight, null, tint = colors.onSurfaceVariant)
                            }
                        },
                    )
                }
            }
        }

        Column(Modifier.padding(top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.semantics { contentDescription = "${step + 1} / ${pages.size}" },
            ) {
                pages.indices.forEach { i ->
                    val w by animateDpAsState(if (i == step) 28.dp else 8.dp, spring(0.6f, Spring.StiffnessMedium), label = "dot")
                    Box(Modifier.width(w).height(8.dp).clip(CircleShape).background(if (i == step) colors.primary else if (i < step) Color(0xFFE9805A) else colors.surfaceContainerHighest))
                }
            }
            Button(
                onClick = { if (last) vm.finish(picked, onFinished) else step++ },
                modifier = Modifier.fillMaxWidth().height(60.dp),
            ) {
                Text(if (last) "はじめる" else "次へ", style = MaterialTheme.typography.titleMedium)
                Icon(if (last) Sym.Check else Sym.ArrowForward, null, Modifier.padding(start = 8.dp))
            }
        }
    }
}

/** 動きを減らす設定（アニメーションの倍率が 0）のときは、動かさず完成した形を見せる。 */
@Composable
private fun loop(durationMs: Int, mode: RepeatMode = RepeatMode.Restart): State<Float> {
    val context = LocalContext.current
    val reduce = remember { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    if (reduce) return remember { mutableStateOf(1f) }
    return rememberInfiniteTransition(label = "loop").animateFloat(0f, 1f, infiniteRepeatable(tween(durationMs, easing = LinearEasing), mode), label = "p")
}

private const val RUTS = "M35.4 78.6 L45.3 78.6 Q50.3 57.5 52.8 37.6 L51.2 37.6 Q45.9 57.5 35.4 78.6 Z M72.6 78.6 L62.7 78.6 Q57.7 57.5 55.2 37.6 L56.8 37.6 Q62.1 57.5 72.6 78.6 Z"

private val WSoft = androidx.compose.animation.core.CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val WRutIn = androidx.compose.animation.core.CubicBezierEasing(0.45f, 0f, 0.85f, 0.35f)
private val WRutSettle = androidx.compose.animation.core.CubicBezierEasing(0.34f, 1.8f, 0.64f, 1f)
private fun wseg(t: Float, a: Float, b: Float, e: androidx.compose.animation.core.Easing = LinearEasing): Float = e.transform(((t - a) / (b - a)).coerceIn(0f, 1f))
private fun wmix(a: Float, b: Float, f: Float) = a + (b - a) * f

/**
 * 1枚目（docs/spec.md §5.3 の WELCOME、起動画面と同じ動き）。4.4秒でくり返す:
 * アイコンがバネではねて現れ、轍が奥から手前へだんだん速く敷かれる（左のすぐあとに右）。
 * 敷き終わる瞬間に少し手前へ伸びて細くなり、はずんで元に戻る。そのときクッキー形も少しふくらむ。
 * クッキー形は、これとは別にゆっくり回る（60秒で1周）。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Welcome() {
    val colors = MaterialTheme.colorScheme
    val t by loop(4400)
    val spin by loop(60000)
    val ruts = remember {
        listOf(
            PathParser().parsePathString("M35.4 78.6 L45.3 78.6 Q50.3 57.5 52.8 37.6 L51.2 37.6 Q45.9 57.5 35.4 78.6 Z").toPath() to 44.1f,
            PathParser().parsePathString("M72.6 78.6 L62.7 78.6 Q57.7 57.5 55.2 37.6 L56.8 37.6 Q62.1 57.5 72.6 78.6 Z").toPath() to 63.9f,
        )
    }
    // 動きを減らす設定のとき（t = 1）は、完成した形で止まる
    val squish = if (t < 0.47f) wmix(1f, 1.06f, wseg(t, 0.42f, 0.47f, WRutSettle)) else wmix(1.06f, 1f, wseg(t, 0.47f, 0.55f, WRutSettle))
    val cs = if (t < 0.24f) wmix(0.55f, 1.12f, wseg(t, 0.04f, 0.24f, WSoft)) else wmix(1.12f, 1f, wseg(t, 0.24f, 0.32f, WSoft))
    val ca = if (t < 0.24f) wmix(-120f, 10f, wseg(t, 0.04f, 0.24f, WSoft)) else wmix(10f, 0f, wseg(t, 0.24f, 0.32f, WSoft))
    Box(Modifier.size(260.dp).graphicsLayer { scaleX = squish; scaleY = squish }, contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(220.dp)
                .graphicsLayer { rotationZ = spin * 360f + ca; scaleX = cs; scaleY = cs; alpha = wseg(t, 0.02f, 0.10f) }
                .clip(MaterialShapes.Cookie9Sided.toShape()).background(colors.primary),
        )
        Canvas(Modifier.size(260.dp)) {
            val k = size.width / 108f
            drawScale(k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                ruts.forEachIndexed { i, (path, pivotX) ->
                    // 2本目は約0.1秒（4.4秒のうち 2.3%）遅れる
                    val tt = t - i * 0.023f
                    val reveal = wseg(tt, 0.28f, 0.42f, WRutIn)
                    val settle = wseg(tt, 0.42f, 0.54f, WRutSettle)
                    val sx = if (tt < 0.42f) wmix(1f, 0.86f, reveal) else wmix(0.86f, 1f, settle)
                    val sy = if (tt < 0.42f) wmix(1f, 1.16f, reveal) else wmix(1.16f, 1f, settle)
                    val shown = if (tt < 0.42f) reveal else 1f
                    if (shown > 0f) drawScale(sx, sy, androidx.compose.ui.geometry.Offset(pivotX, 37.6f)) {
                        clipRect(top = 37.6f, bottom = 37.6f + 41f * shown) { drawPath(path, Color.White, style = Fill) }
                    }
                }
            }
        }
    }
}

private val WEmph = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val WAccel = androidx.compose.animation.core.CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/**
 * 2枚目（docs/spec.md §5.3 の START、設計書 design/canvas/Onboarding.dc.html の step 1）。4.4秒でくり返す:
 * 小さなホーム画面で ▶ を押すと、後ろが暗くなり、計測開始シートが下から上がってくる（アプリと同じ出方）。
 * 科目（数学）とポモドーロを選んだ形を少し見せてから、シートは下へ下がって閉じる。
 */
@Composable
private fun StartDemo() {
    val colors = MaterialTheme.colorScheme
    val t by loop(4400)
    val tap = if (t < 0.12f) wmix(1f, 0.9f, wseg(t, 0.08f, 0.12f)) else wmix(0.9f, 1f, wseg(t, 0.12f, 0.16f))
    val scrim = if (t < 0.6f) wseg(t, 0.18f, 0.42f) else 1f - wseg(t, 0.78f, 1f)
    val nav = if (t < 0.6f) 1f - wseg(t, 0.20f, 0.34f) else wseg(t, 0.80f, 0.96f)
    // 0 = 下に隠れている、1 = 上がりきった。上がるときは減速、下がるときは加速（アプリのシートと同じ）
    val sheet = if (t < 0.6f) wseg(t, 0.18f, 0.42f, WEmph) else 1f - wseg(t, 0.74f, 0.90f, WAccel)
    val date = remember {
        val d = java.time.LocalDate.now()
        "${d.monthValue}/${d.dayOfMonth} " + d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH).uppercase()
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        // 設計書と同じく、390×470 の画面を 0.8 倍で見せる
        Box(Modifier.size(312.dp, 376.dp), contentAlignment = Alignment.TopStart) {
            Box(
                Modifier.requiredSize(390.dp, 470.dp)
                    .graphicsLayer { scaleX = 0.8f; scaleY = 0.8f; transformOrigin = TransformOrigin(0f, 0f) }
                    .clip(RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)).background(colors.background),
            ) {
                Column(Modifier.padding(start = 20.dp, top = 24.dp, end = 16.dp)) {
                    Text(date, style = WadachiTheme.text.eyebrow.copy(fontSize = 11.sp), color = colors.onSurfaceVariant)
                    Text("TODAY", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 40.sp))
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
                        val big = WadachiTheme.text.hero.copy(fontSize = 84.sp, lineHeight = 88.sp)
                        val unit = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 32.sp)
                        Text("2", style = big)
                        Text("h", style = unit, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
                        Text(" 30", style = big)
                        Text("m", style = unit, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
                    }
                    Canvas(Modifier.padding(top = 12.dp).size(354.dp, 16.dp)) {
                        val stroke = 5.dp.toPx()
                        val mid = size.height / 2
                        val split = size.width * 0.83f
                        val path = androidx.compose.ui.graphics.Path()
                        var x = stroke
                        path.moveTo(x, mid)
                        while (x < split) { x += 2f; path.lineTo(x, mid - 3.dp.toPx() * kotlin.math.sin((x - stroke) / 14.dp.toPx() * 2 * Math.PI).toFloat()) }
                        drawPath(path, colors.primary, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round))
                        drawLine(colors.surfaceContainerHighest, androidx.compose.ui.geometry.Offset(split + 10.dp.toPx(), mid), androidx.compose.ui.geometry.Offset(size.width - stroke, mid), stroke, androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                    Row(Modifier.padding(top = 6.dp).width(354.dp)) {
                        Text("目標 3h まで、あと 30m", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        Text("83%", style = WadachiTheme.text.eyebrow.copy(fontSize = 13.sp), color = colors.onSurfaceVariant)
                    }
                }
                // 下のナビ（ホーム・記録・統計）
                Row(
                    Modifier.align(Alignment.BottomStart).padding(start = 35.dp, bottom = 24.dp).graphicsLayer { alpha = nav },
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(Sym.Home to CircleShape, Sym.History to RoundedCornerShape(12.dp), Sym.DirectionsWalk to RoundedCornerShape(12.dp, 32.dp, 32.dp, 12.dp)).forEachIndexed { i, (icon, shape) ->
                        Box(Modifier.size(64.dp).clip(shape).background(if (i == 0) colors.primary else colors.primaryContainer), contentAlignment = Alignment.Center) {
                            Icon(icon, null, tint = if (i == 0) colors.onPrimary else colors.onPrimaryContainer)
                        }
                    }
                }
                // ▶ の FAB（押すと少し縮む）
                Box(
                    Modifier.align(Alignment.BottomEnd).padding(end = 35.dp, bottom = 24.dp).size(104.dp)
                        .graphicsLayer { scaleX = tap; scaleY = tap }
                        .clip(RoundedCornerShape(32.dp)).background(Color(0xFFFF6F61)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Sym.PlayArrow, null, tint = Color(0xFF1F1A16), modifier = Modifier.size(52.dp)) }
                // 後ろを暗くする
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = scrim }.background(Color(0x52140C08)))
                // 計測開始シート（下から上がる）
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(320.dp)
                        .graphicsLayer { translationY = (1f - sheet) * 330.dp.toPx() }
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(colors.surfaceContainerLow)
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Box(Modifier.align(Alignment.CenterHorizontally).size(32.dp, 4.dp).clip(CircleShape).background(colors.outline))
                    Column(Modifier.padding(horizontal = 4.dp)) {
                        Text("勉強を始める", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 34.sp))
                        Text("START", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("数学" to 0xFFA8330F, "英語" to 0xFF2C6765, "物理" to 0xFF7A4E8F).forEachIndexed { i, (name, c) ->
                            val on = i == 0
                            Row(
                                Modifier.height(40.dp).clip(if (on) RoundedCornerShape(12.dp) else CircleShape)
                                    .background(if (on) colors.primaryContainer else colors.surfaceContainerHigh)
                                    .padding(start = 12.dp, end = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(Modifier.size(14.dp).clip(CircleShape).background(if (on) Color.White else Color.Transparent), contentAlignment = Alignment.Center) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(Color(c)))
                                }
                                Text(name, style = MaterialTheme.typography.labelLarge, color = if (on) colors.onPrimaryContainer else colors.onSurface)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp, 10.dp, 10.dp, 24.dp)).background(colors.surfaceContainerHigh),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Sym.Timer, null, Modifier.size(20.dp))
                            Text("ストップウォッチ", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge)
                        }
                        Box(Modifier.weight(1f).height(48.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
                            Text("ポモドーロ", style = MaterialTheme.typography.labelLarge, color = colors.onPrimary)
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(56.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
                        Text("数学を 25分 始める", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun TrailDemo() {
    val colors = MaterialTheme.colorScheme
    val t by loop(4200)
    val levelColors = listOf(Color(0xFFE4DACD), Color(0xFFFFB59C), Color(0xFFE9805A), Color(0xFFC9522A), Color(0xFFA8330F))
    val levels = listOf(2, 3, 1, 4, 3, 0, 2, 3, 3, 2, 4, 0, 1, 3, 4, 2, 0, 3)
    val shown = (t * 1.4f * (levels.size + 2)).toInt()
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            levels.chunked(6).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEachIndexed { c, lv ->
                        val i = r * 6 + c
                        val today = i == levels.lastIndex
                        val s by animateFloatState(if (i < shown) 1f else 0f)
                        Box(
                            Modifier.size(if (today) 40.dp else 36.dp).scale(s).clip(if (today) CircleShape else RoundedCornerShape(10.dp)).background(levelColors[lv]),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (lv == 0) Text("休", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                            if (today) Text("今日", style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }
        }
        Text("連続 ${minOf(shown, levels.size)}日", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = colors.primary)
    }
}

@Composable
private fun animateFloatState(target: Float): State<Float> =
    androidx.compose.animation.core.animateFloatAsState(target, spring(0.5f, Spring.StiffnessMedium), label = "cell")

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GoalDemo() {
    val colors = MaterialTheme.colorScheme
    val t by loop(40_000)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp), modifier = Modifier.padding(16.dp)) {
        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().rotate(t * 360f * 10).clip(MaterialShapes.Cookie12Sided.toShape()).background(colors.primary))
            Text("3h 02m", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
        }
        Text("今日の目標を達成", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("Instagram" to RoundedCornerShape(30.dp, 10.dp, 10.dp, 30.dp), "X" to RoundedCornerShape(10.dp, 30.dp, 30.dp, 10.dp)).forEach { (n, s) ->
                Box(Modifier.weight(1f).height(52.dp).clip(s).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                    Text(n, style = MaterialTheme.typography.labelLarge, color = colors.onPrimaryContainer)
                }
            }
        }
    }
}
