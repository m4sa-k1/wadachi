package me.m4sak1.wadachi.ui.log

import me.m4sak1.wadachi.ui.common.monthDayWeek
import me.m4sak1.wadachi.ui.common.appLocale
import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import me.m4sak1.wadachi.ui.common.Sym

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import me.m4sak1.wadachi.data.db.SessionEntity
import me.m4sak1.wadachi.data.db.SessionSource
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.ui.common.RotaryDial
import me.m4sak1.wadachi.ui.common.eyebrowDate
import me.m4sak1.wadachi.ui.common.hm
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

/**
 * 記録の編集と、手動での追加（docs/spec.md §3 F3、§5.3）。[existing] が null なら追加。
 * 時間を変えたときの長さは、開始から終了までにする（ポモドーロの休憩は、変えたあとは含まれない）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditSheet(
    existing: SessionEntity?,
    subjects: List<SubjectEntity>,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (subjectId: String?, startedAt: Long, endedAt: Long, durationSec: Long, memo: String?) -> Unit,
    onDelete: (() -> Unit)? = null,
    /** true なら、シートにせず、置かれた場所にそのまま出す（タブレットの右のペイン）。 */
    inline: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val zone = ZoneId.systemDefault()
    val now = remember { System.currentTimeMillis() }

    var subjectId by remember { mutableStateOf(existing?.subjectId) }
    // 追加のときは、追加するその日（暦の日付）を既定にする
    val today = remember { LocalDate.now(zone) }
    var date by remember { mutableStateOf(existing?.let { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() } ?: today) }
    var startMin by remember {
        mutableStateOf(existing?.let { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalTime().let { t -> t.hour * 60 + t.minute } }
            ?: ((LocalTime.now(zone).hour - 1).coerceAtLeast(0) * 60))
    }
    var endMin by remember {
        mutableStateOf(existing?.let { Instant.ofEpochMilli(it.endedAt).atZone(zone).toLocalTime().let { t -> t.hour * 60 + t.minute } }
            ?: (startMin + 60).coerceAtMost(23 * 60 + 55))
    }
    var memo by remember { mutableStateOf(existing?.memo ?: "") }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf<Boolean?>(null) } // true=開始、false=終了
    var confirmDelete by remember { mutableStateOf(false) }

    fun ms(day: LocalDate, minute: Int): Long =
        LocalDateTime.of(day, LocalTime.of(minute / 60, minute % 60)).atZone(zone).toInstant().toEpochMilli()
    val startMs = ms(date, startMin)
    val endMs = ms(if (endMin <= startMin) date.plusDays(1) else date, endMin)
    val spanSec = (endMs - startMs) / 1000
    val timesChanged = existing == null ||
        startMs / 60_000 != existing.startedAt / 60_000 || endMs / 60_000 != existing.endedAt / 60_000
    val shownSec = if (timesChanged) spanSec else existing!!.durationSec
    val (h, m) = hm(shownSec)

    val body: @Composable () -> Unit = {
        Column(
            Modifier.then(if (inline) Modifier.padding(top = 20.dp) else Modifier.navigationBarsPadding()).padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(if (existing == null) R.string.edit_add_title else R.string.edit_title), style = MaterialTheme.typography.headlineSmall)
                    Text(if (existing == null) "ADD" else "EDIT · ${eyebrowDate(date)}", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                }
                if (existing != null && onDelete != null) {
                    IconButton(
                        { confirmDelete = true },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = colors.errorContainer, contentColor = colors.onErrorContainer),
                    ) { Icon(Sym.Delete, stringResource(R.string.edit_delete_cd)) }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.subject), style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { s ->
                        val on = s.id == subjectId
                        Row(
                            Modifier.height(44.dp).clip(CircleShape)
                                .background(if (on) colors.primaryContainer else colors.surfaceContainerHigh)
                                .clickable { subjectId = if (on) null else s.id }.padding(start = 14.dp, end = 18.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(SubjectColors.color(s.colorKey, dark)))
                            Text(s.name, style = MaterialTheme.typography.labelLarge, color = if (on) colors.onPrimaryContainer else colors.onSurface)
                        }
                    }
                }
            }

            // 設計書 Edit.dc.html の「時間」: 見出しと大きな時間を上下の中央でそろえ、数字と単位は文字の下の線（ベースライン）でそろえる
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(if (inline) colors.surfaceContainerLow else colors.background).padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(stringResource(R.string.time), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold))
                        Text("TIME", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                    }
                    val num = WadachiTheme.text.hero.copy(fontSize = 40.sp, lineHeight = 44.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = (-1).sp)
                    val cdHm = stringResource(R.string.duration_cd_hm, h.toInt(), m.toInt()); val cdM = stringResource(R.string.duration_cd_m, m.toInt())
                    val unit = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = if (h > 0) cdHm else cdM }) {
                        if (h > 0) {
                            Text("$h", Modifier.alignByBaseline(), style = num)
                            Text("h ", Modifier.alignByBaseline(), style = unit, color = colors.onSurfaceVariant)
                        }
                        Text(if (h > 0) "%02d".format(m) else "$m", Modifier.alignByBaseline(), style = num)
                        Text("m", Modifier.alignByBaseline(), style = unit, color = colors.onSurfaceVariant)
                    }
                }
                if (existing == null) {
                    // 何日の記録か。押すと日付を選べる（既定は追加する日）
                    DateButton(date, today) { pickDate = true }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TimeButton(stringResource(R.string.start), startMin, RoundedCornerShape(24.dp, 10.dp, 10.dp, 24.dp), Modifier.weight(1f)) { pickTime = true }
                    TimeButton(stringResource(R.string.end), endMin, RoundedCornerShape(10.dp, 24.dp, 24.dp, 10.dp), Modifier.weight(1f)) { pickTime = false }
                }
                if (existing?.source == SessionSource.POMODORO && !timesChanged) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Sym.Timer, null, Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                        Text(stringResource(R.string.edit_pomodoro_note), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }

            OutlinedTextField(memo, { memo = it }, label = { Text(stringResource(R.string.memo)) }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = {
                    onSave(subjectId, startMs, endMs, shownSec, memo.ifBlank { null })
                },
                enabled = shownSec > 0,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(stringResource(R.string.save)) }
        }
    }
    if (inline) body() else ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerLow,
    ) { body() }

    pickTime?.let { isStart ->
        TimeDialog(
            title = stringResource(if (isStart) R.string.start_time else R.string.end_time),
            initial = if (isStart) startMin else endMin,
            onDismiss = { pickTime = null },
            onOk = { v -> if (isStart) startMin = v else endMin = v; pickTime = null },
        )
    }
    if (pickDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneId.of("UTC")).toLocalDate() }
                    pickDate = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton({ pickDate = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state) }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(stringResource(R.string.edit_delete_confirm)) },
        confirmButton = { TextButton({ confirmDelete = false; onDelete?.invoke() }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.stop)) } },
    )
}

