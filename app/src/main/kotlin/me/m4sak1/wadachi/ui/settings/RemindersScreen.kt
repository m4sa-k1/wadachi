package me.m4sak1.wadachi.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAlarm
import androidx.compose.material.icons.rounded.Check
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
            Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { ScreenHeader("リマインダー", "REMINDERS", onBack) }
            if (list.isEmpty()) item {
                Text("リマインダーはまだありません。下の「リマインダーを追加」から足せます。", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
            }
            items(list.size, key = { list[it].id }) { i ->
                val r = list[i]
                val fg = if (r.enabled) colors.onSurface else colors.outline
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainerLow).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "%d:%02d".format(r.minuteOfDay / 60, r.minuteOfDay % 60),
                            style = WadachiTheme.text.hero.copy(fontSize = 56.sp, lineHeight = 60.sp), color = fg,
                            modifier = Modifier.clickable { editing = r }.semantics { contentDescription = "${r.minuteOfDay / 60}時${r.minuteOfDay % 60}分を変える" },
                        )
                        Switch(
                            r.enabled, { v -> vm.save(r.copy(enabled = v)); if (v) askPermission() },
                            thumbContent = if (r.enabled) ({ Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }) else null,
                        )
                    }
                    Row(Modifier.fillMaxWidth().semantics { contentDescription = "曜日" }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        "月火水木金土日".forEachIndexed { d, label ->
                            val day = DayOfWeek.of(d + 1)
                            val on = ReminderTime.isOn(r.daysOfWeek, day)
                            Box(
                                Modifier.weight(1f).height(40.dp).clip(if (on) CircleShape else RoundedCornerShape(12.dp))
                                    .background(if (on) (if (r.enabled) colors.primary else colors.outline.copy(alpha = 0.4f)) else colors.surfaceContainerHigh)
                                    .clickable { vm.save(r.copy(daysOfWeek = ReminderTime.toggle(r.daysOfWeek, day))) },
                                contentAlignment = Alignment.Center,
                            ) { Text("$label", style = MaterialTheme.typography.labelLarge, color = if (on && r.enabled) colors.onPrimary else colors.onSurfaceVariant) }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val next = if (r.enabled) ReminderTime.next(r.minuteOfDay, r.daysOfWeek, java.time.Instant.now(), java.time.ZoneId.systemDefault()) else null
                        Text(
                            ReminderTime.label(r.daysOfWeek) + " · " + when {
                                !r.enabled -> "オフ"
                                next == null -> "曜日を選んでください"
                                next.toLocalDate() == java.time.LocalDate.now() -> "次は今日 %d:%02d".format(next.hour, next.minute)
                                else -> "次は ${next.monthValue}/${next.dayOfMonth} %d:%02d".format(next.hour, next.minute)
                            },
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                        )
                        TextButton({ vm.delete(r.id) }) { Text("削除") }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle("届く通知")
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLow).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("wadachi", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                        Text("今日の轍をのばしましょう", style = MaterialTheme.typography.titleSmall)
                        Text("今日は 1h 10m。目標の 3h まで、あと 1h 50m です。", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(top = 4.dp)) {
                            Text("始める", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            Text("あとで", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        }
                    }
                    Text("「始める」を押すと、計測開始シートが開きます。目標に届いた日は通知しません（目標の設定で変えられます）。", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
        Button(
            onClick = { adding = true },
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp).height(56.dp),
        ) { Icon(Icons.Rounded.AddAlarm, null); Text("リマインダーを追加", Modifier.padding(start = 8.dp)) }
    }

    if (adding) TimeDialog("時刻", 19 * 60, { adding = false }) { m -> vm.add(m); adding = false; askPermission() }
    editing?.let { r -> TimeDialog("時刻", r.minuteOfDay, { editing = null }) { m -> vm.save(r.copy(minuteOfDay = m)); editing = null } }
}
