package me.m4sak1.wadachi.ui.settings

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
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

/** つながった2〜4個のボタンで切り替える（M3 Expressive の connected button group）。 */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) =
    me.m4sak1.wadachi.ui.common.ConnectedToggleGroup(options, selected, onSelect = onSelect)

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
    val locale = androidx.compose.ui.platform.LocalContext.current.resources.configuration.locales[0]

    LazyColumn(
        modifier, contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.goal), "GOAL", onBack) }
        item {
            Segmented(
                listOf(GoalKind.DAILY to stringResource(R.string.goal_daily_tab), GoalKind.WEEKLY to stringResource(R.string.goal_weekly_tab, st.goals.weeklyMinutes / 60)),
                kind,
            ) { kind = it }
        }
        item {
          // 1日と1週間を切り替えると、カードの中身が横にずれながら入れ替わり、高さもなめらかに変わる
          androidx.compose.animation.AnimatedContent(
            targetState = kind,
            transitionSpec = {
                val sign = if (targetState == GoalKind.WEEKLY) 1 else -1
                // M3 のフェードスルー: 古いカードの中身が先に消え、新しい中身が少し横から入る。高さは切り取りながら変わる（重ならない）
                val emph = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
                androidx.compose.animation.ContentTransform(
                    targetContentEnter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(210, 90, emph)) +
                        androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(300, 90, emph)) { sign * it / 12 },
                    initialContentExit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)),
                    sizeTransform = androidx.compose.animation.SizeTransform(clip = true) { _, _ -> androidx.compose.animation.core.spring(1f, androidx.compose.animation.core.Spring.StiffnessMediumLow) },
                )
            },
            label = "goalKind",
          ) { k ->
            if (k == GoalKind.DAILY) {
                val units = st.goals.dailyMinutes / 5
                DialCard(
                    stringResource(R.string.goal_daily), "DAILY",
                    bigText = { BigHm(st.goals.dailyMinutes) },
                    dial = { RotaryDial(units, 1..144, 12, { vm.setDaily(it * 5) }, stringResource(R.string.goal_daily)) },
                    footer = {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                            Icon(Sym.Insights, null, tint = colors.onSurfaceVariant)
                            Text(
                                if (st.studiedDays == 0) stringResource(R.string.goal_avg_none)
                                else stringResource(R.string.goal_avg, hmText(st.avgSec), st.studiedDays, st.metDays),
                                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                            )
                        }
                    },
                )
            } else {
                val hours = st.goals.weeklyMinutes / 60
                DialCard(
                    stringResource(R.string.goal_weekly), "WEEKLY",
                    bigText = { BigHm(st.goals.weeklyMinutes) },
                    dial = { RotaryDial(hours, 1..80, 5, { vm.setWeekly(it * 60) }, stringResource(R.string.goal_weekly)) },
                )
            }
          }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle(stringResource(R.string.when_reached))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SwitchRow(groupShape(0, 2), Sym.Celebration, stringResource(R.string.show_celebration), stringResource(R.string.show_cele_sub), s.celebrate) { v -> sv.update { it.copy(celebrate = v) } }
                    SwitchRow(groupShape(1, 2), Sym.NotificationsOff, stringResource(R.string.mute_reminders), stringResource(R.string.mute_rem_sub), s.muteRemindersWhenGoalMet) { v -> sv.update { it.copy(muteRemindersWhenGoalMet = v) } }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupTitle(stringResource(R.string.week_boundary))
                SettingRow(
                    shape = groupShape(0, 1),
                    icon = { Icon(Sym.DateRange, null, tint = colors.onPrimaryContainer) },
                    title = stringResource(R.string.week_start), subtitle = stringResource(R.string.week_start_sub),
                    onClick = { pickWeek = true },
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(dayName(s.weekStartDay, locale), style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                            Icon(Sym.ChevronRight, null, tint = colors.onSurfaceVariant)
                        }
                    },
                )
            }
        }
    }

    if (pickWeek) me.m4sak1.wadachi.ui.common.ChoiceDialog(
        stringResource(R.string.week_start), listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY, DayOfWeek.SATURDAY), s.weekStartDay, { dayName(it, locale) },
        onDismiss = { pickWeek = false },
    ) { d -> sv.update { it.copy(weekStartDay = d) } }
}

private fun dayName(d: DayOfWeek, locale: java.util.Locale) = d.getDisplayName(java.time.format.TextStyle.FULL, locale)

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
