package me.m4sak1.wadachi.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.RotaryDial
import me.m4sak1.wadachi.ui.common.ScreenHeader
import me.m4sak1.wadachi.ui.common.SettingRow
import me.m4sak1.wadachi.ui.common.groupShape
import me.m4sak1.wadachi.ui.theme.WadachiTheme

private enum class Which(val label: String, val range: IntRange) {
    FOCUS("集中", 5..180), SHORT("休憩", 1..30), LONG("長い休憩", 1..30)
}

private fun fmt(min: Int) = if (min >= 60) "${min / 60}h ${min % 60}m" else "${min}m"

/** ポモドーロの設定（docs/spec.md §4.3）。 */
@Composable
fun PomodoroScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: SettingsViewModel = hiltViewModel()) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val p = s.pomodoro
    val colors = MaterialTheme.colorScheme
    var which by remember { mutableStateOf(Which.FOCUS) }
    fun value(w: Which) = when (w) { Which.FOCUS -> p.focusMinutes; Which.SHORT -> p.shortBreakMinutes; Which.LONG -> p.longBreakMinutes }
    fun setValue(w: Which, v: Int) = vm.update {
        it.copy(pomodoro = when (w) {
            Which.FOCUS -> it.pomodoro.copy(focusMinutes = v)
            Which.SHORT -> it.pomodoro.copy(shortBreakMinutes = v)
            Which.LONG -> it.pomodoro.copy(longBreakMinutes = v)
        })
    }

    LazyColumn(
        modifier, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader("ポモドーロ", "POMODORO", onBack) }
        item {
            DialCard(
                "${which.label}時間", when (which) { Which.FOCUS -> "FOCUS"; Which.SHORT -> "BREAK"; Which.LONG -> "LONG BREAK" },
                bigText = {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("${value(which)}", style = WadachiTheme.text.hero.copy(fontSize = 56.sp, lineHeight = 60.sp))
                        Text(" min", style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                    }
                },
                dial = { RotaryDial(value(which), which.range, 5, { setValue(which, it) }, "${which.label}時間") },
                footer = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Which.entries.forEachIndexed { i, w ->
                            val on = w == which
                            val shape = RoundedCornerShape(
                                topStart = if (i == 0) 28.dp else 8.dp, bottomStart = if (i == 0) 28.dp else 8.dp,
                                topEnd = if (i == 2) 28.dp else 8.dp, bottomEnd = if (i == 2) 28.dp else 8.dp,
                            )
                            Box(
                                Modifier.weight(1f).height(48.dp).clip(shape)
                                    .background(if (on) colors.primary else colors.surfaceContainerHigh)
                                    .clickableNoRipple { which = w },
                                contentAlignment = Alignment.Center,
                            ) { Text("${w.label} ${value(w)}m", style = MaterialTheme.typography.labelLarge, color = if (on) colors.onPrimary else colors.onSurface) }
                        }
                    }
                },
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("セット")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingRow(
                        shape = groupShape(0, 2),
                        icon = { Icon(Icons.Rounded.Repeat, null, tint = colors.onPrimaryContainer) },
                        title = "セット数", subtitle = "このセット数ごとに長い休憩",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton({ vm.update { it.copy(pomodoro = it.pomodoro.copy(setsUntilLong = (it.pomodoro.setsUntilLong - 1).coerceAtLeast(1))) } }) { Icon(Icons.Rounded.Remove, "減らす") }
                                Text("${p.setsUntilLong}", style = MaterialTheme.typography.titleMedium)
                                IconButton({ vm.update { it.copy(pomodoro = it.pomodoro.copy(setsUntilLong = (it.pomodoro.setsUntilLong + 1).coerceAtMost(12))) } }) { Icon(Icons.Rounded.Add, "増やす") }
                            }
                        },
                    )
                    Flow(p.focusMinutes, p.shortBreakMinutes, p.longBreakMinutes, p.setsUntilLong)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("切り替わるとき")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SwitchRow(groupShape(0, 3), Icons.Rounded.SkipNext, "自動で次へ進む", "オフなら、ボタンを押すまで待つ", p.autoAdvance) { v -> vm.update { it.copy(pomodoro = it.pomodoro.copy(autoAdvance = v)) } }
                    SwitchRow(groupShape(1, 3), Icons.Rounded.VolumeUp, "音", "切り替わりを音で知らせる", p.sound) { v -> vm.update { it.copy(pomodoro = it.pomodoro.copy(sound = v)) } }
                    SwitchRow(groupShape(2, 3), Icons.Rounded.Vibration, "振動", "切り替わりを振動で知らせる", s.vibration) { v -> vm.update { it.copy(vibration = v) } }
                }
            }
        }
    }
}

/** 1巡の流れの帯（集中・休憩・長い休憩を色で分ける）。 */
@Composable
private fun Flow(focus: Int, short: Int, long: Int, sets: Int) {
    val colors = MaterialTheme.colorScheme
    val total = focus * sets + short * (sets - 1) + long
    Column(
        Modifier.fillMaxWidth().clip(groupShape(1, 2)).background(colors.surfaceContainerLow).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("1巡の流れ", style = MaterialTheme.typography.titleSmall)
            Text("集中 ${fmt(focus * sets)} · 全体 ${fmt(total)}", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Row(Modifier.fillMaxWidth().height(16.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 0 until sets) {
                Box(Modifier.weight(focus.toFloat()).height(16.dp).clip(CircleShape).background(colors.primary))
                val last = i == sets - 1
                Box(Modifier.weight((if (last) long else short).toFloat()).height(16.dp).clip(CircleShape).background(if (last) colors.surfaceContainerHighest else Color(0xFFFFB59C)))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(colors.primary, "集中"); Legend(Color(0xFFFFB59C), "休憩"); Legend(colors.surfaceContainerHighest, "長い休憩")
        }
    }
}

@Composable
private fun Legend(c: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(c))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))
