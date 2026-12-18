package me.m4sak1.wadachi.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Animation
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.m4sak1.wadachi.BuildConfig
import me.m4sak1.wadachi.data.settings.DarkMode
import me.m4sak1.wadachi.ui.common.GroupTitle
import me.m4sak1.wadachi.ui.common.ScreenHeader
import me.m4sak1.wadachi.ui.common.SettingRow
import me.m4sak1.wadachi.ui.common.groupShape

private class Item(
    val icon: ImageVector, val title: String, val sub: String,
    val value: String = "", val primary: Boolean = true, val external: Boolean = false,
    val switch: Boolean? = null, val onSwitch: ((Boolean) -> Unit)? = null,
    val onClick: (() -> Unit)? = null, val swatches: Boolean = false,
)

private val fabColors = listOf(
    Triple(0xFFFF6F61, "コーラル", Color(0xFF1F1A16)),
    Triple(0xFFFF5A1F, "ビビッドオレンジ", Color.White),
    Triple(0xFF8C1D40, "ワイン", Color.White),
)

private enum class Picker { THEME, DAY_START, OVERRUN }

/** 設定（docs/spec.md §4.3、デザインキャンバスの Settings）。 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onSubjects: () -> Unit,
    onGoal: () -> Unit,
    onPomodoro: () -> Unit,
    onReminders: () -> Unit,
    onBackup: () -> Unit,
    onLicenses: () -> Unit,
    onOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val subjectCount by vm.subjectCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picker by remember { mutableStateOf<Picker?>(null) }
    fun open(url: String) = context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    val dayStart = if (s.dayStartHour < 12) "午前 ${s.dayStartHour}:00" else "午後 ${s.dayStartHour - 12}:00"
    val groups: List<Pair<String, List<Item>>> = listOf(
        "勉強" to listOf(
            Item(Icons.Rounded.Book, "科目", "並び替え・色・アーカイブ", "${subjectCount}件", onClick = onSubjects),
            Item(Icons.Rounded.Flag, "目標", "1日と1週間の目標時間", "", onClick = onGoal),
            Item(Icons.Rounded.Timer, "ポモドーロ", "集中・休憩・セット数", "${s.pomodoro.focusMinutes} / ${s.pomodoro.shortBreakMinutes} / ${s.pomodoro.longBreakMinutes}", onClick = onPomodoro),
        ),
        "通知" to listOf(
            Item(Icons.Rounded.Notifications, "リマインダー", "目標を達成した日は通知しない", "", onClick = onReminders),
            Item(Icons.Rounded.HourglassBottom, "止め忘れの確認", "長く計測が続いたら通知で確かめる", "${s.overrunCheckHours}時間", onClick = { picker = Picker.OVERRUN }),
            Item(Icons.Rounded.Vibration, "振動", "ポモドーロの切り替えで振動する", primary = false, switch = s.vibration, onSwitch = { v -> vm.update { it.copy(vibration = v) } }),
        ),
        "1日の区切り" to listOf(
            Item(Icons.Rounded.WbTwilight, "日付が変わる時刻", "深夜の勉強を前の日に数える", dayStart, onClick = { picker = Picker.DAY_START }),
        ),
        "見た目" to listOf(
            Item(Icons.Rounded.DarkMode, "テーマ", "ライト・ダーク・自動", themeLabel(s.darkMode), onClick = { picker = Picker.THEME }),
            Item(Icons.Rounded.Animation, "起動画面", "起動するときにロゴの動きを見せる", primary = false, switch = s.splash, onSwitch = { v -> vm.update { it.copy(splash = v) } }),
            Item(Icons.Rounded.RadioButtonChecked, "FAB の色", "開始ボタンの色", swatches = true),
        ),
        "データ" to listOf(
            Item(Icons.Rounded.Backup, "バックアップ", "書き出しと読み込み", onClick = onBackup),
            Item(Icons.Rounded.SystemUpdate, "アップデートの確認", "GitHub に新しい版があれば知らせる", primary = false, switch = s.updateCheckEnabled, onSwitch = { v -> vm.update { it.copy(updateCheckEnabled = v) } }),
        ),
        "このアプリについて" to listOf(
            Item(Icons.Rounded.Person, "運営者", "m4sak1", "m4sak1.me", primary = false, external = true, onClick = { open("https://m4sak1.me") }),
            Item(Icons.Rounded.Code, "ソースコード", "GitHub のリポジトリ", "GitHub", primary = false, external = true, onClick = { open("https://github.com/m4sa-k1/wadachi") }),
            Item(Icons.Rounded.LocalCafe, "開発を支援する", "Ko-fi で応援できます", "Ko-fi", external = true, onClick = { open("https://ko-fi.com/m4sak1") }),
            Item(Icons.Rounded.School, "使い方を見る", "はじめての説明をもう一度見る", primary = false, onClick = onOnboarding),
            Item(Icons.Rounded.Description, "オープンソースライセンス", "使っているライブラリとフォント", primary = false, onClick = onLicenses),
            Item(Icons.Rounded.PrivacyTip, "プライバシーポリシー", "記録は端末の中だけに保存します", primary = false, external = true, onClick = { open("https://m4sak1.me/wadachi/privacy") }),
            Item(Icons.Rounded.Info, "バージョン", "", "v${BuildConfig.VERSION_NAME}", primary = false),
        ),
    )

    LazyColumn(
        modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader("設定", "SETTINGS", onBack) }
        groups.forEach { (title, items) ->
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GroupTitle(title)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        items.forEachIndexed { i, it ->
                            SettingRow(
                                shape = groupShape(i, items.size),
                                icon = { Icon(it.icon, null, tint = MaterialTheme.colorScheme.let { c -> if (it.primary) c.onPrimaryContainer else c.onSurfaceVariant }) },
                                iconPrimary = it.primary,
                                title = it.title,
                                subtitle = it.sub.ifEmpty { null },
                                onClick = if (it.switch != null) ({ it.onSwitch?.invoke(!it.switch); Unit }) else it.onClick,
                                trailing = {
                                    when {
                                        it.switch != null -> Switch(
                                            checked = it.switch, onCheckedChange = it.onSwitch,
                                            modifier = Modifier.semantics { contentDescription = it.title },
                                            thumbContent = if (it.switch) ({ Icon(Icons.Rounded.Check, null, Modifier.size(16.dp)) }) else null,
                                        )
                                        it.swatches -> Swatches(s.fabColor) { c -> vm.update { st -> st.copy(fabColor = c) } }
                                        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (it.value.isNotEmpty()) Text(it.value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (it.onClick != null) Icon(
                                                if (it.external) Icons.Rounded.OpenInNew else Icons.Rounded.ChevronRight, null,
                                                Modifier.size(if (it.external) 18.dp else 20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    when (picker) {
        Picker.THEME -> ChoiceDialog("テーマ", DarkMode.entries, s.darkMode, ::themeLabel, { picker = null }) { v -> vm.update { it.copy(darkMode = v) } }
        Picker.DAY_START -> ChoiceDialog("日付が変わる時刻", (0..8).toList(), s.dayStartHour, { "午前 $it:00" }, { picker = null }) { v -> vm.update { it.copy(dayStartHour = v) } }
        Picker.OVERRUN -> ChoiceDialog("止め忘れの確認", listOf(1, 2, 3, 4, 6, 8, 12), s.overrunCheckHours, { "${it}時間" }, { picker = null }) { v -> vm.update { it.copy(overrunCheckHours = v) } }
        null -> Unit
    }
}

private fun themeLabel(m: DarkMode) = when (m) { DarkMode.AUTO -> "自動"; DarkMode.LIGHT -> "ライト"; DarkMode.DARK -> "ダーク" }

/** 丸い色見本。選んでいる色は角丸の四角になり、チェックが入る。 */
@Composable
private fun Swatches(selected: Long, onSelect: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        fabColors.forEach { (c, name, fg) ->
            val on = c == selected
            Box(
                Modifier.size(32.dp).clip(if (on) RoundedCornerShape(10.dp) else CircleShape).background(Color(c))
                    .clickable { onSelect(c) }.semantics { contentDescription = name },
                contentAlignment = Alignment.Center,
            ) { if (on) Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = fg) }
        }
    }
}

@Composable
private fun <T> ChoiceDialog(
    title: String, options: List<T>, selected: T, label: (T) -> String,
    onDismiss: () -> Unit, onPick: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { o ->
                    Row(
                        Modifier.fillMaxWidth().selectable(o == selected, role = Role.RadioButton) { onPick(o); onDismiss() }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(o == selected, null)
                        Text(label(o), Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("閉じる") } },
    )
}
