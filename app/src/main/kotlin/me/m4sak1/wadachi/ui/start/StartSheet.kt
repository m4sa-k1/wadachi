package me.m4sak1.wadachi.ui.start

import androidx.compose.animation.togetherWith
import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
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
import androidx.compose.material3.Button
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.gestures.draggable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.m4sak1.wadachi.data.db.SubjectEntity
import me.m4sak1.wadachi.data.settings.PomodoroSettings
import me.m4sak1.wadachi.domain.timer.PomodoroPlan
import me.m4sak1.wadachi.domain.timer.TimerMode
import me.m4sak1.wadachi.ui.common.RotaryDial
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

private enum class Dial(val label: Int, val time: Int, val range: IntRange) {
    FOCUS(R.string.pomo_focus, R.string.pomo_focus_time, 5..180), SHORT(R.string.pomo_break, R.string.pomo_break_time, 1..30), LONG(R.string.pomo_long, R.string.pomo_long_time, 1..30)
}

/**
 * 計測開始シート（docs/spec.md §4.3、デザインキャンバスの Start）。
 * ほかのシートと同じく、下から上がってきて、閉じるときは下へ下がる（§11 #34 を変更。実機で FAB から広がる動きをやめた）。
 * [fabBounds] と [fabColor] は、以前の広がる動きの名残で、今は使わない。
 */
