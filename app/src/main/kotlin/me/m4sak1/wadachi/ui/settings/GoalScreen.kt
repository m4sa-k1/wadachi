package me.m4sak1.wadachi.ui.settings

import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.DayOfWeek
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.RotaryDial
import me.m4sak1.wadachi.ui.common.ScreenHeader
import me.m4sak1.wadachi.ui.common.SettingRow
import me.m4sak1.wadachi.ui.common.groupShape
import me.m4sak1.wadachi.ui.common.hmText
import me.m4sak1.wadachi.ui.theme.WadachiTheme

/** 時間を大きな数字で見せるカード（ダイヤルつき）。目標とポモドーロの設定で共通。 */
@Composable
fun DialCard(
    title: String, eyebrow: String, bigText: @Composable () -> Unit,
    dial: @Composable () -> Unit, footer: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainerLow).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(eyebrow, style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
        }
        bigText()
        dial()
        footer()
    }
}

/** つながった2〜3個のボタンで切り替える。 */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEachIndexed { i, (v, label) ->
            val on = v == selected
            val sp = androidx.compose.animation.core.spring<androidx.compose.ui.unit.Dp>(0.7f, 380f)
            val inner = if (on) 28.dp else 8.dp
            val ts by androidx.compose.animation.core.animateDpAsState(if (i == 0) 28.dp else inner, sp, label = "ts")
            val te by androidx.compose.animation.core.animateDpAsState(if (i == options.lastIndex) 28.dp else inner, sp, label = "te")
            val shape = RoundedCornerShape(topStart = ts, bottomStart = ts, topEnd = te, bottomEnd = te)
            val bg by androidx.compose.animation.animateColorAsState(if (on) colors.primary else colors.surfaceContainerHigh, androidx.compose.animation.core.tween(220), label = "bg")
            val fg by androidx.compose.animation.animateColorAsState(if (on) colors.onPrimary else colors.onSurface, androidx.compose.animation.core.tween(220), label = "fg")
            Box(
                Modifier.weight(1f).height(48.dp).clip(shape)
                    .background(bg)
                    .clickable { onSelect(v) },
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.labelLarge, color = fg) }
        }
    }
}

@Composable
fun SwitchRow(
    shape: RoundedCornerShape, icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit,
) {
    SettingRow(
        shape = shape,
        icon = { Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
        iconPrimary = false, title = title, subtitle = sub,
        onClick = { onChange(!checked) },
        trailing = {
            Switch(checked, onChange, thumbContent = if (checked) ({ Icon(Sym.Check, null, Modifier.size(16.dp)) }) else null)
        },
    )
}

private enum class GoalKind { DAILY, WEEKLY }

/** 目標の設定（docs/spec.md §4.3）。1日は5分刻み、1週間は1時間刻み。 */
@Composable
fun GoalScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: GoalViewModel = hiltViewModel(), sv: SettingsViewModel = hiltViewModel()) {
    val st by vm.state.collectAsStateWithLifecycle()
    val s by sv.settings.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    var kind by remember { mutableStateOf(GoalKind.DAILY) }
    var pickWeek by remember { mutableStateOf(false) }

    LazyColumn(
        modifier, contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader("目標", "GOAL", onBack) }
        item {
            Segmented(
                listOf(GoalKind.DAILY to "1日", GoalKind.WEEKLY to "1週間 · ${st.goals.weeklyMinutes / 60}h"),
                kind,
            ) { kind = it }
        }
        item {
          // 1日と1週間を切り替えると、カードの中身が横にずれながら入れ替わり、高さもなめらかに変わる
          androidx.compose.animation.AnimatedContent(
            targetState = kind,
            transitionSpec = {
                val sign = if (targetState == GoalKind.WEEKLY) 1 else -1
                val slide = androidx.compose.animation.core.tween<androidx.compose.ui.unit.IntOffset>(320, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f))
                androidx.compose.animation.ContentTransform(
                    targetContentEnter = androidx.compose.animation.slideInHorizontally(slide) { sign * it / 6 } + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(240, 60)),
                    initialContentExit = androidx.compose.animation.slideOutHorizontally(slide) { -sign * it / 6 } + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)),
                    sizeTransform = androidx.compose.animation.SizeTransform(clip = false) { _, _ -> androidx.compose.animation.core.spring(0.85f, androidx.compose.animation.core.Spring.StiffnessMediumLow) },
                )
            },
            label = "goalKind",
          ) { k ->
            if (k == GoalKind.DAILY) {
                val units = st.goals.dailyMinutes / 5
                DialCard(
                    "1日の目標", "DAILY",
                    bigText = { BigHm(st.goals.dailyMinutes) },
                    dial = { RotaryDial(units, 1..144, 12, { vm.setDaily(it * 5) }, "1日の目標") },
                    footer = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Sym.Insights, null, tint = colors.onSurfaceVariant)
                            Text(
                                if (st.studiedDays == 0) "記録がたまると、ここに最近1か月の平均が出ます。"
                                else "この1か月の平均は ${hmText(st.avgSec)}。目標に届いた日は ${st.studiedDays}日中 ${st.metDays}日です。",
                                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                            )
                        }
                    },
                )
            } else {
                val hours = st.goals.weeklyMinutes / 60
                DialCard(
                    "1週間の目標", "WEEKLY",
                    bigText = { BigHm(st.goals.weeklyMinutes) },
                    dial = { RotaryDial(hours, 1..80, 5, { vm.setWeekly(it * 60) }, "1週間の目標") },
                )
            }
          }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("達成したとき")
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SwitchRow(groupShape(0, 2), Sym.Celebration, "お祝いを見せる", "1日の目標と1週間の目標。それぞれ1回まで", s.celebrate) { v -> sv.update { it.copy(celebrate = v) } }
                    SwitchRow(groupShape(1, 2), Sym.NotificationsOff, "リマインダーを止める", "目標に届いた日は通知しない", s.muteRemindersWhenGoalMet) { v -> sv.update { it.copy(muteRemindersWhenGoalMet = v) } }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle("1週間の区切り")
                SettingRow(
                    shape = groupShape(0, 1),
                    icon = { Icon(Sym.DateRange, null, tint = colors.onPrimaryContainer) },
                    title = "週の始まり", subtitle = "1週間の目標と、週1日のお休みの数え方",
                    onClick = { pickWeek = true },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(dayName(s.weekStartDay), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                            Icon(Sym.ChevronRight, null, tint = colors.onSurfaceVariant)
                        }
                    },
                )
            }
        }
    }

    if (pickWeek) me.m4sak1.wadachi.ui.common.ChoiceDialog(
        "週の始まり", listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY, DayOfWeek.SATURDAY), s.weekStartDay, ::dayName,
        onDismiss = { pickWeek = false },
    ) { d -> sv.update { it.copy(weekStartDay = d) } }
}

private fun dayName(d: DayOfWeek) = when (d) {
    DayOfWeek.MONDAY -> "月曜日"; DayOfWeek.SUNDAY -> "日曜日"; DayOfWeek.SATURDAY -> "土曜日"
    else -> d.name
}

@Composable
private fun BigHm(minutes: Int) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.Bottom) {
        Text("${minutes / 60}", style = WadachiTheme.text.hero.copy(fontSize = 56.sp, lineHeight = 60.sp))
        Text("h ", style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
        Text("%02d".format(minutes % 60), style = WadachiTheme.text.hero.copy(fontSize = 56.sp, lineHeight = 60.sp))
        Text("m", style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
    }
}