@Composable
private fun DateButton(date: LocalDate, today: LocalDate, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val locale = androidx.compose.ui.platform.LocalContext.current.appLocale
    val rel = when (date) { today -> stringResource(R.string.today); today.minusDays(1) -> stringResource(R.string.yesterday); else -> null }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colors.surfaceContainerHigh)
            .clickable(onClickLabel = stringResource(R.string.change_date), onClick = onClick).padding(vertical = 12.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(Sym.CalendarMonth, null, tint = colors.primary)
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.date), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(monthDayWeek(date, locale), style = MaterialTheme.typography.titleLarge)
                if (rel != null) Text(rel, Modifier.clip(CircleShape).background(colors.primaryContainer).padding(horizontal = 10.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer)
            }
        }
        Icon(Sym.Edit, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun TimeButton(label: String, minute: Int, shape: RoundedCornerShape, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.clip(shape).background(colors.surfaceContainerHigh).clickable(onClick = onClick).padding(vertical = 12.dp, horizontal = 16.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Text("%d:%02d".format(minute / 60, minute % 60), style = MaterialTheme.typography.headlineSmall)
    }
}

/**
 * 何時何分の時刻を選ぶ（時計の形。24時間・1分単位）。時は内と外の2重の文字盤（外が0〜11時、内が12〜23時）。
 * 時の数字と分の数字を押して切り替え、時計の針を回して選ぶ。
 * [initial] と結果は 0時からの分。
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(title: String, initial: Int, onDismiss: () -> Unit, onOk: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val m = ((initial % 1440) + 1440) % 1440
    val state = androidx.compose.material3.rememberTimePickerState(initialHour = m / 60, initialMinute = m % 60, is24Hour = true)
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        androidx.compose.material3.Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerHigh) {
            Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                // アプリの displayLarge（96sp）のままだと時刻の数字が枠からはみ出すので、この画面だけ M3 の標準の大きさにする
                val type = MaterialTheme.typography
                MaterialTheme(typography = type.copy(displayLarge = type.displayLarge.copy(fontSize = 57.sp, lineHeight = 64.sp, letterSpacing = 0.sp))) {
                androidx.compose.material3.TimePicker(
                    state = state,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally),
                    colors = androidx.compose.material3.TimePickerDefaults.colors(
                        clockDialColor = colors.surfaceContainerHighest,
                        selectorColor = colors.primary,
                        containerColor = colors.surfaceContainerHigh,
                        timeSelectorSelectedContainerColor = colors.primaryContainer,
                    ),
                )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onDismiss) { Text(stringResource(R.string.cancel)) }
                    TextButton({ onOk(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.ok)) }
                }
            }
        }
    }
}
