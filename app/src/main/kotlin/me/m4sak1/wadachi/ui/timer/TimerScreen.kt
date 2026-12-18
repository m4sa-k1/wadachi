package me.m4sak1.wadachi.ui.timer

import me.m4sak1.wadachi.ui.common.Sym

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.delay
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.domain.timer.ActiveTimer
import me.m4sak1.wadachi.domain.timer.Phase
import me.m4sak1.wadachi.domain.timer.TimerMode
import me.m4sak1.wadachi.ui.common.clockText
import me.m4sak1.wadachi.ui.common.hmText
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

/** 計測中の画面（docs/spec.md §4.1、デザインキャンバスの Timer）。経過時間と一時停止・終了だけ。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    timer: ActiveTimer,
    subjects: List<SubjectEntity>,
    nowProvider: () -> Long,
    onBack: () -> Unit,
    onTogglePause: () -> Unit,
    onNextPhase: () -> Unit,
    onFinish: (save: Boolean, subjectId: String?, memo: String?, endAt: Long?) -> Unit,
    modifier: Modifier = Modifier,
    /** 止め忘れの通知の「時刻を直す」から開いたとき、終了時刻の選択を最初から開く。 */
    adjustSignal: Int = 0,
) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    BackHandler(onBack = onBack)
    val now by produceState(nowProvider(), timer) {
        while (true) { value = nowProvider(); delay(250) }
    }
    var showFinish by remember { mutableStateOf(false) }
    var endAt by remember { mutableStateOf<Long?>(null) }
    var pickEnd by remember { mutableStateOf(false) }
    var endError by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(adjustSignal) { if (adjustSignal > 0) { showFinish = true; pickEnd = true } }
    val subject = subjects.firstOrNull { it.id == timer.subjectId }
    val pomodoro = timer.mode == TimerMode.POMODORO
    val remaining = timer.remainingMs(now)
    val shownMs = remaining ?: timer.focusMs(now)
    val progress = if (pomodoro) {
        val d = timer.phaseDurationMs ?: 1L
        (timer.phaseElapsedMs(now).toFloat() / d).coerceIn(0f, 1f)
    } else (timer.focusMs(now) % 60_000L) / 60_000f
    val title = when {
        timer.awaitingNext -> if (timer.phase == Phase.FOCUS) "集中が終わりました" else "休憩が終わりました"
        timer.isPaused -> "一時停止中"
        timer.phase == Phase.FOCUS -> "集中しています"
        else -> "休憩しています"
    }

    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 840
    val topBar: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(
                onClick = onBack, modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.iconButtonColors(containerColor = colors.surfaceContainer, contentColor = colors.onSurfaceVariant),
            ) { Icon(Sym.KeyboardArrowDown, contentDescription = "ホームに戻る（計測は続きます）") }
            Row(
                Modifier.height(40.dp).clip(CircleShape).background(colors.primaryContainer).padding(start = 14.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(SubjectColors.color(subject?.colorKey ?: SubjectColors.DEFAULT_KEY, dark)))
                Text(subject?.name ?: "科目なし", style = MaterialTheme.typography.titleSmall, color = colors.onPrimaryContainer)
            }
            Spacer(Modifier.width(48.dp))
        }
    }
    val titleText: @Composable () -> Unit = {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp))

    }
    val circle: @Composable () -> Unit = {
        Box(Modifier.size(if (wide) 400.dp else 340.dp), contentAlignment = Alignment.Center) {
            CircularWavyProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = colors.primary, trackColor = colors.surfaceContainerHighest,
            )
            Text(
                clockText(shownMs),
                style = WadachiTheme.text.hero.copy(fontSize = 72.sp, lineHeight = 76.sp),
                color = colors.onPrimaryContainer,
                modifier = Modifier.semantics {
                    contentDescription = if (pomodoro) "残り${clockText(shownMs)}" else "経過${clockText(shownMs)}"
                },
            )
        }

    }
    val info: @Composable () -> Unit = {
        Column(Modifier.padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (pomodoro) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics { contentDescription = "${timer.plan.sets}セット中${timer.setIndex}セット目" }) {
                    for (i in 1..timer.plan.sets) {
                        val done = i < timer.setIndex || (i == timer.setIndex && timer.phase != Phase.FOCUS)
                        Box(
                            Modifier.size(20.dp).clip(CircleShape)
                                .background(if (done || i == timer.setIndex) colors.primary else colors.surfaceContainerHighest)
                                .let { if (!done && i == timer.setIndex) it.background(colors.primaryContainer) else it },
                        )
                    }
                }
            }
            Text(
                buildString {
                    if (pomodoro) append(nextText(timer)).append(" · ")
                    append("この計測 ").append(hmText(timer.focusMs(now) / 1000))
                },
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            )
        }

    }
    val controls: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().height(80.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                Modifier.width(92.dp).fillMaxSize().clip(RoundedCornerShape(40.dp, 16.dp, 16.dp, 40.dp))
                    .background(colors.surfaceContainerHigh).clickable { showFinish = true }
                    .semantics { contentDescription = "終了して保存する" },
                contentAlignment = Alignment.Center,
            ) { Icon(Sym.Stop, null, Modifier.size(30.dp)) }
            Row(
                Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(16.dp)).background(colors.primary)
                    .clickable { if (timer.awaitingNext) onNextPhase() else onTogglePause() },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                val (icon, label) = when {
                    timer.awaitingNext -> Sym.PlayArrow to (if (timer.phase == Phase.FOCUS) "休憩を始める" else "集中を始める")
                    timer.isPaused -> Sym.PlayArrow to "再開"
                    else -> Sym.Pause to "一時停止"
                }
                Icon(icon, null, Modifier.size(34.dp), tint = colors.onPrimary)
                Spacer(Modifier.width(10.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, color = colors.onPrimary)
            }
            Box(
                Modifier.width(92.dp).fillMaxSize().clip(RoundedCornerShape(16.dp, 40.dp, 40.dp, 16.dp))
                    .background(if (pomodoro) colors.surfaceContainerHigh else colors.surfaceContainerLow)
                    .clickable(enabled = pomodoro, onClick = onNextPhase)
                    .semantics { contentDescription = if (timer.phase == Phase.FOCUS) "休憩へ進む" else "集中へ進む" },
                contentAlignment = Alignment.Center,
            ) { if (pomodoro) Icon(Sym.SkipNext, null, Modifier.size(30.dp)) }
        }
    }
    if (wide) {
        // 広い画面: 左に大きなタイマー、右に科目・セットの進み・操作
        Row(modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 20.dp, bottom = 32.dp), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Box(Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) { circle() }
            Column(Modifier.weight(1f).fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                topBar(); titleText(); info()
                Spacer(Modifier.weight(1f))
                controls()
            }
        }
    } else {
        Column(modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 20.dp, bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            topBar(); titleText()
            Spacer(Modifier.height(44.dp)); circle()
            info()
            Spacer(Modifier.weight(1f))
            controls()
        }
    }

    if (showFinish) FinishDialog(
        focusSec = timer.focusMs(endAt ?: now) / 1000,
        subjects = subjects, initialSubjectId = timer.subjectId,
        endAt = endAt, endError = endError,
        onPickEnd = { pickEnd = true },
        onDismiss = { showFinish = false; endAt = null; endError = false },
        onSave = { sid, memo -> showFinish = false; onFinish(true, sid, memo, endAt) },
        onDiscard = { showFinish = false; onFinish(false, null, null, null) },
    )
    if (pickEnd) {
        val zone = java.time.ZoneId.systemDefault()
        val cur = java.time.Instant.ofEpochMilli(endAt ?: now).atZone(zone).toLocalTime()
        me.m4sak1.wadachi.ui.log.TimeDialog(
            title = "終了時刻", initial = cur.hour * 60 + cur.minute,
            onDismiss = { pickEnd = false },
            onOk = { minute ->
                pickEnd = false
                // いちばん近い過去の、その時刻にする
                var c = java.time.LocalDate.now(zone).atTime(minute / 60, minute % 60).atZone(zone).toInstant().toEpochMilli()
                if (c > now) c -= 24 * 3_600_000L
                if (c <= timer.startedAt) endError = true else { endAt = c; endError = false }
            },
        )
    }
}

