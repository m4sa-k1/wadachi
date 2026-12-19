package me.m4sak1.wadachi.ui.log

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import me.m4sak1.wadachi.ui.common.Sym

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import me.m4sak1.wadachi.ui.common.notice
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SessionSource
import me.m4sak1.wadachi.ui.common.hmText
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

/** Log（記録の一覧）。docs/spec.md §4.2、デザインキャンバスの Log。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
    vm: LogViewModel = hiltViewModel(),
) {
    val msgRecorded = stringResource(R.string.n_recorded)
    val msgSaved = stringResource(R.string.n_saved)
    val msgDeleted = stringResource(R.string.n_deleted)
    val msgUndo = stringResource(R.string.undo)
    val st by vm.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var menuOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<SessionEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    var jump by remember { mutableStateOf(false) }
    // 開いている日（その日の記録と分析）。null は一覧
    var openDay by remember { mutableStateOf<LocalDate?>(null) }
    var shareDay by remember { mutableStateOf<DayReport?>(null) }

    val widthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val reduceMotionValue = me.m4sak1.wadachi.ui.theme.reduceMotion()
    val wide = widthDp >= 840
    // その日の画面は、戻るで一覧に戻る（編集を開いているときは、先に編集を閉じる）
    androidx.activity.compose.BackHandler(enabled = openDay != null) { openDay = null }
    // 広い画面で右に出している編集は、戻るで閉じる（狭い画面はシートが自分で閉じる）
    androidx.activity.compose.BackHandler(enabled = wide && (adding || editing != null)) { adding = false; editing = null }
    Row(modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxSize()) {
        val topBar = me.m4sak1.wadachi.ui.common.topInset()
        val bottomBar = me.m4sak1.wadachi.ui.common.bottomInset()
        androidx.compose.animation.AnimatedContent(
            targetState = openDay,
            transitionSpec = {
                // 日を開くときは右から入り、戻るときは右へ抜ける（設定の画面と同じ向き）
                val reduce = reduceMotionValue
                if (reduce) androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(150)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150))
                else {
                    val forward = targetState != null
                    val sign = if (forward) 1 else -1
                    val slide = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(320, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f))
                    (androidx.compose.animation.slideInHorizontally(slide) { sign * it / 6 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220, 60))) togetherWith
                        (androidx.compose.animation.slideOutHorizontally(slide) { -sign * it / 6 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)))
                }
            },
            label = "logDay",
        ) { day ->
        if (day != null) {
            val report = DayReport.of(day, st.allByDay[day].orEmpty(), st.allSubjects, st.dailyGoalMinutes)
            DayScreen(
                report, st.today, onBack = { openDay = null }, onEdit = { adding = false; editing = it }, onShare = { shareDay = report },
                modifier = Modifier.padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = topBar, bottom = (if (widthDp >= 600) 32.dp else 200.dp) + bottomBar),
            )
        } else {
        Column(Modifier.fillMaxSize().padding(top = topBar).padding(horizontal = 16.dp)) {
            Row(
                Modifier.fillMaxWidth().height(64.dp).padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("LOG", style = WadachiTheme.text.screenTitle)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tint = IconButtonDefaults.iconButtonColors(containerColor = colors.surfaceContainer, contentColor = colors.onSurfaceVariant)
                    IconButton({ jump = true }, enabled = st.groups.isNotEmpty(), colors = tint) { Icon(Sym.CalendarMonth, stringResource(R.string.log_jump_cd)) }
                    IconButton({ editing = null; adding = true }, colors = tint) { Icon(Sym.Add, stringResource(R.string.log_add_cd)) }
                }
            }

            if (!st.hasAny) {
                EmptyState(onStart = onStart, onAdd = { adding = true })
            } else {
                FilterRow(st, menuOpen, { menuOpen = !menuOpen }, { vm.setFilter(it); menuOpen = false })
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 12.dp, bottom = (if (widthDp >= 600) 32.dp else 200.dp) + bottomBar),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    if (st.groups.isEmpty()) item {
                        Text(stringResource(R.string.log_no_subject_records), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                    }
                    items(st.groups.size, key = { st.groups[it].date.toString() }) { gi ->
                        val g = st.groups[gi]
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                // 日付を押すと、その日の記録と分析を開く
                                val hasRecords = st.allByDay[g.date].orEmpty().isNotEmpty()
                                val openCd = stringResource(R.string.day_open_cd, me.m4sak1.wadachi.ui.common.monthDay(g.date, me.m4sak1.wadachi.ui.common.currentLocale()))
                                Row(
                                    Modifier.clip(RoundedCornerShape(12.dp))
                                        .then(if (hasRecords) Modifier.clickable { openDay = g.date }.semantics { contentDescription = openCd } else Modifier)
                                        .padding(start = 4.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(dayTitle(g.date, st.today), style = MaterialTheme.typography.titleMedium)
                                    Text("${g.date.monthValue}/${g.date.dayOfMonth}", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                                    if (hasRecords) Icon(Sym.ChevronRight, null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    // 目標に届いた日は、お祝いの画面をもう一度見られる
                                    if (g.goalMet) androidx.compose.material3.FilledTonalIconButton(
                                        onClick = { vm.showCelebration(g.date) },
                                        modifier = Modifier.size(32.dp),
                                        colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer,
                                        ),
                                    ) { Icon(Sym.Celebration, stringResource(R.string.log_cele_cd, me.m4sak1.wadachi.ui.common.monthDay(g.date, me.m4sak1.wadachi.ui.common.currentLocale())), Modifier.size(18.dp)) }
                                    Text(hmText(g.totalSec), style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant)
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (g.kind != DayKind.RECORDS) {
                                    LogRow(
                                        RoundedCornerShape(20.dp), colors.outline,
                                        stringResource(if (g.kind == DayKind.REST) R.string.rest_day else R.string.charm),
                                        stringResource(if (g.kind == DayKind.REST) R.string.rest_day_sub else R.string.charm_sub),
                                        "—", null,
                                    )
                                }
                                g.rows.forEachIndexed { i, r ->
                                    val subject = st.allSubjects[r.subjectId]
                                    val n = g.rows.size
                                    val shape = RoundedCornerShape(
                                        topStart = if (i == 0) 20.dp else 4.dp, topEnd = if (i == 0) 20.dp else 4.dp,
                                        bottomStart = if (i == n - 1) 20.dp else 4.dp, bottomEnd = if (i == n - 1) 20.dp else 4.dp,
                                    )
                                    LogRow(
                                        shape, SubjectColors.color(subject?.colorKey, dark),
                                        subject?.name ?: stringResource(R.string.uncategorized),
                                        sessionMeta(r) + if (subject == null) stringResource(R.string.add_subject_hint) else "",
                                        hmText(r.durationSec), { adding = false; editing = r }, r.source,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        }
        me.m4sak1.wadachi.ui.common.NoticeHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = if (widthDp >= 600) 24.dp + bottomBar else me.m4sak1.wadachi.ui.NoticeAboveBlur, start = 16.dp, end = 16.dp))
    }
    if (wide) Box(
        Modifier.weight(1f).fillMaxSize().padding(top = 12.dp + me.m4sak1.wadachi.ui.common.topInset(), end = 16.dp, bottom = 24.dp + me.m4sak1.wadachi.ui.common.bottomInset())
            .clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainerLow),
    ) {
        val r = editing
        if (adding || r != null) {
            androidx.compose.runtime.key(if (adding) "add" else r?.id) {
                Box(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    EditSheet(
                        existing = if (adding) null else r, subjects = st.subjects, defaultDate = st.today, inline = true,
                        onDismiss = { adding = false; editing = null },
                        onSave = { sid, s, e, d, memo ->
                            val wasAdding = adding
                            if (adding) vm.addManual(sid, s, e, memo) else if (r != null) vm.saveEdit(r.id, sid, s, e, d, memo)
                            adding = false; editing = null
                            scope.launch { snackbar.notice(if (wasAdding) msgRecorded else msgSaved) }
                        },
                        onDelete = if (adding || r == null) null else ({
                            vm.delete(r.id); editing = null
                            scope.launch {
                                val res = snackbar.notice(msgDeleted, Sym.Delete, msgUndo)
                                if (res == SnackbarResult.ActionPerformed) vm.undoDelete(r.id)
                            }
                        }),
                    )
                }
            }
        } else {
            Text(stringResource(R.string.log_select_hint), Modifier.align(Alignment.Center), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
    }

    if (adding && !wide) EditSheet(
        existing = null, subjects = st.subjects, defaultDate = st.today,
        onDismiss = { adding = false },
        onSave = { sid, s, e, _, memo -> vm.addManual(sid, s, e, memo); adding = false; scope.launch { snackbar.notice(msgRecorded) } },
    )
    editing?.takeIf { !wide }?.let { r ->
        EditSheet(
            existing = r, subjects = st.subjects, defaultDate = st.today,
            onDismiss = { editing = null },
            onSave = { sid, s, e, d, memo -> vm.saveEdit(r.id, sid, s, e, d, memo); editing = null; scope.launch { snackbar.notice(msgSaved) } },
            onDelete = {
                vm.delete(r.id); editing = null
                scope.launch {
                    val res = snackbar.notice(msgDeleted, Sym.Delete, msgUndo)
                    if (res == SnackbarResult.ActionPerformed) vm.undoDelete(r.id)
                }
            },
        )
    }
    shareDay?.let { r -> DayShareSheet(r) { shareDay = null } }
    if (jump) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { jump = false },
            confirmButton = {
                TextButton({
                    val picked = state.selectedDateMillis?.let { Instant.ofEpochMilli(it).atZone(ZoneId.of("UTC")).toLocalDate() }
                    jump = false
                    if (picked != null) {
                        // いちばん近い日（記録のある日）へ移動する
                        val idx = st.groups.indices.minByOrNull { kotlin.math.abs(st.groups[it].date.toEpochDay() - picked.toEpochDay()) }
                        if (idx != null) scope.launch { listState.animateScrollToItem(idx) }
                    }
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton({ jump = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun dayTitle(d: LocalDate, today: LocalDate): String = when (d) {
    today -> stringResource(R.string.today)
    today.minusDays(1) -> stringResource(R.string.yesterday)
    else -> d.dayOfWeek.getDisplayName(TextStyle.FULL, me.m4sak1.wadachi.ui.common.currentLocale())
}

@Composable
private fun sessionMeta(s: SessionEntity): String {
    val zone = ZoneId.systemDefault()
    fun t(ms: Long): String = LocalTime.ofInstant(Instant.ofEpochMilli(ms), zone).let { "%d:%02d".format(it.hour, it.minute) }
    return when (s.source) {
        SessionSource.MANUAL -> stringResource(R.string.manual_input)
        SessionSource.POMODORO -> stringResource(R.string.pomodoro) + " · " + (if (s.completedSets != null && s.completedSets > 0) stringResource(R.string.sets_n, s.completedSets) + " · " else "") + "${t(s.startedAt)}–${t(s.endedAt)}"
        SessionSource.STOPWATCH -> stringResource(R.string.stopwatch) + " · ${t(s.startedAt)}–${t(s.endedAt)}"
    }
}

@Composable
private fun LogRow(shape: RoundedCornerShape, color: Color, name: String, meta: String, time: String, onClick: (() -> Unit)?, source: SessionSource? = null) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clip(shape).background(colors.surfaceContainerLow)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        me.m4sak1.wadachi.ui.common.SessionBadge(color, source)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Text(time, style = MaterialTheme.typography.titleMedium)
    }
}

/** 「すべて」と「科目」をつないだボタン。科目を押すと、独自のメニューが開く。 */
@Composable
private fun FilterRow(st: LogState, open: Boolean, onToggle: () -> Unit, onPick: (String?) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val selName = when (st.filter) {
        null -> null
        FILTER_NONE -> stringResource(R.string.uncategorized)
        else -> st.allSubjects[st.filter]?.name
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            val allOn = st.filter == null
            Box(
                Modifier.height(48.dp).clip(RoundedCornerShape(24.dp, 10.dp, 10.dp, 24.dp))
                    .background(if (allOn) colors.primary else colors.surfaceContainerHigh)
                    .clickable { onPick(null) }.padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.all), style = MaterialTheme.typography.labelLarge, color = if (allOn) colors.onPrimary else colors.onSurface) }
            Box {
            Row(
                Modifier.height(48.dp).clip(if (open) CircleShape else RoundedCornerShape(10.dp, 24.dp, 24.dp, 10.dp))
                    .background(if (!allOn) colors.primary else if (open) colors.primaryContainer else colors.surfaceContainerHigh)
                    .clickable(onClick = onToggle).padding(start = 22.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val fg = if (!allOn) colors.onPrimary else if (open) colors.onPrimaryContainer else colors.onSurface
                Text(selName ?: stringResource(R.string.subject), style = MaterialTheme.typography.labelLarge, color = fg)
                val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, androidx.compose.animation.core.tween(200), label = "chevron")
                Icon(Sym.ExpandMore, null, Modifier.size(20.dp).rotate(turn), tint = fg)
            }
            // 開く・閉じる動きのあいだも出しておくため、表示の状態を別に持つ
            val menuState = androidx.compose.runtime.remember { androidx.compose.animation.core.MutableTransitionState(false) }
            menuState.targetState = open
            if (menuState.currentState || menuState.targetState) androidx.compose.ui.window.Popup(
                popupPositionProvider = with(androidx.compose.ui.platform.LocalDensity.current) {
                    val px = Triple(8.dp.roundToPx(), 16.dp.roundToPx(), 12.dp.roundToPx())
                    androidx.compose.runtime.remember(px) { BelowAnchor(px.first, px.second, px.third) }
                },
                // 閉じる動きのあいだに外を押しても、開き直さない
                onDismissRequest = { if (open) onToggle() },
                properties = androidx.compose.ui.window.PopupProperties(focusable = true),
            ) {
                // 浮かぶメニュー（デザインの Log の科目メニュー）。ボタンのすぐ下に出し、下の内容は動かさない
                androidx.compose.animation.AnimatedVisibility(
                    visibleState = menuState,
                    enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) +
                        androidx.compose.animation.scaleIn(
                            androidx.compose.animation.core.spring(0.8f, 600f), initialScale = 0.85f,
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f),
                        ),
                    exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) +
                        androidx.compose.animation.scaleOut(
                            androidx.compose.animation.core.tween(120), targetScale = 0.92f,
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f),
                        ),
                ) {
                Column(
                    // 影が切れないよう、まわりに12dp の余白を取る（位置はその分ずらす）
                    Modifier.padding(12.dp).width(232.dp).heightIn(max = 440.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MenuBlock(
                        RoundedCornerShape(24.dp, 24.dp, 8.dp, 8.dp),
                        st.totals.map { Triple(it.subject!!.id, it.subject.name, SubjectColors.color(it.subject.colorKey, dark)) to it.monthSec },
                        st.filter, onPick, Modifier.weight(1f, fill = false),
                    )
                    MenuBlock(
                        RoundedCornerShape(8.dp, 8.dp, 24.dp, 24.dp),
                        listOf(Triple(FILTER_NONE, stringResource(R.string.uncategorized), colors.outline) to st.uncategorizedSec),
                        st.filter, onPick,
                    )
                }
                }
            }
            }
        }
    }
}

