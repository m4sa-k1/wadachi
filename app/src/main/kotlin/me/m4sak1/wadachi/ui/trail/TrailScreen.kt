package me.m4sak1.wadachi.ui.trail

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import me.m4sak1.wadachi.ui.common.Sym

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.DayOfWeek
import me.m4sak1.wadachi.ui.common.hmText
import me.m4sak1.wadachi.ui.settings.Segmented
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

private val levelColors = listOf(Color.Unspecified, Color(0xFFFFB59C), Color(0xFFE9805A), Color(0xFFC9522A), Color(0xFFA8330F))
/** 曜日の一文字（表示言語に合わせる）。 */
@Composable
private fun dow(d: DayOfWeek): String = me.m4sak1.wadachi.ui.common.weekdayNarrow(d, me.m4sak1.wadachi.ui.common.currentLocale())

/**
 * 表示の進み具合（0→1）。[key] が変わるたびに最初から進む。
 * 値はラムダで渡し、描画（graphicsLayer・Canvas）の中で読むので、進むあいだに組み直しは起きない。
 */
@Composable
private fun rememberAppear(key: Any?, durationMs: Int): () -> Float =
    // 動きを減らすときは、はじめから出来上がった形にする
    me.m4sak1.wadachi.ui.theme.rememberAppear(key, durationMs)

private val riseEasing = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val stampEasing = androidx.compose.animation.core.CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

/** 全体の進み [p] のうち、[n] 個中 [i] 番目の分の進み（0→1）。1つ分は全体の [part] の長さで、順にずれて始まる。 */
private fun staggered(p: Float, i: Int, n: Int, part: Float = 0.5f): Float {
    if (n <= 1) return p
    val start = i.toFloat() / (n - 1) * (1f - part)
    return ((p - start) / part).coerceIn(0f, 1f)
}

/** 棒が下から伸びる。 */
private fun Modifier.rise(progress: () -> Float, i: Int, n: Int): Modifier = graphicsLayer {
    scaleY = riseEasing.transform(staggered(progress(), i, n))
    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
}

/** スタンプを押すように、少し大きいところから縮んで止まる。 */
private fun Modifier.stamp(progress: () -> Float, i: Int, n: Int): Modifier = graphicsLayer {
    val t = staggered(progress(), i, n, part = 0.25f)
    val s = 1.6f - 0.6f * stampEasing.transform(t)
    scaleX = s; scaleY = s
    alpha = (t * 3f).coerceAtMost(1f)
}