private fun nextText(t: ActiveTimer): String = when {
    t.phase == Phase.FOCUS -> "次は ${if (t.setIndex >= t.plan.sets) t.plan.longBreakMinutes else t.plan.shortBreakMinutes}分 の休憩"
    else -> "次は ${t.plan.focusMinutes}分 の集中"
}

/** 終了のダイアログ。メモ（任意）と、科目が未選択なら選択。1分未満は保存するか確かめる（§3 F1）。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinishDialog(
    focusSec: Long,
    subjects: List<SubjectEntity>,
    initialSubjectId: String?,
    endAt: Long?,
    endError: Boolean,
    onPickEnd: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String?, String?) -> Unit,
    onDiscard: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var subjectId by remember { mutableStateOf(initialSubjectId) }
    var memo by remember { mutableStateOf("") }
    val short = focusSec < 60
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (short) "1分未満ですが、保存しますか？" else "この記録を保存しますか？") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(hmText(focusSec).let { if (focusSec < 60) "${focusSec}秒" else it }, style = MaterialTheme.typography.headlineSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        endAt?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalTime().let { t -> "終了 %d:%02d".format(t.hour, t.minute) } } ?: "いま終える",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f),
                    )
                    TextButton(onPickEnd) { Text("終了時刻を直す") }
                }
                if (endError) Text("開始より前の時刻は選べません", style = MaterialTheme.typography.bodySmall, color = colors.error)
                if (initialSubjectId == null && subjects.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        subjects.forEach { s ->
                            val on = s.id == subjectId
                            Text(
                                s.name, style = MaterialTheme.typography.labelLarge,
                                color = if (on) colors.onPrimaryContainer else colors.onSurface,
                                modifier = Modifier.clip(CircleShape)
                                    .background(if (on) colors.primaryContainer else colors.surfaceContainerHigh)
                                    .clickable { subjectId = if (on) null else s.id }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(memo, { memo = it }, label = { Text("メモ（任意）") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { TextButton({ onSave(subjectId, memo.ifBlank { null }) }) { Text("保存する") } },
        dismissButton = {
            Row {
                TextButton(onDiscard) { Text("捨てる") }
                TextButton(onDismiss) { Text("続ける") }
            }
        },
    )
}
