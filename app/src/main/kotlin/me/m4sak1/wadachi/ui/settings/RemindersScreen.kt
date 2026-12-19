package me.m4sak1.wadachi.ui.settings

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import me.m4sak1.wadachi.ui.common.barsPadding
import me.m4sak1.wadachi.ui.common.Sym

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.m4sak1.wadachi.data.db.ReminderEntity
import me.m4sak1.wadachi.data.repo.ReminderRepository
import me.m4sak1.wadachi.domain.ReminderTime
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.ScreenHeader
import me.m4sak1.wadachi.ui.log.TimeDialog
import me.m4sak1.wadachi.ui.theme.WadachiTheme

@HiltViewModel
class RemindersViewModel @Inject constructor(private val repo: ReminderRepository) : ViewModel() {
    val reminders = repo.all.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun add(minute: Int) { viewModelScope.launch { repo.add(minute) } }
    fun save(r: ReminderEntity) { viewModelScope.launch { repo.save(r) } }
    fun delete(id: String) { viewModelScope.launch { repo.delete(id) } }
}

/** リマインダー（docs/spec.md §3 F8、§4.3）。 */
@Composable
fun RemindersScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: RemindersViewModel = hiltViewModel()) {
    val locale = androidx.compose.ui.platform.LocalContext.current.resources.configuration.locales[0]
    val changeCd = stringResource(R.string.rem_change_cd)
    val weekdaysCd = stringResource(R.string.weekdays_cd)
    val list by vm.reminders.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }
    var adding by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }

    fun askPermission() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(), contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { ScreenHeader(stringResource(R.string.reminders), "REMINDERS", onBack) }
            if (list.isEmpty()) item {
                Text(stringResource(R.string.rem_none), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
            }
            items(list.size, key = { list[it].id }) { i ->
                val r = list[i]
                val fg = if (r.enabled) colors.onSurface else colors.outline
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainerLow).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "%d:%02d".format(r.minuteOfDay / 60, r.minuteOfDay % 60),
                            style = WadachiTheme.text.hero.copy(fontSize = 56.sp, lineHeight = 60.sp), color = fg,
                            modifier = Modifier.clickable { editing = r }.semantics { contentDescription = changeCd.format(r.minuteOfDay / 60, r.minuteOfDay % 60) },
                        )
                        Switch(
                            r.enabled, { v -> vm.save(r.copy(enabled = v)); if (v) askPermission() },
                            thumbContent = if (r.enabled) ({ Icon(Sym.Check, null, Modifier.size(16.dp)) }) else null,
                        )
                    }
                    Row(Modifier.fillMaxWidth().semantics { contentDescription = weekdaysCd }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0 until 7).forEach { d ->
                            val day = DayOfWeek.of(d + 1)
                            val label = me.m4sak1.wadachi.ui.common.weekdayNarrow(day, locale)
                            val on = ReminderTime.isOn(r.daysOfWeek, day)
                            me.m4sak1.wadachi.ui.common.ShapeToggle(
                                "$label", on, { vm.save(r.copy(daysOfWeek = ReminderTime.toggle(r.daysOfWeek, day))) },
                                Modifier.weight(1f).height(40.dp), dimmed = !r.enabled,
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val next = if (r.enabled) ReminderTime.next(r.minuteOfDay, r.daysOfWeek, java.time.Instant.now(), java.time.ZoneId.systemDefault()) else null
                        Text(
                            daysLabel(r.daysOfWeek) + " · " + when {
                                !r.enabled -> stringResource(R.string.off)
                                next == null -> stringResource(R.string.rem_pick_days)
                                next.toLocalDate() == java.time.LocalDate.now() -> stringResource(R.string.rem_next_today, "%d:%02d".format(next.hour, next.minute))
                                else -> stringResource(R.string.rem_next, me.m4sak1.wadachi.ui.common.monthDay(next.toLocalDate(), locale), "%d:%02d".format(next.hour, next.minute))
                            },
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                        )
                        TextButton({ vm.delete(r.id) }) { Text(stringResource(R.string.delete_short)) }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle(stringResource(R.string.rem_preview))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLow).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("wadachi", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                        Text(stringResource(R.string.rem_title), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.rem_preview_body), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Text(stringResource(R.string.start_short), style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            Text(stringResource(R.string.later), style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        }
                    }
                    Text(stringResource(R.string.rem_note), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
        Button(
            onClick = { adding = true },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).height(56.dp),
        ) { Icon(Sym.AddAlarm, null); Text(stringResource(R.string.add_reminder), Modifier.padding(start = 8.dp)) }
    }

    if (adding) TimeDialog(stringResource(R.string.time_of_day), 19 * 60, { adding = false }) { m -> vm.add(m); adding = false; askPermission() }
    editing?.let { r -> TimeDialog(stringResource(R.string.time_of_day), r.minuteOfDay, { editing = null }) { m -> vm.save(r.copy(minuteOfDay = m)); editing = null } }
}

/** 「平日」「土日」「毎日」「月・水」のような短い言い方（表示言語に合わせる）。 */
@Composable
private fun daysLabel(mask: Int): String {
    val m = mask and ReminderTime.ALL
    val locale = androidx.compose.ui.platform.LocalContext.current.resources.configuration.locales[0]
    return when (m) {
        ReminderTime.ALL -> stringResource(R.string.every_day)
        ReminderTime.WEEKDAYS -> stringResource(R.string.weekdays)
        ReminderTime.WEEKEND -> stringResource(R.string.weekend)
        0 -> stringResource(R.string.no_days)
        else -> (0 until 7).filter { m and (1 shl it) != 0 }
            .joinToString(stringResource(R.string.list_sep)) { me.m4sak1.wadachi.ui.common.weekdayNarrow(DayOfWeek.of(it + 1), locale) }
    }
}