/** Trail（統計）。週・月・年と、分析。docs/spec.md §3 F5、デザインキャンバスの Trail。 */
@Composable
fun TrailScreen(modifier: Modifier = Modifier, vm: TrailViewModel = hiltViewModel()) {
    val st by vm.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val pi = st.period.ordinal
    val totalTitle = stringResource(listOf(R.string.trail_total_week, R.string.trail_total_month, R.string.trail_total_year)[pi])

    // part: 0 = 1列、1 = 左の列（カレンダーと数字）、2 = 右の列（内訳と分析）
    val content: androidx.compose.foundation.lazy.LazyListScope.(Int) -> Unit = { part ->
        if (part != 2) {
        item { Text("TRAIL", style = WadachiTheme.text.screenTitle, modifier = Modifier.padding(horizontal = 4.dp)) }
        item { Segmented(listOf(Period.WEEK to stringResource(R.string.period_week), Period.MONTH to stringResource(R.string.period_month), Period.YEAR to stringResource(R.string.period_year)), st.period) { vm.setPeriod(it) } }
        item {
            Card {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton({ vm.move(-1) }) { Icon(Sym.ChevronLeft, stringResource(R.string.prev)) }
                    Text(st.title, style = MaterialTheme.typography.titleMedium)
                    IconButton({ vm.move(1) }, enabled = st.canNext) { Icon(Sym.ChevronRight, stringResource(R.string.next)) }
                }
                // 期間を切り替えると、グラフはふわっと入れ替わり、カードの高さはなめらかに変わる
                androidx.compose.animation.AnimatedContent(
                    targetState = st,
                    contentKey = { it.period },
                    transitionSpec = { periodTransform(initialState.period, targetState.period) },
                    label = "trailChart",
                ) { s ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (s.period) {
                            Period.WEEK -> WeekBars(s, dark)
                            Period.MONTH -> MonthGrid(s)
                            Period.YEAR -> YearGrid(s)
                        }
                        if (s.period != Period.WEEK) Legend()
                        if (s.period == Period.YEAR) Text(stringResource(R.string.trail_studied_days, s.studiedDaysInRange, s.daysInRange), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(totalTitle, "TOTAL", Modifier.weight(1f)) {
                    BigHm(st.totalSec)
                    val diff = st.totalSec - st.prevSec
                    Text(
                        when {
                            st.prevSec == 0L -> stringResource(listOf(R.string.trail_prev_none_week, R.string.trail_prev_none_month, R.string.trail_prev_none_year)[pi])
                            diff > 0 -> stringResource(listOf(R.string.trail_more_week, R.string.trail_more_month, R.string.trail_more_year)[pi], hmText(diff))
                            diff < 0 -> stringResource(listOf(R.string.trail_less_week, R.string.trail_less_month, R.string.trail_less_year)[pi], hmText(-diff))
                            else -> stringResource(listOf(R.string.trail_same_week, R.string.trail_same_month, R.string.trail_same_year)[pi])
                        },
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    )
                }
                androidx.compose.animation.AnimatedContent(
                    targetState = st,
                    contentKey = { it.period == Period.WEEK },
                    // 「今週の目標」と「連続記録」の入れ替えは、横から出さずに、その場でふわっと替える（M3 のフェードスルー）
                    transitionSpec = { statTransform() },
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f),
                    label = "trailStat",
                ) { x ->
                if (x.period == Period.WEEK) {
                    val pct = if (x.weeklyGoalMin > 0) (x.totalSec / 60f / x.weeklyGoalMin * 100).toInt() else 0
                    StatCard(stringResource(R.string.weekly_goal), "WEEKLY GOAL", Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("$pct", style = WadachiTheme.text.statNumber); Text("%", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
                        }
                        val left = (x.weeklyGoalMin * 60L - x.totalSec).coerceAtLeast(0)
                        Text(stringResource(R.string.trail_goal_left, hmText(x.weeklyGoalMin * 60L), hmText(left)), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                } else {
                    StatCard(stringResource(R.string.streak_record), "STREAK", Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${x.streak}", style = WadachiTheme.text.statNumber); Text(stringResource(R.string.days_unit), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
                        }
                        Text(stringResource(R.string.trail_best, x.best, x.omamori), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                }
            }
        }
        }
        if (part != 1) {
        item(key = "breakdown") {
          Column {
            // 年のときだけ出る「月ごとの合計」。高さを伸び縮みさせて出入りし、下の内訳はその高さに合わせて動く（重ならない）
            val showMonths = st.period == Period.YEAR && st.monthTotals.isNotEmpty()
            val lastMonths = remember { mutableStateOf(st.monthTotals to st.title) }
            if (showMonths) lastMonths.value = st.monthTotals to st.title
            androidx.compose.animation.AnimatedVisibility(
                visible = showMonths,
                enter = androidx.compose.animation.expandVertically(androidx.compose.animation.core.spring(1f, androidx.compose.animation.core.Spring.StiffnessMediumLow), expandFrom = Alignment.Top) +
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(210, 90)),
                exit = androidx.compose.animation.shrinkVertically(androidx.compose.animation.core.spring(1f, androidx.compose.animation.core.Spring.StiffnessMediumLow), shrinkTowards = Alignment.Top) +
                    androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)),
            ) {
                val (monthTotals, title) = lastMonths.value
                Box(Modifier.padding(bottom = 20.dp)) {
                    Card {
                        Text(stringResource(R.string.trail_monthly), style = MaterialTheme.typography.titleMedium)
                        val max = (monthTotals.maxOrNull() ?: 0L).coerceAtLeast(1L)
                        val appear = rememberAppear(title, 700)
                        Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                            monthTotals.forEachIndexed { i, v ->
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.fillMaxWidth().height((88f * v / max).coerceAtLeast(2f).dp).rise(appear, i, monthTotals.size).clip(RoundedCornerShape(6.dp))
                                        .background(if (v == max && v > 0) colors.primary else Color(0xFFFFB59C)))
                                    Text("${i + 1}", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            Card {
                Text(stringResource(R.string.trail_by_subject), style = MaterialTheme.typography.titleMedium)
                if (st.breakdown.isEmpty()) Text(stringResource(R.string.no_records_period), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                else {
                    val total = st.breakdown.sumOf { it.sec }.coerceAtLeast(1)
                    val appear = rememberAppear(st.period to st.title, 600)
                    Row(Modifier.fillMaxWidth().height(16.dp).graphicsLayer { scaleX = riseEasing.transform(appear()); transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) }.clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        st.breakdown.forEach { b -> Box(Modifier.weight(b.sec.toFloat()).fillMaxSize().background(SubjectColors.color(b.subject?.colorKey, dark))) }
                    }
                    st.breakdown.forEach { b ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(SubjectColors.color(b.subject?.colorKey, dark)))
                            Text(b.subject?.name ?: stringResource(R.string.uncategorized), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Text("${b.sec * 100 / total}%", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            Text(hmText(b.sec), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
          }
        }
        if (!st.hasAnalysis) item(key = "analysisHint") {
            Card {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Sym.Insights, null, tint = colors.onSurfaceVariant)
                    Column {
                        Text(stringResource(R.string.trail_analysis_locked), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.trail_analysis_left, (7 - st.allStudiedDays).coerceAtLeast(0)), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        } else {
            item(key = "goal") { GoalCard(st) }
            item(key = "hour") { HourCard(st) }
            item(key = "weekday") { WeekdayCard(st) }
            item(key = "focus") { FocusCards(st) }
        }
        }
    }
    val widthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val pad = me.m4sak1.wadachi.ui.common.barsPadding(top = 20.dp, bottom = if (widthDp >= 600) 32.dp else 200.dp)
    if (widthDp >= 840) {
        Row(modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LazyColumn(Modifier.weight(1f), contentPadding = pad, verticalArrangement = Arrangement.spacedBy(20.dp)) { content(1) }
            LazyColumn(Modifier.weight(1f), contentPadding = pad, verticalArrangement = Arrangement.spacedBy(20.dp)) { content(2) }
        }
    } else {
        LazyColumn(modifier.fillMaxSize().padding(horizontal = 16.dp), contentPadding = pad, verticalArrangement = Arrangement.spacedBy(20.dp)) { content(0) }
    }
}

/** 期間の切り替え（週→月→年は左へ、戻るときは右へ）。高さはバネでなめらかに変わる。 */
private fun periodTransform(from: Period, to: Period): androidx.compose.animation.ContentTransform {
    // M3 の「フェードスルー」: 古い中身が先に消えてから、新しい中身が少し横から入る。重なって見えないようにする。
    // 高さの変化はカードの animateContentSize に任せ、ここでは大きさを動かさない（二重に動かすとずれる）
    val sign = if (to.ordinal >= from.ordinal) 1 else -1
    val emph = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    return androidx.compose.animation.ContentTransform(
        targetContentEnter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(210, 90, emph)) +
            androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(300, 90, emph)) { sign * it / 12 } +
            androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(300, 90, emph), 0.96f),
        initialContentExit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)),
        sizeTransform = null,
    )
}

/** 横に並んだ小さなカードの入れ替え。その場で、古いものが消えてから新しいものが少し大きくなりながら出る。 */
private fun statTransform(): androidx.compose.animation.ContentTransform {
    val emph = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    return androidx.compose.animation.ContentTransform(
        targetContentEnter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(210, 90, emph)) +
            androidx.compose.animation.scaleIn(androidx.compose.animation.core.tween(300, 90, emph), 0.92f),
        initialContentExit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)),
        sizeTransform = null,
    )
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth()
            .animateContentSize(androidx.compose.animation.core.spring(0.85f, androidx.compose.animation.core.Spring.StiffnessMediumLow))
            .clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content,
    )
}

@Composable
private fun StatCard(title: String, eyebrow: String, modifier: Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.primaryContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(eyebrow, style = WadachiTheme.text.eyebrow, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        content()
    }
}

@Composable
private fun BigHm(sec: Long) {
    val h = sec / 3600; val m = sec % 3600 / 60
    Row(verticalAlignment = Alignment.Bottom) {
        if (h > 0) { Text("$h", style = WadachiTheme.text.statNumber); Text("h ", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 4.dp)) }
        Text(if (h > 0) "%02d".format(m) else "$m", style = WadachiTheme.text.statNumber)
        Text("m", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 4.dp))
    }
}

