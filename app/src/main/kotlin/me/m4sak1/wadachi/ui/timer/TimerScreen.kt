package me.m4sak1.wadachi.ui.timer

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import me.m4sak1.wadachi.ui.common.Sym

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
    todaySavedSec: Long = 0,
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
    val timeCd = stringResource(if (pomodoro) R.string.tm_left_cd else R.string.tm_elapsed_cd)
    val setsCd = stringResource(R.string.tm_sets_cd, timer.plan.sets, timer.setIndex)
    val next = if (pomodoro) nextText(timer) else ""
    val todayPrefix = stringResource(R.string.today_total_prefix)
    val finishCd = stringResource(R.string.tm_finish_save_cd)
    val skipCd = stringResource(if (timer.phase == Phase.FOCUS) R.string.tm_to_break_cd else R.string.tm_to_focus_cd)
    val title = when {
        timer.awaitingNext -> stringResource(if (timer.phase == Phase.FOCUS) R.string.tm_focus_done else R.string.tm_break_done)
        timer.isPaused -> stringResource(R.string.paused)
        timer.phase == Phase.FOCUS -> stringResource(R.string.tm_focusing)
        else -> stringResource(R.string.tm_breaking)
    }

    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 840
    val topBar: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(
                onClick = onBack, modifier = Modifier.size(48.dp),
                colors = IconButtonDefaults.iconButtonColors(containerColor = colors.surfaceContainer, contentColor = colors.onSurfaceVariant),
            ) { Icon(Sym.KeyboardArrowDown, contentDescription = stringResource(R.string.tm_home_cd)) }
            Row(
                Modifier.height(40.dp).clip(CircleShape).background(colors.primaryContainer).padding(start = 14.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(SubjectColors.color(subject?.colorKey ?: SubjectColors.DEFAULT_KEY, dark)))
                Text(subject?.name ?: stringResource(R.string.no_subject), style = MaterialTheme.typography.titleSmall, color = colors.onPrimaryContainer)
            }
            Spacer(Modifier.width(48.dp))
        }
    }
    val titleText: @Composable () -> Unit = {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp))

    }
    val calm = timer.isPaused || timer.awaitingNext
    // 動きを減らすときは、波を立てない
    val waveAmp by androidx.compose.animation.core.animateFloatAsState(if (calm || me.m4sak1.wadachi.ui.theme.reduceMotion()) 0f else 4f, androidx.compose.animation.core.tween(500), label = "waveAmp")
    val infinite = androidx.compose.animation.core.rememberInfiniteTransition(label = "timerRing")
    // 波は流れて見える速さで進む（1.6秒で1波長ぶん。実機で遅すぎると指摘があり、9秒から速めた）。クッキーは60秒で1周する
    val wavePhase by infinite.animateFloat(
        0f, (2 * Math.PI).toFloat(),
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1600, easing = androidx.compose.animation.core.LinearEasing)),
        label = "wavePhase",
    )
    val spin by infinite.animateFloat(
        0f, 360f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(60000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "spin",
    )
    val ringColor = colors.primary
    val trackColor = colors.surfaceContainerHighest
    val cookieColor = colors.primaryContainer
    val circle: @Composable () -> Unit = {
        Box(Modifier.size(if (wide) 400.dp else 340.dp), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val sc = size.width / 340f
                val cx = size.width / 2; val cy = size.height / 2
                val r = 158f * sc
                val strokePx = 10f * sc
                val start = -Math.PI / 2
                val end = start + progress * 2 * Math.PI
                val gap = 0.12
                val tr = androidx.compose.ui.graphics.drawscope.Stroke(strokePx, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                // ストップウォッチは終わりがないので、進みの波は出さず、外周は1本の静かな輪にする
                if (!pomodoro) {
                    drawCircle(trackColor, r, androidx.compose.ui.geometry.Offset(cx, cy), style = tr)
                }
                // 残りの道
                if (pomodoro && progress < 0.97f) {
                    val a0 = end + gap; val a1 = start + 2 * Math.PI - gap
                    drawArc(
                        trackColor, Math.toDegrees(a0).toFloat(), Math.toDegrees(a1 - a0).toFloat(), false,
                        androidx.compose.ui.geometry.Offset(cx - r, cy - r), androidx.compose.ui.geometry.Size(2 * r, 2 * r), style = tr,
                    )
                }
                // 進んだ道（波。ポモドーロだけ）。進みが小さくても、はじめから波打つ
                if (pomodoro) {
                val n = (400 * progress).toInt().coerceAtLeast(2)
                val path = androidx.compose.ui.graphics.Path()
                for (i in 0..n) {
                    val t = start + (end - start) * (i.toDouble() / n)
                    val rr = r + waveAmp * sc * Math.sin((t - start) * 36 - wavePhase)
                    val x = (cx + rr * Math.cos(t)).toFloat(); val y = (cy + rr * Math.sin(t)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, ringColor, style = androidx.compose.ui.graphics.drawscope.Stroke(strokePx, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
                // 真ん中のクッキー形（9つの丸い出っ張り）
                rotate(spin, androidx.compose.ui.geometry.Offset(cx, cy)) {
                    val cookie = androidx.compose.ui.graphics.Path()
                    val steps = 270
                    for (i in 0..steps) {
                        val t = i.toDouble() / steps * 2 * Math.PI
                        val rr = (128 + 9 * Math.cos(9 * t)) * sc
                        val x = (cx + rr * Math.cos(t)).toFloat(); val y = (cy + rr * Math.sin(t)).toFloat()
                        if (i == 0) cookie.moveTo(x, y) else cookie.lineTo(x, y)
                    }
                    cookie.close()
                    drawPath(cookie, cookieColor)
                }
            }
            Text(
                clockText(shownMs),
                style = WadachiTheme.text.hero.copy(fontSize = 72.sp, lineHeight = 76.sp),
                color = colors.onPrimaryContainer,
                modifier = Modifier.semantics {
                    contentDescription = timeCd.format(clockText(shownMs))
                },
            )
        }

    }
    val info: @Composable () -> Unit = {
        Column(Modifier.padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (pomodoro) {
                // セットの進み（設計書 Timer.dc.html）: 6つの丸い出っ張りの小さなクッキー形。
                // 済んだセットは塗り、今のセットは薄い色に縁取り、これからのセットは灰色
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics { contentDescription = setsCd }) {
                    for (i in 1..timer.plan.sets) {
                        val done = i < timer.setIndex || (i == timer.setIndex && timer.phase != Phase.FOCUS)
                        val current = !done && i == timer.setIndex
                        val fill = when { done -> colors.primary; current -> colors.primaryContainer; else -> colors.surfaceContainerHighest }
                        val stroke = if (done || current) colors.primary else colors.surfaceContainerHighest
                        androidx.compose.foundation.Canvas(Modifier.size(28.dp)) {
                            val u = size.width / 28f
                            val path = androidx.compose.ui.graphics.Path()
                            val steps = 60
                            for (k in 0..steps) {
                                val t = k.toDouble() / steps * 2 * Math.PI
                                val rr = (11 + 2 * Math.cos(6 * t)) * u
                                val x = (14 * u + rr * Math.cos(t)).toFloat(); val y = (14 * u + rr * Math.sin(t)).toFloat()
                                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            path.close()
                            drawPath(path, fill)
                            drawPath(path, stroke, style = androidx.compose.ui.graphics.drawscope.Stroke(2 * u))
                        }
                    }
                }
            }
            // 「次は 5分 の休憩 · 今日の合計 2h 36m」（設計書どおり。合計は保存済みの分に、この計測の分を足す）
            val todayText = hmText(todaySavedSec + timer.focusMs(now) / 1000)
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    if (pomodoro) { append(next); append(" · ") }
                    // 見出しと時間のあいだは、ここで空白を入れる（文字の資源の末尾の空白は、ビルドで消える）
                    append(todayPrefix.trim()); append(" ")
                    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = colors.onSurface))
                    append(todayText)
                    pop()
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
                    .semantics { contentDescription = finishCd },
                contentAlignment = Alignment.Center,
            ) { Icon(Sym.Stop, null, Modifier.size(30.dp)) }
            Row(
                Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(16.dp)).background(colors.primary)
                    .clickable { if (timer.awaitingNext) onNextPhase() else onTogglePause() },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                val (icon, label) = when {
                    timer.awaitingNext -> Sym.PlayArrow to stringResource(if (timer.phase == Phase.FOCUS) R.string.n_start_break else R.string.n_start_focus)
                    timer.isPaused -> Sym.PlayArrow to stringResource(R.string.resume)
                    else -> Sym.Pause to stringResource(R.string.pause)
                }
                Icon(icon, null, Modifier.size(34.dp), tint = colors.onPrimary)
                Spacer(Modifier.width(10.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, color = colors.onPrimary)
            }
            Box(
                Modifier.width(92.dp).fillMaxSize().clip(RoundedCornerShape(16.dp, 40.dp, 40.dp, 16.dp))
                    .background(if (pomodoro) colors.surfaceContainerHigh else colors.surfaceContainerLow)
                    .clickable(enabled = pomodoro, onClick = onNextPhase)
                    .semantics { contentDescription = skipCd },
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

    // 終える画面（ふつうのページ）。計測画面の上に右から重なる
    androidx.compose.animation.AnimatedVisibility(
        visible = showFinish,
        enter = androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(320, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f))) { it / 3 } +
            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)),
        exit = androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(240)) { it / 3 } +
            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(160)),
    ) {
        FinishPage(
            focusSec = timer.focusMs(endAt ?: now) / 1000,
            startedAt = timer.startedAt, endAt = endAt ?: now, endFixed = endAt != null,
            subjects = subjects, initialSubjectId = timer.subjectId,
            endError = endError,
            onPickEnd = { pickEnd = true },
            onDismiss = { showFinish = false; endAt = null; endError = false },
            onSave = { sid, memo -> showFinish = false; onFinish(true, sid, memo, endAt) },
            onDiscard = { showFinish = false; onFinish(false, null, null, null) },
        )
    }
    if (pickEnd) {
        val zone = java.time.ZoneId.systemDefault()
        val cur = java.time.Instant.ofEpochMilli(endAt ?: now).atZone(zone).toLocalTime()
        me.m4sak1.wadachi.ui.log.TimeDialog(
            title = stringResource(R.string.end_time), initial = cur.hour * 60 + cur.minute,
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

@Composable
private fun nextText(t: ActiveTimer): String = when {
    t.phase == Phase.FOCUS -> stringResource(R.string.n_next_break, if (t.setIndex >= t.plan.sets) t.plan.longBreakMinutes else t.plan.shortBreakMinutes)
    else -> stringResource(R.string.n_next_focus, t.plan.focusMinutes)
}

/**
 * 計測を終える画面（ふつうのページ。§11 #39）。
 * 上から「見出し」「この計測の時間と、開始〜終了」「終了時刻（直せる）」「科目」「メモ」。下に固定で「保存する」と「続ける・捨てる」。
 * 1分未満のときは、保存するか確かめる文を出す（§3 F1）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinishPage(
    focusSec: Long,
    startedAt: Long,
    endAt: Long,
    endFixed: Boolean,
    subjects: List<SubjectEntity>,
    initialSubjectId: String?,
    endError: Boolean,
    onPickEnd: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String?, String?) -> Unit,
    onDiscard: () -> Unit,
) {
    val selectedSuffix = stringResource(R.string.selected_suffix)
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    var subjectId by remember { mutableStateOf(initialSubjectId) }
    var memo by remember { mutableStateOf("") }
    val short = focusSec < 60
    val zone = java.time.ZoneId.systemDefault()
    fun hm(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(zone).toLocalTime().let { "%d:%02d".format(it.hour, it.minute) }
    BackHandler(onBack = onDismiss)

    // 下の計測画面に触れないよう、押されたものはここで受け止める
    Column(
        Modifier.fillMaxSize().background(colors.background)
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 16.dp).padding(top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            me.m4sak1.wadachi.ui.common.ScreenHeader(stringResource(R.string.tm_finish_title), "FINISH", onDismiss)

            // この計測
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.primaryContainer).padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.tm_this_session), style = MaterialTheme.typography.titleSmall, color = colors.onPrimaryContainer)
                Row(verticalAlignment = Alignment.Bottom) {
                    val h = focusSec / 3600; val m = focusSec % 3600 / 60
                    val big = WadachiTheme.text.hero.copy(fontSize = 64.sp, lineHeight = 68.sp)
                    val unit = MaterialTheme.typography.titleLarge
                    if (short) {
                        Text("$focusSec", style = big, color = colors.onPrimaryContainer)
                        Text(stringResource(R.string.sec_unit), style = unit, color = colors.onPrimaryContainer, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                    } else {
                        if (h > 0) {
                            Text("$h", style = big, color = colors.onPrimaryContainer)
                            Text("h", style = unit, color = colors.onPrimaryContainer, modifier = Modifier.padding(start = 2.dp, end = 10.dp, bottom = 10.dp))
                        }
                        Text(if (h > 0) "%02d".format(m) else "$m", style = big, color = colors.onPrimaryContainer)
                        Text("m", style = unit, color = colors.onPrimaryContainer, modifier = Modifier.padding(start = 2.dp, bottom = 10.dp))
                    }
                }
                Text("${hm(startedAt)} 〜 ${hm(endAt)}", style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer)
                if (short) Text(stringResource(R.string.tm_short), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer, modifier = Modifier.padding(top = 4.dp))
            }

            // 終了時刻
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                me.m4sak1.wadachi.ui.common.GroupTitle(stringResource(R.string.end_time))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLow)
                        .clickable(onClick = onPickEnd).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(colors.primaryContainer), contentAlignment = Alignment.Center) {
                        Icon(Sym.Schedule, null, Modifier.size(22.dp), tint = colors.onPrimaryContainer)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(if (endFixed) stringResource(R.string.tm_ended_at, hm(endAt)) else stringResource(R.string.tm_end_now), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.tm_end_fix_desc), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Text(stringResource(R.string.fix), style = MaterialTheme.typography.labelLarge, color = colors.primary)
                }
                if (endError) Text(stringResource(R.string.tm_end_error), style = MaterialTheme.typography.bodySmall, color = colors.error, modifier = Modifier.padding(horizontal = 4.dp))
            }

            // 科目
            if (subjects.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                me.m4sak1.wadachi.ui.common.GroupTitle(stringResource(R.string.subject))
                FlowRow(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLow).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subjects.forEach { sj ->
                        val on = sj.id == subjectId
                        val bg by androidx.compose.animation.animateColorAsState(if (on) colors.primary else colors.surfaceContainerHigh, label = "chipBg")
                        val fg by androidx.compose.animation.animateColorAsState(if (on) colors.onPrimary else colors.onSurface, label = "chipFg")
                        Row(
                            Modifier.height(40.dp).clip(CircleShape).background(bg)
                                .clickable { subjectId = if (on) null else sj.id }
                                .semantics { contentDescription = sj.name + if (on) selectedSuffix else "" }
                                .padding(start = 12.dp, end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (on) Icon(Sym.Check, null, Modifier.size(16.dp), tint = fg)
                            else Box(Modifier.size(10.dp).clip(CircleShape).background(SubjectColors.color(sj.colorKey, dark)))
                            Text(sj.name, style = MaterialTheme.typography.labelLarge, color = fg)
                        }
                    }
                }
            }

            // メモ
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                me.m4sak1.wadachi.ui.common.GroupTitle(stringResource(R.string.memo))
                androidx.compose.material3.TextField(
                    memo, { memo = it },
                    placeholder = { Text(stringResource(R.string.tm_memo_hint)) },
                    modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 5,
                    shape = RoundedCornerShape(20.dp),
                    colors = androidx.compose.material3.TextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceContainerLow, unfocusedContainerColor = colors.surfaceContainerLow,
                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    ),
                )
            }
        }

        // 下に固定の操作
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp)).background(colors.primary)
                    .clickable { onSave(subjectId, memo.ifBlank { null }) },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Sym.Check, null, Modifier.size(24.dp), tint = colors.onPrimary)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.save), style = MaterialTheme.typography.titleMedium, color = colors.onPrimary)
            }
            Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                FinishChoice(Sym.PlayArrow, stringResource(R.string.keep), colors.onSurface, RoundedCornerShape(26.dp, 10.dp, 10.dp, 26.dp), Modifier.weight(1f), onDismiss)
                FinishChoice(Sym.Delete, stringResource(R.string.discard), colors.error, RoundedCornerShape(10.dp, 26.dp, 26.dp, 10.dp), Modifier.weight(1f), onDiscard)
            }
        }
    }
}

@Composable
private fun FinishChoice(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: androidx.compose.ui.graphics.Color, shape: RoundedCornerShape, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxSize().clip(shape).background(colors.surfaceContainerHigh).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = tint)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = tint)
    }
}
