package me.m4sak1.wadachi.ui.start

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

private enum class Dial(val label: String, val range: IntRange) {
    FOCUS("集中", 5..180), SHORT("休憩", 1..30), LONG("長い休憩", 1..30)
}

/** 計測開始シート（docs/spec.md §4.3、デザインキャンバスの Start）。 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StartSheet(
    subjects: List<SubjectEntity>,
    pomodoro: PomodoroSettings,
    initialSubjectId: String?,
    onDismiss: () -> Unit,
    onStart: (TimerMode, String?, PomodoroPlan?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    var subjectId by remember { mutableStateOf(initialSubjectId) }
    var mode by remember { mutableStateOf(TimerMode.POMODORO) }
    var dial by remember { mutableStateOf(Dial.FOCUS) }
    var focus by remember { mutableIntStateOf(pomodoro.focusMinutes) }
    var short by remember { mutableIntStateOf(pomodoro.shortBreakMinutes) }
    var long by remember { mutableIntStateOf(pomodoro.longBreakMinutes) }
    val subject = subjects.firstOrNull { it.id == subjectId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerLow,
    ) {
        Column(
            Modifier.navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column {
                Text("勉強を始める", style = MaterialTheme.typography.headlineSmall)
                Text("START", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("科目", style = MaterialTheme.typography.titleMedium)
                if (subjects.isEmpty()) {
                    Text("科目がありません。科目なしで始められます。", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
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

            Row(Modifier.fillMaxWidth().semantics { contentDescription = "計測方法" }, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ModeButton("ストップウォッチ", mode == TimerMode.STOPWATCH, RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 8.dp, bottomEnd = 8.dp), Modifier.weight(1f)) { mode = TimerMode.STOPWATCH }
                ModeButton("ポモドーロ", mode == TimerMode.POMODORO, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 28.dp, bottomEnd = 28.dp), Modifier.weight(1f)) { mode = TimerMode.POMODORO }
            }

            if (mode == TimerMode.POMODORO) {
                val value = when (dial) { Dial.FOCUS -> focus; Dial.SHORT -> short; Dial.LONG -> long }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("$value", style = WadachiTheme.text.hero.copy(fontSize = 56.sp, lineHeight = 60.sp))
                        Text(" min", style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    Slider(
                        value = value.toFloat(),
                        onValueChange = {
                            val v = it.toInt()
                            when (dial) { Dial.FOCUS -> focus = v; Dial.SHORT -> short = v; Dial.LONG -> long = v }
                        },
                        valueRange = dial.range.first.toFloat()..dial.range.last.toFloat(),
                        modifier = Modifier.semantics { contentDescription = "${dial.label}時間" },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Dial.entries.forEachIndexed { i, d ->
                            val v = when (d) { Dial.FOCUS -> focus; Dial.SHORT -> short; Dial.LONG -> long }
                            ModeButton(
                                "${d.label} ${v}m", dial == d,
                                RoundedCornerShape(
                                    topStart = if (i == 0) 28.dp else 8.dp, bottomStart = if (i == 0) 28.dp else 8.dp,
                                    topEnd = if (i == 2) 28.dp else 8.dp, bottomEnd = if (i == 2) 28.dp else 8.dp,
                                ),
                                Modifier.weight(1f),
                            ) { dial = d }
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
                val who = subject?.let { "${it.name}を " } ?: ""
                Text(
                    if (mode == TimerMode.POMODORO) "${who}${focus}分 始める" else "${who}始める",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun ModeButton(label: String, selected: Boolean, shape: RoundedCornerShape, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.height(48.dp).clip(shape)
            .background(if (selected) colors.primary else colors.surfaceContainerHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) colors.onPrimary else colors.onSurface)
    }
}