@Composable
private fun cellColor(c: DayCell): Color =
    if (c.isFuture) Color.Transparent else if (c.level == 0) MaterialTheme.colorScheme.surfaceContainerHighest else levelColors[c.level]

private fun Modifier.dashed(color: Color, radius: Float = 12f): Modifier = drawBehind {
    drawRoundRect(color, style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))), cornerRadius = CornerRadius(radius * density))
}

@Composable
private fun MonthGrid(st: TrailState) {
    val colors = MaterialTheme.colorScheme
    val days = (0 until 7).map { dow(st.weekStart.plus(it.toLong())) }
    val appear = rememberAppear(st.title, 900)
    val dayCd = stringResource(R.string.day_cd)
    // 押す順番は、月の1日から数える（月の外のマスは数えない）
    val order = st.cells.filter { it.inRange }.mapIndexed { i, c -> c.date to i }.toMap()
    val count = order.size
    Row(Modifier.fillMaxWidth()) { days.forEach { Text(it, Modifier.weight(1f), style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
    st.cells.chunked(7).forEach { week ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            week.forEach { c ->
                Box(
                    Modifier.weight(1f).aspectRatio(1f)
                        .then(if (!c.inRange) Modifier else Modifier.stamp(appear, order[c.date] ?: 0, count))
                        .then(if (!c.inRange) Modifier else Modifier.clip(if (c.isToday) CircleShape else RoundedCornerShape(12.dp)).background(cellColor(c)))
                        .then(if (c.inRange && c.isFuture) Modifier.dashed(colors.outline) else Modifier)
                        .semantics { if (c.inRange) contentDescription = dayCd.format(c.date.dayOfMonth, hmText(c.sec)) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (c.inRange && (c.isToday || c.isRest)) Text(if (c.isToday) "${c.date.dayOfMonth}" else stringResource(R.string.rest_short), style = MaterialTheme.typography.labelLarge, color = if (c.isToday) Color.White else colors.onSurfaceVariant)
                }
            }
            repeat(7 - week.size) { Box(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun YearGrid(st: TrailState) {
    val colors = MaterialTheme.colorScheme
    val outline = colors.outline; val base = colors.surfaceContainerHighest
    val weeks = st.cells.chunked(7)
    // 月の目盛り: 月の1日を含む週の列に、月の数字を出す（前の目盛りと近すぎるときは出さない）
    val ticks = weeks.mapIndexedNotNull { x, w -> w.firstOrNull { it.inRange && it.date.dayOfMonth <= 7 && it.date.dayOfMonth == 1 }?.let { x to it.date.monthValue } }
    Row(Modifier.fillMaxWidth().height(14.dp)) {
        var last = -10
        Box(Modifier.fillMaxWidth()) {
            ticks.forEach { (x, month) ->
                if (x - last >= 3) {
                    last = x
                    Text(
                        "$month", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(start = 0.dp).graphicsLayer { translationX = size.width * x / weeks.size },
                    )
                }
            }
        }
    }
    val appear = rememberAppear(st.title, 1000)
    val yearCd = stringResource(R.string.trail_year_cd)
    Canvas(Modifier.fillMaxWidth().aspectRatio(weeks.size / 7f).semantics { contentDescription = yearCd }) {
        val p = appear()
        val gap = 2.dp.toPx()
        val cell = (size.width - gap * (weeks.size - 1)) / weeks.size
        weeks.forEachIndexed { x, w ->
            w.forEachIndexed { y, c ->
                if (!c.inRange) return@forEachIndexed
                val t = riseEasing.transform(staggered(p, x, weeks.size, part = 0.3f))
                if (t <= 0f) return@forEachIndexed
                val sz = cell * (0.4f + 0.6f * t)
                val o = Offset(x * (cell + gap) + (cell - sz) / 2, y * (cell + gap) + (cell - sz) / 2)
                val r = CornerRadius(sz * if (c.isToday) 0.5f else 0.25f)
                when {
                    c.isFuture -> drawRoundRect(outline, o, Size(sz, sz), r, Stroke(1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))), alpha = t)
                    else -> drawRoundRect(if (c.level == 0) base else levelColors[c.level], o, Size(sz, sz), r, alpha = t)
                }
            }
        }
    }
}

@Composable
private fun Legend() {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.less), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        (0..4).forEach { Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(if (it == 0) colors.surfaceContainerHighest else levelColors[it])) }
        Text(stringResource(R.string.more_amount), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
    }
}

/**
 * 週の棒グラフ（設計書 design/canvas/TrailWeek.dc.html をもとに、見やすさを優先して整えたもの）。
 * 1日1本の棒に、科目ごとの色をすき間なく積む（長い科目が下）。棒の上に時間（0m は出さない）。
 * 1日の目標は棒の後ろの点線で、値は下の見本の行に出す（棒の数字と重ならないように）。
 * 休みの日は「休」の四角、まだ来ていない日は点線の四角。今日は曜日を塗った丸にし、数字を濃い色にする。
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun WeekBars(st: TrailState, dark: Boolean) {
    val colors = MaterialTheme.colorScheme
    val goalSec = st.dailyGoalMin * 60L
    val maxSec = st.cells.maxOfOrNull { it.sec } ?: 0L
    // 棒の高さ: いちばん長い日と目標の大きいほうが 140dp になるように
    val top = maxOf(goalSec, maxSec)
    val dpPerSec = if (top > 0) 140f / top else 0f
    val goalH = (goalSec * dpPerSec).dp
    val dashColor = if (dark) colors.outline else Color(0xFFD9C7BC)
    val card = colors.surfaceContainerLow
    val valueStyle = WadachiTheme.text.eyebrow.copy(fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 0.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium)
    val appear = rememberAppear(st.title, 700)
    val dayRow = 28.dp + 8.dp // 曜日の丸と、そのすき間

    Box(Modifier.fillMaxWidth().height(200.dp)) {
        if (goalSec > 0) {
            // 1日の目標の点線（棒の後ろ）
            Canvas(Modifier.align(Alignment.BottomStart).padding(bottom = dayRow + goalH).fillMaxWidth().height(2.dp)) {
                drawLine(
                    colors.primary.copy(alpha = 0.45f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), size.height,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                )
            }
        }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            st.cells.forEachIndexed { ci, c ->
                Column(
                    Modifier.weight(1f).fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
                ) {
                    val parts = (st.weekParts[c.date] ?: emptyList()).filter { it.second > 0 }
                    val studied = !c.isFuture && c.sec >= 60 && parts.isNotEmpty()
                    if (studied) {
                        // 点線と重なっても読めるよう、カードの色の下地を敷く
                        Text(
                            hmText(c.sec), style = valueStyle, maxLines = 1, softWrap = false,
                            color = if (c.isToday) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(card).padding(horizontal = 2.dp),
                        )
                    }
                    when {
                        c.isFuture -> Box(Modifier.fillMaxWidth().height(20.dp).dashed(dashColor, 8f))
                        studied -> Column(
                            Modifier.fillMaxWidth().height((c.sec * dpPerSec).coerceAtLeast(6f).dp)
                                .rise(appear, ci, st.cells.size).clip(RoundedCornerShape(8.dp)),
                        ) {
                            // 長い科目ほど下に来るよう、短い順に上から並べる。すき間はあけない
                            val total = parts.sumOf { it.second }.toFloat()
                            parts.asReversed().forEach { (k, v) ->
                                Box(Modifier.fillMaxWidth().weight(v / total).background(SubjectColors.color(st.subjects[k]?.colorKey, dark)))
                            }
                        }
                        c.isRest -> Box(
                            Modifier.fillMaxWidth().height(20.dp).clip(RoundedCornerShape(8.dp)).background(colors.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) { Text(stringResource(R.string.rest_short), fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurfaceVariant) }
                        // 勉強しなかった日は、低い薄い棒だけ
                        else -> Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(colors.surfaceContainerHighest))
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.size(28.dp).then(if (c.isToday) Modifier.clip(CircleShape).background(colors.primary) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            dow(c.date.dayOfWeek), fontSize = 12.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = if (c.isToday) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
    // 見本の行: 目標の点線と、この週に出てきた科目（長い順）
    val legend = st.weekParts.values.flatten().groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
        .filter { it.value > 0 }.entries.sortedByDescending { it.value }
    if (goalSec > 0 || legend.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (goalSec > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Canvas(Modifier.size(width = 14.dp, height = 2.dp)) {
                drawLine(colors.primary.copy(alpha = 0.7f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), size.height,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 2.dp.toPx())))
            }
            Text(stringResource(R.string.goal_x, hmText(goalSec)), fontSize = 11.sp, lineHeight = 14.sp, color = colors.onSurfaceVariant)
        }
        legend.forEach { (k, _) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(SubjectColors.color(st.subjects[k]?.colorKey, dark)))
                Text(st.subjects[k]?.name ?: stringResource(R.string.uncategorized), fontSize = 11.sp, lineHeight = 14.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GoalCard(st: TrailState) {
    val colors = MaterialTheme.colorScheme
    Card {
        Text(stringResource(R.string.goal_met_title), style = MaterialTheme.typography.titleMedium)
        val pct = if (st.goalStudied > 0) st.goalMet * 100 / st.goalStudied else 0
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${st.goalMet} / ${st.goalStudied}", style = WadachiTheme.text.statNumber); Text(stringResource(R.string.goal_met_days, pct), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 4.dp), color = colors.onSurfaceVariant)
        }
        Text(stringResource(R.string.goal_met_desc), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun HourCard(st: TrailState) {
    val colors = MaterialTheme.colorScheme
    Card {
        Text(stringResource(R.string.peak_title), style = MaterialTheme.typography.titleMedium)
        val hs = (6..23).map { st.hours[it] }
        val max = hs.maxOrNull() ?: 0L
        val appear = rememberAppear(st.period to st.title, 800)
        if (max > 0) {
            Row(Modifier.fillMaxWidth().height(100.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                hs.forEachIndexed { i, v -> Box(Modifier.weight(1f).height((96f * v / max).coerceAtLeast(2f).dp).rise(appear, i, hs.size).clip(RoundedCornerShape(4.dp)).background(if (v == max) colors.primary else Color(0xFFFFB59C))) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { listOf("6", "12", "18", "24").forEach { Text(it, style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant) } }
            val peak = 6 + hs.indexOf(max)
            Text(stringResource(if (peak < 11) R.string.peak_morning else if (peak < 17) R.string.peak_noon else if (peak < 21) R.string.peak_evening else R.string.peak_night, peak), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        } else Text(stringResource(R.string.no_records_period), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun WeekdayCard(st: TrailState) {
    val colors = MaterialTheme.colorScheme
    Card {
        Text(stringResource(R.string.dow_avg), style = MaterialTheme.typography.titleMedium)
        val order = (0 until 7).map { st.weekStart.plus(it.toLong()) }
        val max = st.weekdayAvg.values.maxOrNull() ?: 0L
        val appear = rememberAppear(st.period to st.title, 700)
        if (max > 0) Row(Modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
            order.forEachIndexed { i, d ->
                val v = st.weekdayAvg[d] ?: 0L
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (v >= 60) hmText(v) else " ", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Box(Modifier.fillMaxWidth().height((80f * v / max).coerceAtLeast(2f).dp).rise(appear, i, order.size).clip(RoundedCornerShape(6.dp)).background(if (v == max) colors.primary else Color(0xFFFFB59C)))
                    Text(dow(d), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
            }
        } else Text(stringResource(R.string.no_records_period), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun FocusCards(st: TrailState) {
    val f = st.focus
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.focus_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Mini(stringResource(R.string.focus_avg), if (f.count == 0) "—" else hmText(f.avgSec), Modifier.weight(1f))
            Mini(stringResource(R.string.focus_longest), if (f.count == 0) "—" else hmText(f.longestSec), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Mini(stringResource(R.string.focus_count), stringResource(R.string.times_n, f.count), Modifier.weight(1f))
            Mini(stringResource(R.string.focus_best_day), st.bestDay?.let { "${it.first.monthValue}/${it.first.dayOfMonth} · ${hmText(it.second)}" } ?: "—", Modifier.weight(1f))
        }
        st.setRate?.let { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Mini(stringResource(R.string.focus_pomo), stringResource(R.string.focus_pomo_val, r.completed, r.planned, r.percent), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Mini(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}