@Composable
private fun MenuBlock(shape: RoundedCornerShape, items: List<Pair<Triple<String, String, Color>, Long>>, selected: String?, onPick: (String?) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    if (items.isEmpty()) return
    // 設計書は drop-shadow(0 6px 16px rgba(59,9,0,.16))。同じ色の記録の上に重なるので、影と細い縁で見分けられるようにする
    val shadowColor = Color(0xFF3B0900)
    Column(
        modifier.fillMaxWidth()
            .shadow(12.dp, shape, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(shape).background(colors.surfaceContainerLow)
            .border(1.dp, colors.outline.copy(alpha = 0.16f), shape)
            .verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { (info, sec) ->
            val (key, name, color) = info
            val on = key == selected
            Row(
                Modifier.fillMaxWidth().height(48.dp).clip(if (on) CircleShape else RoundedCornerShape(14.dp))
                    .background(if (on) colors.primaryContainer else Color.Transparent)
                    .clickable { onPick(key) }.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(color))
                Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (on) colors.onPrimaryContainer else colors.onSurface)
                Text(hmText(sec), style = MaterialTheme.typography.bodySmall, color = if (on) colors.onPrimaryContainer else colors.onSurfaceVariant)
                if (on) Icon(Sym.Check, null, Modifier.size(20.dp), tint = colors.onPrimaryContainer)
            }
        }
    }
}

