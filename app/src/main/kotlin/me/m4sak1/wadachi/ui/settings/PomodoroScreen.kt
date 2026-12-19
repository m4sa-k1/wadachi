package me.m4sak1.wadachi.ui.settings

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import me.m4sak1.wadachi.ui.common.barsPadding
import me.m4sak1.wadachi.ui.common.Sym

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

private enum class Which(val label: Int, val time: Int, val range: IntRange) {
    FOCUS(R.string.pomo_focus, R.string.pomo_focus_time, 5..180), SHORT(R.string.pomo_break, R.string.pomo_break_time, 1..30), LONG(R.string.pomo_long, R.string.pomo_long_time, 1..30)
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
        modifier, contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.pomodoro), "POMODORO", onBack) }
        item {
            DialCard(
                stringResource(which.time), when (which) { Which.FOCUS -> "FOCUS"; Which.SHORT -> "BREAK"; Which.LONG -> "LONG BREAK" },
                bigText = {
                    Row(verticalAlignment = Alignment.Bottom) {
                        // 項目を切り替えると、数字が上下に入れ替わる
                        me.m4sak1.wadachi.ui.common.SwapByOrder(which) { w ->
                            Text("${value(w)}", style = WadachiTheme.text.hero.copy(fontSize = 56.sp, lineHeight = 60.sp))
                        }
                        Text(" min", style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                    }
                },
                // 項目ごとに別のダイヤルにする（滑っている途中で切り替えても、切り替え先に書き込まない）
                dial = { androidx.compose.runtime.key(which) { val w = which; RotaryDial(value(w), w.range, 5, { setValue(w, it) }, stringResource(w.time)) } },
                footer = {
                    // 項目名と分を2段にする（英語の「Long break」などでも分が切れない）
                    me.m4sak1.wadachi.ui.common.ConnectedToggleGroup(
                        Which.entries.map { it to stringResource(it.label) }, which, height = 60.dp,
                        secondary = Which.entries.associateWith { "${value(it)}m" },
                    ) { which = it }
                },
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle(stringResource(R.string.sets))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SettingRow(
                        shape = groupShape(0, 2),
                        icon = { Icon(Sym.Repeat, null, tint = colors.onPrimaryContainer) },
                        title = stringResource(R.string.set_count), subtitle = stringResource(R.string.set_count_sub),
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton({ vm.update { it.copy(pomodoro = it.pomodoro.copy(setsUntilLong = (it.pomodoro.setsUntilLong - 1).coerceAtLeast(1))) } }) { Icon(Sym.Remove, stringResource(R.string.decrease)) }
                                Text("${p.setsUntilLong}", style = MaterialTheme.typography.titleMedium)
                                IconButton({ vm.update { it.copy(pomodoro = it.pomodoro.copy(setsUntilLong = (it.pomodoro.setsUntilLong + 1).coerceAtMost(12))) } }) { Icon(Sym.Add, stringResource(R.string.increase)) }
                            }
                        },
                    )
                    Flow(p.focusMinutes, p.shortBreakMinutes, p.longBreakMinutes, p.setsUntilLong)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle(stringResource(R.string.on_switch))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SwitchRow(groupShape(0, 3), Sym.SkipNext, stringResource(R.string.auto_advance), stringResource(R.string.auto_adv_sub), p.autoAdvance) { v -> vm.update { it.copy(pomodoro = it.pomodoro.copy(autoAdvance = v)) } }
                    SwitchRow(groupShape(1, 3), Sym.VolumeUp, stringResource(R.string.sound), stringResource(R.string.sound_sub), p.sound) { v -> vm.update { it.copy(pomodoro = it.pomodoro.copy(sound = v)) } }
                    SwitchRow(groupShape(2, 3), Sym.Vibration, stringResource(R.string.vibration), stringResource(R.string.vib_sub), s.vibration) { v -> vm.update { it.copy(vibration = v) } }
                }
            }
        }
    }
}

/**
 * 1巡の流れの帯（集中・休憩・長い休憩を色で分ける）。
 * セット数や時間を変えると、増えた区切りは伸びて現れ、減った区切りは縮んで消える。長い休憩は新しい最後の位置へ色を変えながら移る。
 * 合計の時間も数を数えるように変わる（M3 Expressive のバネの動き）。
 */
@Composable
private fun Flow(focus: Int, short: Int, long: Int, sets: Int) {
    val colors = MaterialTheme.colorScheme
    val total = focus * sets + short * (sets - 1) + long
    val cycleCd = stringResource(R.string.pomo_cycle_cd, sets, fmt(total))
    val spring = androidx.compose.animation.core.spring<Float>(0.8f, androidx.compose.animation.core.Spring.StiffnessMediumLow)
    val focusTotal by androidx.compose.animation.core.animateIntAsState(focus * sets, androidx.compose.animation.core.tween(450), label = "focusTotal")
    val allTotal by androidx.compose.animation.core.animateIntAsState(total, androidx.compose.animation.core.tween(450), label = "allTotal")
    val breakColor = Color(0xFFFFB59C)
    // 12セットまでの区切り（集中と、その後ろの休憩）を、それぞれの長さと色でなめらかに動かす
    val max = 12
    val segs = (0 until max).flatMap { i ->
        val present = i < sets
        val last = i == sets - 1
        val fw by androidx.compose.animation.core.animateFloatAsState(if (present) focus.toFloat() else 0f, spring, label = "f$i")
        val bw by androidx.compose.animation.core.animateFloatAsState(if (present) (if (last) long else short).toFloat() else 0f, spring, label = "b$i")
        val bc by androidx.compose.animation.animateColorAsState(if (last) colors.surfaceContainerHighest else breakColor, androidx.compose.animation.core.tween(300), label = "c$i")
        listOf(fw to colors.primary, bw to bc)
    }
    val targetSum = total.toFloat().coerceAtLeast(1f)
    Column(
        Modifier.fillMaxWidth().clip(groupShape(1, 2)).background(colors.surfaceContainerLow).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.pomo_cycle), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(R.string.pomo_cycle_sum, fmt(focusTotal), fmt(allTotal)), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(16.dp).semantics { contentDescription = cycleCd }) {
            val gap = 2.dp.toPx()
            val h = size.height
            // 区切りの間のすき間も、その区切りの大きさに合わせて伸び縮みさせる（消えかけの区切りはすき間も小さく）
            val presence = segs.map { (w, _) -> (w / 1f).coerceIn(0f, 1f) }
            val gaps = (presence.sum() - 1f).coerceAtLeast(0f) * gap
            val sum = segs.sumOf { it.first.toDouble() }.toFloat().coerceAtLeast(targetSum * 0.01f)
            val avail = (size.width - gaps).coerceAtLeast(0f)
            var x = 0f
            segs.forEachIndexed { i, (w, c) ->
                if (w <= 0.01f) return@forEachIndexed
                val wd = avail * w / sum
                val r = minOf(h / 2, wd / 2)
                drawRoundRect(c, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Size(wd, h), androidx.compose.ui.geometry.CornerRadius(r, r))
                x += wd + gap * presence[i]
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(colors.primary, stringResource(R.string.pomo_focus)); Legend(breakColor, stringResource(R.string.pomo_break)); Legend(colors.surfaceContainerHighest, stringResource(R.string.pomo_long))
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
