package me.m4sak1.wadachi.ui.home

import me.m4sak1.wadachi.ui.theme.riseIn
import me.m4sak1.wadachi.ui.theme.popIn
import me.m4sak1.wadachi.R
import androidx.compose.foundation.layout.heightIn
import me.m4sak1.wadachi.ui.common.Sym

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import me.m4sak1.wadachi.ui.common.eyebrowDate
import me.m4sak1.wadachi.ui.common.hm
import me.m4sak1.wadachi.ui.common.hmText
import me.m4sak1.wadachi.ui.theme.SubjectColors
import me.m4sak1.wadachi.ui.theme.WadachiTheme

/** Home（docs/spec.md §4.2、デザインキャンバスの Main）。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    onStartWithSubject: (String) -> Unit,
    onOpenTimer: (() -> Unit)?,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val st by viewModel.state.collectAsStateWithLifecycle()
    // 開いたときの動き（数字が0から数え上がり、バーが伸び、カードが順に浮かび上がる）。動きを減らすときは止める
    val appear = me.m4sak1.wadachi.ui.theme.rememberAppear(Unit, 1400)
    val update by viewModel.update.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val dark = isSystemInDarkTheme()
    val colors = MaterialTheme.colorScheme
    // 合計の数字は、開いたときだけ 0 から数え上がる（最初の 0.75 の区間で、止まり際をゆっくり）
    val countUp = me.m4sak1.wadachi.ui.theme.EmphasizedDecelerate.transform(me.m4sak1.wadachi.ui.theme.segment(appear(), 0.05f, 0.7f))
    val shownSec = if (countUp >= 1f) st.todaySec else (st.todaySec * countUp).toLong()
    val (h, m) = hm(shownSec)
    val goalSec = st.goalMinutes * 60L
    val remainMin = ((goalSec - st.todaySec).coerceAtLeast(0) / 60)
    val progress = if (goalSec > 0) (st.todaySec.toFloat() / goalSec).coerceIn(0f, 1f) else 0f
    val todayCd = stringResource(R.string.home_today_cd)
    val hmCd = if (h > 0) stringResource(R.string.duration_cd_hm, h.toInt(), m.toInt()) else stringResource(R.string.duration_cd_m, m.toInt())
    val pctCd = stringResource(R.string.home_goal_pct_cd, (progress * 100).toInt())

    // part: 0 = 1列、1 = 左の列、2 = 右の列（広い画面）
    val content: androidx.compose.foundation.lazy.LazyListScope.(Int) -> Unit = { part ->
        if (part != 2) {
        item {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // ほかのタブの「LOG」「TRAIL」と同じ大きさの見出しにする
                Text("wadachi", style = WadachiTheme.text.screenTitle)
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(48.dp),
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = colors.surfaceContainer, contentColor = colors.onSurfaceVariant,
                    ),
                ) { Icon(Sym.Settings, contentDescription = stringResource(R.string.settings)) }
            }
        }
        update?.let { u ->
            item {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.primaryContainer)
                        .clickable {
                            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u.url)))
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Sym.SystemUpdate, null, tint = colors.onPrimaryContainer)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_new_version), style = MaterialTheme.typography.titleSmall, color = colors.onPrimaryContainer)
                        Text(u.version + stringResource(R.string.tap_to_open), style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 4.dp).riseIn(appear, 0f, 0.4f, 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(eyebrowDate(st.today), style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                Text("TODAY", style = WadachiTheme.text.screenTitle, modifier = Modifier.semantics { contentDescription = todayCd })
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .then(if (onOpenTimer != null) Modifier.clickable(onClick = onOpenTimer) else Modifier)
                        .semantics { contentDescription = hmCd },
                ) {
                    if (h > 0) {
                        Text("$h", style = WadachiTheme.text.hero)
                        Text("h", style = WadachiTheme.text.heroUnit, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, end = 10.dp, bottom = 12.dp))
                    }
                    Text("%02d".format(m).let { if (h > 0) it else "$m" }, style = WadachiTheme.text.hero)
                    Text("m", style = WadachiTheme.text.heroUnit, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp))
                }
                LinearWavyProgressIndicator(
                    // 数字と一緒に、バーも左から伸びる
                    progress = { progress * me.m4sak1.wadachi.ui.theme.EmphasizedDecelerate.transform(me.m4sak1.wadachi.ui.theme.segment(appear(), 0.1f, 0.7f)) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).semantics {
                        contentDescription = pctCd
                    },
                    color = colors.primary,
                    trackColor = colors.surfaceContainerHighest,
                    waveSpeed = 10.dp, // ゆっくり進む（標準は速すぎる）
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (st.todaySec >= goalSec && goalSec > 0) stringResource(R.string.home_goal_met, hmText(goalSec))
                        else stringResource(R.string.home_goal_left, hmText(goalSec), hmText(remainMin * 60)),
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                    )
                    Text("${(progress * countUp * 100).toInt()}%", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                }
            }
        }
        }
        if (part != 1) {
        item { WeekCard(st, appear, Modifier.riseIn(appear, 0.12f)) }
        item {
            Column(Modifier.riseIn(appear, 0.22f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle(stringResource(R.string.home_quick))
                if (st.subjects.isEmpty()) {
                    Text(stringResource(R.string.home_quick_empty), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        st.subjects.forEachIndexed { si, s ->
                            Row(
                                // 科目のボタンは、順に少し弾んで出てくる
                                Modifier.popIn(appear, 0.28f + 0.03f * si.coerceAtMost(12)).height(48.dp).clip(CircleShape).background(colors.surfaceContainerHigh)
                                    .clickable { onStartWithSubject(s.id) }.padding(start = 16.dp, end = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(SubjectColors.color(s.colorKey, dark)))
                                Text(s.name, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
        item { Box(Modifier.riseIn(appear, 0.3f)) { SectionTitle(stringResource(R.string.home_today_records)) } }
        if (st.todaySessions.isEmpty()) {
            item {
                Text(stringResource(R.string.home_no_records), Modifier.riseIn(appear, 0.34f).padding(horizontal = 4.dp), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
        } else {
            val names = st.subjects.associate { it.id to it }
            item {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                for (i in st.todaySessions.indices) {
                val s = st.todaySessions[i]
                val last = st.todaySessions.lastIndex
                val shape = RoundedCornerShape(
                    topStart = if (i == 0) 20.dp else 4.dp, topEnd = if (i == 0) 20.dp else 4.dp,
                    bottomStart = if (i == last) 20.dp else 4.dp, bottomEnd = if (i == last) 20.dp else 4.dp,
                )
                val subject = names[s.subjectId]
                Row(
                    Modifier.riseIn(appear, 0.34f + 0.04f * i.coerceAtMost(10), 0.4f, 16.dp).fillMaxWidth()
                        .clip(shape).background(colors.surfaceContainerLow).padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    me.m4sak1.wadachi.ui.common.SessionBadge(SubjectColors.color(subject?.colorKey, dark), s.source)
                    Column(Modifier.weight(1f)) {
                        Text(subject?.name ?: stringResource(R.string.uncategorized), style = MaterialTheme.typography.titleMedium)
                        Text(sessionMeta(s), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Text(hmText(s.durationSec), style = MaterialTheme.typography.titleMedium)
                }
                }
              }
            }
        }
        }
    }
    val widthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val bottom = if (widthDp >= 600) 32.dp else 180.dp
    val pad = me.m4sak1.wadachi.ui.common.barsPadding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = bottom)
    if (widthDp >= 840) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp), contentPadding = pad) { content(1) }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp), contentPadding = pad) { content(2) }
        }
    } else {
        LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(24.dp), contentPadding = pad) { content(0) }
    }
}

@Composable
private fun SectionTitle(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))

@Composable
private fun sessionMeta(s: me.m4sak1.wadachi.data.db.SessionEntity): String {
    val src = when (s.source) {
        me.m4sak1.wadachi.data.db.SessionSource.STOPWATCH -> stringResource(R.string.stopwatch)
        me.m4sak1.wadachi.data.db.SessionSource.POMODORO -> stringResource(R.string.pomodoro)
        me.m4sak1.wadachi.data.db.SessionSource.MANUAL -> return stringResource(R.string.manual_input)
    }
    val zone = ZoneId.systemDefault()
    fun t(ms: Long): String = LocalTime.ofInstant(Instant.ofEpochMilli(ms), zone).let { "%d:%02d".format(it.hour, it.minute) }
    val sets = if (s.source == me.m4sak1.wadachi.data.db.SessionSource.POMODORO && (s.completedSets ?: 0) > 0) stringResource(R.string.sets_n, s.completedSets ?: 0) + " · " else ""
    return "$src · $sets${t(s.startedAt)}–${t(s.endedAt)}"
}

@Composable
private fun WeekCard(st: HomeState, appear: () -> Float, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val todayDay = stringResource(R.string.home_today_day)
    val upcomingL = stringResource(R.string.upcoming)
    val restL = stringResource(R.string.rest_day)
    val studiedL = stringResource(R.string.studied_day)
    val levels = listOf(
        colors.surfaceContainerHighest, Color(0xFFFFB59C), Color(0xFFE9805A), Color(0xFFC9522A), Color(0xFFA8330F),
    )
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.primaryContainer).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(stringResource(R.string.home_week_trail), style = MaterialTheme.typography.titleLarge, color = colors.onPrimaryContainer)
                Text("THIS WEEK", style = WadachiTheme.text.eyebrow, color = colors.onPrimaryContainer)
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Bottom) {
                    // 連続の日数も、開いたときに数え上がる
                    val streakShown = (st.streak * me.m4sak1.wadachi.ui.theme.segment(appear(), 0.2f, 0.5f)).let { kotlin.math.ceil(it).toInt() }
                    Text("$streakShown", style = WadachiTheme.text.statNumber, color = colors.onPrimaryContainer)
                    Text(stringResource(R.string.home_streak_unit), style = MaterialTheme.typography.labelLarge, color = colors.onPrimaryContainer, modifier = Modifier.padding(bottom = 4.dp))
                }
                Text(stringResource(R.string.home_charms, st.omamori), style = MaterialTheme.typography.labelMedium, color = colors.onPrimaryContainer)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            st.week.forEachIndexed { i, c ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        // 曜日のマスは、左から順に弾んで出てくる
                        Modifier.popIn(appear, 0.2f + 0.045f * i).fillMaxWidth().aspectRatio(1f)
                            .clip(if (c.isToday) CircleShape else RoundedCornerShape(12.dp))
                            .background(if (c.isFuture) colors.surfaceContainerLow else levels[c.level])
                            .semantics {
                                contentDescription = when {
                                    c.isToday -> todayDay.format(c.date.dayOfMonth)
                                    c.isFuture -> upcomingL
                                    c.level == 0 -> restL
                                    else -> studiedL
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (c.isToday) Text("${c.date.dayOfMonth}", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(days[c.date.dayOfWeek.value - 1], style = WadachiTheme.text.eyebrow, color = colors.onPrimaryContainer)
                }
            }
        }
    }
}
