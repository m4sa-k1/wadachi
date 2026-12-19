package me.m4sak1.wadachi.ui.log

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import me.m4sak1.wadachi.R
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.ui.common.Sym
import me.m4sak1.wadachi.ui.common.hmText
import me.m4sak1.wadachi.ui.theme.EmphasizedDecelerate
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme
import me.m4sak1.wadachi.ui.theme.riseIn
import me.m4sak1.wadachi.ui.theme.segment

/**
 * その日の記録と分析（docs/spec.md §4.3 の「その日」）。
 * 上に合計と目標への割合、次に科目ごとの割合、下にその日の「轍」（時刻の縦の道に、記録を科目の色で刻む）。
 * 記録を押すと直せる。右上から画像で共有できる。
 */
@Composable
fun DayScreen(
    report: DayReport,
    today: LocalDate,
    onBack: () -> Unit,
    onEdit: (SessionEntity) -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val colors = MaterialTheme.colorScheme
    val locale = me.m4sak1.wadachi.ui.common.currentLocale()
    // 開いたときの動き（数字が数え上がり、棒が伸び、轍が上から刻まれる）。動きを減らすときは止める
    val appear = me.m4sak1.wadachi.ui.theme.rememberAppear(report.date, 1500)
    LazyColumn(modifier.fillMaxSize(), contentPadding = contentPadding, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().height(64.dp).padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tint = IconButtonDefaults.iconButtonColors(containerColor = colors.surfaceContainer, contentColor = colors.onSurfaceVariant)
                IconButton(onBack, colors = tint) { Icon(Sym.ArrowBack, stringResource(R.string.back)) }
                Column(Modifier.weight(1f)) {
                    Text(
                        when (report.date) {
                            today -> stringResource(R.string.today)
                            today.minusDays(1) -> stringResource(R.string.yesterday)
                            else -> me.m4sak1.wadachi.ui.common.monthDayWeek(report.date, locale)
                        },
                        style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${report.date.year}.%02d.%02d · DAY".format(report.date.monthValue, report.date.dayOfMonth),
                        style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant,
                    )
                }
                IconButton(onShare, enabled = report.slices.isNotEmpty(), colors = tint) { Icon(Sym.IosShare, stringResource(R.string.day_share_cd)) }
            }
        }
        item { Summary(report, appear, Modifier.riseIn(appear, 0f, 0.4f, 16.dp)) }
        if (report.subjects.isNotEmpty()) item { BySubject(report, appear, Modifier.riseIn(appear, 0.1f)) }
        if (report.slices.isNotEmpty()) item { Timeline(report, appear, onEdit, Modifier.riseIn(appear, 0.18f)) }
    }
}

/** 合計、記録の数・最長・時間帯、目標への割合。 */
@Composable
private fun Summary(r: DayReport, appear: () -> Float, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val count = EmphasizedDecelerate.transform(segment(appear(), 0.05f, 0.6f))
    val shown = if (count >= 1f) r.totalSec else (r.totalSec * count).toLong()
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.primaryContainer).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            val h = shown / 3600; val m = (shown % 3600) / 60
            val big = WadachiTheme.text.hero.copy(fontSize = 64.sp, lineHeight = 64.sp)
            val unit = MaterialTheme.typography.titleLarge
            if (h > 0) {
                Text("$h", style = big, color = colors.onPrimaryContainer)
                Text("h", style = unit, color = colors.onPrimaryContainer, modifier = Modifier.padding(start = 2.dp, end = 8.dp, bottom = 8.dp))
            }
            Text(if (h > 0) "%02d".format(m) else "$m", style = big, color = colors.onPrimaryContainer)
            Text("m", style = unit, color = colors.onPrimaryContainer, modifier = Modifier.padding(start = 2.dp, bottom = 8.dp))
        }
        if (r.goalMinutes > 0) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // 目標への割合の棒（100% を超えた分は、棒の先に濃い色で重ねる）
                val frac = r.goalFraction * EmphasizedDecelerate.transform(segment(appear(), 0.1f, 0.6f))
                Canvas(Modifier.fillMaxWidth().height(12.dp)) {
                    val rad = CornerRadius(size.height / 2)
                    drawRoundRect(colors.surfaceContainerHighest.copy(alpha = 0.7f), cornerRadius = rad)
                    val w = size.width * frac.coerceIn(0f, 1f)
                    if (w > 0f) drawRoundRect(colors.primary, size = Size(w.coerceAtLeast(size.height), size.height), cornerRadius = rad)
                }
                Text(
                    if (r.goalMet) stringResource(R.string.day_goal_met, hmText(r.goalMinutes * 60L))
                    else stringResource(R.string.day_goal_pct, hmText(r.goalMinutes * 60L), (r.goalFraction * 100).toInt()),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer,
                )
            }
        }
        if (r.slices.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Stat(stringResource(R.string.day_sessions), "${r.slices.size}", RoundedCornerShape(16.dp, 4.dp, 4.dp, 16.dp), Modifier.weight(1f))
            Stat(stringResource(R.string.day_longest), hmText(r.longestSec), RoundedCornerShape(4.dp), Modifier.weight(1f))
            Stat(stringResource(R.string.day_span), "${DayReport.clock(r.firstStart)}–${DayReport.clock(r.lastEnd)}", RoundedCornerShape(4.dp, 16.dp, 16.dp, 4.dp), Modifier.weight(1.4f))
        }
    }
}