@Composable
fun StartSheet(
    visible: Boolean,
    fabBounds: androidx.compose.ui.geometry.Rect?,
    fabColor: Color,
    subjects: List<SubjectEntity>,
    pomodoro: PomodoroSettings,
    initialSubjectId: String?,
    onDismiss: () -> Unit,
    onStart: (TimerMode, String?, PomodoroPlan?) -> Unit,
) {
    // 開くときは減速しながら上がり、閉じるときは加速しながら下がる（M3 の強調のイージング）
    val p by androidx.compose.animation.core.animateFloatAsState(
        if (visible) 1f else 0f,
        if (visible) androidx.compose.animation.core.tween(400, easing = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))
        else androidx.compose.animation.core.tween(250, easing = androidx.compose.animation.core.CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)),
        label = "startSheet",
    )
    if (!visible && p <= 0.001f) return
    androidx.activity.compose.BackHandler(enabled = visible, onBack = onDismiss)
    val colors = MaterialTheme.colorScheme
    val to = colors.surfaceContainerLow
    // 下へ引いた量（px）。シートは指にそのまま付いていき、離したときに閉じるか戻るかを決める
    var dragY by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var sheetH by remember { androidx.compose.runtime.mutableIntStateOf(1) }
    androidx.compose.runtime.LaunchedEffect(visible) { if (visible) dragY = 0f }
    val dragState = androidx.compose.foundation.gestures.rememberDraggableState { d -> dragY = (dragY + d).coerceAtLeast(0f) }
    val follow = 1f - (dragY / sheetH).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize()) {
        // 背後を暗くする。押すと閉じる
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f * p * follow))
                .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, onClick = onDismiss),
        )
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().widthIn(max = 640.dp)
                .onSizeChanged { sheetH = it.height.coerceAtLeast(1) }
                .graphicsLayer { translationY = size.height * (1f - p) + dragY }
                // シートのどこを下へ引いても閉じられる（ダイヤルなど、中の部品が使う動きは中が優先）
                .draggable(
                    dragState, androidx.compose.foundation.gestures.Orientation.Vertical, enabled = visible,
                    onDragStopped = { velocity ->
                        if (dragY > sheetH * 0.25f || velocity > 1200f) {
                            androidx.compose.animation.core.animate(
                                dragY, sheetH.toFloat(), initialVelocity = velocity,
                                animationSpec = androidx.compose.animation.core.tween(200, easing = androidx.compose.animation.core.LinearOutSlowInEasing),
                            ) { v, _ -> dragY = v }
                            onDismiss()
                        } else {
                            androidx.compose.animation.core.animate(dragY, 0f, initialVelocity = velocity, animationSpec = androidx.compose.animation.core.spring(0.85f, 600f)) { v, _ -> dragY = v }
                        }
                    },
                )
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(to)
                .clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, onClick = {}),
        ) {
            Column {
                // つまみ（引いて閉じるのは、シート全体の draggable が受け持つ）
                Box(
                    Modifier.fillMaxWidth().height(32.dp),
                    contentAlignment = Alignment.Center,
                ) { Box(Modifier.size(width = 32.dp, height = 4.dp).clip(CircleShape).background(colors.onSurfaceVariant.copy(alpha = 0.4f))) }
                StartSheetContent(subjects, pomodoro, initialSubjectId, onDismiss, onStart)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartSheetContent(
    subjects: List<SubjectEntity>,
    pomodoro: PomodoroSettings,
    initialSubjectId: String?,
    onDismiss: () -> Unit,
    onStart: (TimerMode, String?, PomodoroPlan?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val modeCd = stringResource(R.string.timer_mode_cd)
    var subjectId by remember { mutableStateOf(initialSubjectId) }
    var mode by remember { mutableStateOf(TimerMode.POMODORO) }
    var dial by remember { mutableStateOf(Dial.FOCUS) }
    var focus by remember { mutableIntStateOf(pomodoro.focusMinutes) }
    var short by remember { mutableIntStateOf(pomodoro.shortBreakMinutes) }
    var long by remember { mutableIntStateOf(pomodoro.longBreakMinutes) }
    val subject = subjects.firstOrNull { it.id == subjectId }

    run {
        Column(
            Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column {
                Text(stringResource(R.string.start_studying), style = MaterialTheme.typography.headlineSmall)
                Text("START", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.subject), style = MaterialTheme.typography.titleMedium)
                if (subjects.isEmpty()) {
                    Text(stringResource(R.string.start_sheet_none), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { s ->
                        val on = s.id == subjectId
                        Row(
                            Modifier.height(48.dp).clip(CircleShape)
                                .background(if (on) colors.primaryContainer else colors.surfaceContainerHigh)
                                .clickable { subjectId = if (on) null else s.id }
                                .padding(start = 16.dp, end = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(SubjectColors.color(s.colorKey, dark)))
                            Text(s.name, style = MaterialTheme.typography.labelLarge, color = if (on) colors.onPrimaryContainer else colors.onSurface)
                        }
                    }
                }
            }

            Column {
            Row(Modifier.fillMaxWidth().semantics { contentDescription = modeCd }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                me.m4sak1.wadachi.ui.common.ConnectedToggleGroup(
                    listOf(TimerMode.STOPWATCH to stringResource(R.string.stopwatch), TimerMode.POMODORO to stringResource(R.string.pomodoro)), mode, Modifier.weight(1f),
                ) { mode = it }
            }

            androidx.compose.animation.AnimatedVisibility(
                mode == TimerMode.POMODORO,
                enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut(),
            ) {
                val value = when (dial) { Dial.FOCUS -> focus; Dial.SHORT -> short; Dial.LONG -> long }
                Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        // 集中・休憩・長い休憩を切り替えたときは、数字が上下に入れ替わる（右の項目へは下から、左へは上から）。
                        // 目盛りを回しているあいだは、入れ替えずにそのまま数字が変わる
                        androidx.compose.animation.AnimatedContent(
                            targetState = dial,
                            transitionSpec = {
                                val up = targetState.ordinal > initialState.ordinal
                                val move = androidx.compose.animation.core.spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.8f, stiffness = 380f)
                                val fade = androidx.compose.animation.core.spring<Float>(dampingRatio = 1f, stiffness = 1600f)
                                ((androidx.compose.animation.slideInVertically(move) { h -> if (up) h / 2 else -h / 2 } + androidx.compose.animation.fadeIn(fade) +
                                    androidx.compose.animation.scaleIn(androidx.compose.animation.core.spring(0.6f, 500f), 0.85f, androidx.compose.ui.graphics.TransformOrigin(0f, 1f))) togetherWith
                                    (androidx.compose.animation.slideOutVertically(move) { h -> if (up) -h / 2 else h / 2 } + androidx.compose.animation.fadeOut(fade)))
                                    .using(androidx.compose.animation.SizeTransform(clip = false) { _, _ -> androidx.compose.animation.core.spring(0.8f, 380f) })
                            },
                            contentAlignment = Alignment.BottomStart,
                            label = "pomoValue",
                        ) { d ->
                            val v = when (d) { Dial.FOCUS -> focus; Dial.SHORT -> short; Dial.LONG -> long }
                            Text("$v", style = WadachiTheme.text.hero.copy(fontSize = 56.sp, lineHeight = 60.sp))
                        }
                        Text(" min", style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    RotaryDial(
                        value = value, range = dial.range, majorEvery = 5, label = stringResource(dial.time),
                        onValueChange = { v -> when (dial) { Dial.FOCUS -> focus = v; Dial.SHORT -> short = v; Dial.LONG -> long = v } },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        me.m4sak1.wadachi.ui.common.ConnectedToggleGroup(
                            // 項目名と分を2段にする（英語の「Long break」などでも分が切れない）
                            Dial.entries.map { d -> d to stringResource(d.label) },
                            dial, Modifier.weight(1f), height = 60.dp,
                            secondary = Dial.entries.associateWith { d -> "${when (d) { Dial.FOCUS -> focus; Dial.SHORT -> short; Dial.LONG -> long }}m" },
                        ) { dial = it }
                    }
                }
            }
            }

            Button(
                onClick = {
                    val plan = if (mode == TimerMode.POMODORO)
                        PomodoroPlan(focus, short, long, pomodoro.setsUntilLong, pomodoro.autoAdvance) else null
                    onStart(mode, subjectId, plan)
                },
                modifier = Modifier.fillMaxWidth().height(64.dp),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    when {
                        mode == TimerMode.POMODORO && subject != null -> stringResource(R.string.start_subject_pomo, subject.name, focus)
                        mode == TimerMode.POMODORO -> stringResource(R.string.start_pomo, focus)
                        subject != null -> stringResource(R.string.start_subject, subject.name)
                        else -> stringResource(R.string.start_short)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