/** 記録がないとき（顔文字）。 */
@Composable
private fun EmptyState(onStart: () -> Unit, onAdd: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.clip(RoundedCornerShape(40.dp)).background(colors.primaryContainer).padding(horizontal = 36.dp, vertical = 28.dp),
        ) { Text("(・ω・)", style = WadachiTheme.text.screenTitle.copy(fontSize = 40.sp), color = colors.onPrimaryContainer) }
        Text(stringResource(R.string.log_empty), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 24.dp))
        Text("NO RECORDS YET", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
        Text(
            stringResource(R.string.log_empty_desc),
            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp, start = 24.dp, end = 24.dp),
        )
        Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Button(onStart, shape = RoundedCornerShape(28.dp, 8.dp, 8.dp, 28.dp), modifier = Modifier.height(52.dp)) { Text(stringResource(R.string.start_timing)) }
            FilledTonalButton(onAdd, shape = RoundedCornerShape(8.dp, 28.dp, 28.dp, 8.dp), modifier = Modifier.height(52.dp)) {
                Icon(Sym.Edit, null, Modifier.size(18.dp)); Text(stringResource(R.string.add_by_hand), Modifier.padding(start = 8.dp))
            }
        }
    }
}

/**
 * ボタン（親）のすぐ下に出す。下に入りきらなければ上に出し、どちらも入らなければ画面の中に収める。
 * 中身のまわりの影の余白（[insetPx]）の分だけ、位置をずらす。
 */
private class BelowAnchor(private val gapPx: Int, private val marginPx: Int, private val insetPx: Int) : androidx.compose.ui.window.PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect,
        windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        popupContentSize: androidx.compose.ui.unit.IntSize,
    ): androidx.compose.ui.unit.IntOffset {
        val w = popupContentSize.width
        val h = popupContentSize.height
        val minX = marginPx - insetPx
        val maxX = (windowSize.width - w + insetPx - marginPx).coerceAtLeast(minX)
        val x = (anchorBounds.left - insetPx).coerceIn(minX, maxX)
        val below = anchorBounds.bottom + gapPx - insetPx
        val above = anchorBounds.top - gapPx - h + insetPx
        val y = when {
            below + h - insetPx <= windowSize.height - marginPx -> below
            above + insetPx >= marginPx -> above
            else -> (windowSize.height - marginPx - h + insetPx).coerceAtLeast(marginPx - insetPx)
        }
        return androidx.compose.ui.unit.IntOffset(x, y)
    }
}