@Composable
private fun Stat(label: String, value: String, shape: RoundedCornerShape, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.clip(shape).background(colors.surface.copy(alpha = 0.55f)).padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = MaterialTheme.typography.titleMedium, color = colors.onPrimaryContainer, maxLines = 1)
    }
}

/** 科目ごとの割合（1本の棒を科目の色で分け、下に一覧）。 */
@Composable
private fun BySubject(r: DayReport, appear: () -> Float, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val uncategorized = stringResource(R.string.uncategorized)
    val total = r.subjects.sumOf { it.sec }.coerceAtLeast(1L)
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainerLow).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column {
            Text(stringResource(R.string.day_by_subject), style = MaterialTheme.typography.titleMedium)
            Text("BY SUBJECT", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
        }
        val segColors = r.subjects.map { SubjectColors.color(it.colorKey, dark) }
        Canvas(Modifier.fillMaxWidth().height(20.dp)) {
            // 左から順に伸びる。区切りは2dp あけ、両端だけ丸くする
            val grow = EmphasizedDecelerate.transform(segment(appear(), 0.15f, 0.6f))
            val gap = 2.dp.toPx()
            val full = size.width - gap * (r.subjects.size - 1)
            var x = 0f
            val endX = size.width * grow
            r.subjects.forEachIndexed { i, s ->
                val w = full * s.sec / total
                val right = minOf(x + w, endX)
                if (right > x) {
                    val first = i == 0; val last = i == r.subjects.lastIndex
                    val big = CornerRadius(size.height / 2); val small = CornerRadius(3.dp.toPx())
                    val path = androidx.compose.ui.graphics.Path().apply {
                        addRoundRect(
                            androidx.compose.ui.geometry.RoundRect(
                                androidx.compose.ui.geometry.Rect(x, 0f, right, size.height),
                                topLeft = if (first) big else small, bottomLeft = if (first) big else small,
                                topRight = if (last) big else small, bottomRight = if (last) big else small,
                            ),
                        )
                    }
                    drawPath(path, segColors[i])
                }
                x += w + gap
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            r.subjects.forEach { s ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(SubjectColors.color(s.colorKey, dark)))
                    Text(s.name ?: uncategorized, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${(s.sec * 100 / total)}%", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                    Text(hmText(s.sec), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

/** 1時間の高さ。 */
private val HourHeight: Dp = 56.dp
/** 記録の札の高さ。 */
private val LabelHeight: Dp = 52.dp
private val LabelGap: Dp = 4.dp
/** 時刻の文字の幅と、道（轍）の位置・太さ。 */
private val AxisWidth: Dp = 44.dp
private val RailX: Dp = 56.dp
private val RailWidth: Dp = 14.dp
private val LabelX: Dp = 84.dp

/**
 * その日の轍。時刻を縦に並べ、勉強していた時間を道の上に科目の色で刻む。
 * 右に記録の札（科目、時刻、時間）を並べ、短い記録が重なるときは札を下へずらして、刻みと細い線でつなぐ。
 */
@Composable
private fun Timeline(r: DayReport, appear: () -> Float, onEdit: (SessionEntity) -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val uncategorized = stringResource(R.string.uncategorized)
    val startH = r.firstStart / 60
    val endH = maxOf((r.lastEnd + 59) / 60, startH + 1)
    fun y(min: Int): Dp = HourHeight * ((min - startH * 60) / 60f)
    // 札の位置（重ならないよう、前の札の下へずらす）
    val labelTops = ArrayList<Dp>(r.slices.size)
    r.slices.forEach { s ->
        val want = y(s.startMin)
        val prev = labelTops.lastOrNull()
        labelTops += if (prev == null) want else maxOf(want, prev + LabelHeight + LabelGap)
    }
    val bodyH = maxOf(y(endH * 60), (labelTops.lastOrNull() ?: 0.dp) + LabelHeight) + 8.dp
    val sliceColors = r.slices.map { SubjectColors.color(it.colorKey, dark) }
    val editCd = r.slices.map { s -> stringResource(R.string.day_edit_cd, s.subjectName ?: uncategorized, DayReport.clock(s.startMin)) }

    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainerLow).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(stringResource(R.string.day_timeline), style = MaterialTheme.typography.titleMedium)
            Text("TIMELINE", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
        }
        Box(Modifier.fillMaxWidth().height(bodyH)) {
            // 時刻の文字
            for (h in startH..endH) {
                Text(
                    "${h % 24}:00", Modifier.width(AxisWidth).offset(y = y(h * 60) - 8.dp),
                    style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant,
                )
            }
            val line = colors.outlineVariant
            val track = colors.surfaceContainerHighest
            Canvas(Modifier.matchParentSize()) {
                val hourPx = HourHeight.toPx()
                val top = 0f; val bottom = (endH - startH) * hourPx
                // 1時間ごとの細い点線
                val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()))
                for (h in startH..endH) {
                    val yy = (h - startH) * hourPx
                    drawLine(line, Offset(AxisWidth.toPx(), yy), Offset(size.width, yy), 1.dp.toPx(), pathEffect = dash)
                }
                // 道（轍）。上から下へ伸びる
                val grow = EmphasizedDecelerate.transform(segment(appear(), 0.2f, 0.7f))
                val rx = RailX.toPx(); val rw = RailWidth.toPx()
                val reach = top + (bottom - top) * grow
                drawRoundRect(track, Offset(rx, top), Size(rw, (reach - top).coerceAtLeast(0f)), CornerRadius(rw / 2))
                // 勉強していた時間を、科目の色で刻む（道が届いたところから出てくる）
                r.slices.forEachIndexed { i, s ->
                    val y0 = (s.startMin - startH * 60) / 60f * hourPx
                    val y1 = maxOf((s.endMin - startH * 60) / 60f * hourPx, y0 + 6.dp.toPx())
                    if (y0 < reach) {
                        val yEnd = minOf(y1, reach)
                        drawRoundRect(sliceColors[i], Offset(rx, y0), Size(rw, yEnd - y0), CornerRadius(rw / 2))
                    }
                    // 重ならないよう札を下へずらしたときだけ、刻みから札まで細い線でつなぐ
                    val shifted = labelTops[i].toPx() - y0
                    if (y0 < reach && shifted > 1.dp.toPx()) {
                        val from = Offset(rx + rw, (y0 + minOf(y1, reach)) / 2)
                        val to = Offset(LabelX.toPx(), labelTops[i].toPx() + LabelHeight.toPx() / 2)
                        val mid = Offset(rx + rw + 8.dp.toPx(), from.y)
                        val elbow = Offset(mid.x, to.y)
                        val c = sliceColors[i].copy(alpha = 0.7f)
                        drawLine(c, from, mid, 1.5.dp.toPx())
                        drawLine(c, mid, elbow, 1.5.dp.toPx())
                        drawLine(c, elbow, to, 1.5.dp.toPx())
                    }
                }
            }
            // 記録の札（押すと直せる）
            r.slices.forEachIndexed { i, s ->
                Row(
                    Modifier.offset(x = LabelX, y = labelTops[i]).padding(end = LabelX).fillMaxWidth().height(LabelHeight)
                        .graphicsLayer {
                            val t = EmphasizedDecelerate.transform(segment(appear(), 0.25f + 0.5f * (i.toFloat() / r.slices.size.coerceAtLeast(1)), 0.3f))
                            alpha = t; translationX = (1f - t) * 16.dp.toPx()
                        }
                        .clip(RoundedCornerShape(14.dp)).background(colors.surfaceContainer)
                        .clickable { onEdit(s.session) }
                        .semantics { contentDescription = editCd[i] }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.size(width = 4.dp, height = 28.dp).clip(CircleShape).background(sliceColors[i]))
                    Column(Modifier.weight(1f)) {
                        Text(s.subjectName ?: uncategorized, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${DayReport.clock(s.startMin)}–${DayReport.clock(s.endMin)}",
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1,
                        )
                    }
                    Text(hmText(s.session.durationSec), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

/** その日の記録を画像で共有するシート（お祝いの共有と同じ形）。 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DayShareSheet(report: DayReport, onDismiss: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var shape by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(me.m4sak1.wadachi.share.ShareShape.STORY) }
    // 2つの形を一度だけ作り、見本と共有の両方に使う
    val images = androidx.compose.runtime.remember(report) {
        me.m4sak1.wadachi.share.ShareShape.entries.associateWith { me.m4sak1.wadachi.share.DayShareImage.render(context, report, it) }
    }
    val text = stringResource(
        R.string.day_share_text,
        me.m4sak1.wadachi.ui.common.monthDay(report.date, me.m4sak1.wadachi.ui.common.currentLocale()), hmText(report.totalSec),
    )
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        me.m4sak1.wadachi.ui.celebrate.ShareSheetBody(text, shape, { shape = it }, images, Modifier.navigationBarsPadding())
    }
}
