package me.m4sak1.wadachi.ui.settings

import me.m4sak1.wadachi.ui.common.barsPadding
import me.m4sak1.wadachi.ui.common.ChoiceDialog

import me.m4sak1.wadachi.ui.common.Sym

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.imageResource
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
    /** アイコンの代わりに出す画像（運営者のアイコン、Ko-fi のアイコン）。 */
    val avatar: Int? = null,
    /** ドット絵なので、ぼかさずに拡大・縮小する。 */
    val pixelArt: Boolean = false,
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
    val reminderLabel by vm.reminderLabel.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picker by remember { mutableStateOf<Picker?>(null) }
    // 開けるアプリが無いときは何もしない
    fun open(url: String) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }

    val dayStart = clockLabel(s.dayStartMinute)
    val groups: List<Pair<String, List<Item>>> = listOf(
        "勉強" to listOf(
            Item(Sym.Book, "科目", "並び替え・色・アーカイブ", "${subjectCount}件", onClick = onSubjects),
            Item(Sym.Flag, "目標", "1日と1週間の目標時間", "", onClick = onGoal),
            Item(Sym.Timer, "ポモドーロ", "集中・休憩・セット数", "${s.pomodoro.focusMinutes} / ${s.pomodoro.shortBreakMinutes} / ${s.pomodoro.longBreakMinutes}", onClick = onPomodoro),
        ),
        "通知" to listOf(
            Item(Sym.Notifications, "リマインダー", "目標を達成した日は通知しない", reminderLabel, onClick = onReminders),
            Item(Sym.HourglassBottom, "止め忘れの確認", "長く計測が続いたら通知で確かめる", "${s.overrunCheckHours}時間", onClick = { picker = Picker.OVERRUN }),
            Item(Sym.Vibration, "振動", "ポモドーロの切り替えで振動する", primary = false, switch = s.vibration, onSwitch = { v -> vm.update { it.copy(vibration = v) } }),
        ),
        "1日の区切り" to listOf(
            Item(Sym.WbTwilight, "日付が変わる時刻", "深夜の勉強を前の日に数える", dayStart, onClick = { picker = Picker.DAY_START }),
        ),
        "見た目" to listOf(
            Item(Sym.DarkMode, "テーマ", "ライト・ダーク・自動", themeLabel(s.darkMode), onClick = { picker = Picker.THEME }),
            Item(Sym.Animation, "起動画面", "起動するときにロゴの動きを見せる", primary = false, switch = s.splash, onSwitch = { v -> vm.update { it.copy(splash = v) } }),
            Item(Sym.RadioButtonChecked, "FAB の色", "開始ボタンの色", swatches = true),
        ),
        "データ" to listOf(
            Item(Sym.Backup, "バックアップ", "書き出しと読み込み", onClick = onBackup),
            Item(Sym.SystemUpdate, "アップデートの確認", "GitHub に新しい版があれば知らせる", primary = false, switch = s.updateCheckEnabled, onSwitch = { v -> vm.update { it.copy(updateCheckEnabled = v) } }),
        ),
        "このアプリについて" to listOf(
            Item(Sym.Person, "運営者", "m4sak1", "m4sak1.me", primary = false, external = true, avatar = me.m4sak1.wadachi.R.drawable.operator_avatar, pixelArt = true, onClick = { open("https://m4sak1.me") }),
            Item(Sym.Mail, "お問い合わせ", "sup@m4sak1.me", primary = false, external = true, onClick = { open(contactMailUri()) }),
            Item(Sym.Code, "ソースコード", "GitHub のリポジトリ", "GitHub", primary = false, external = true, avatar = me.m4sak1.wadachi.R.drawable.github_icon, onClick = { open("https://github.com/m4sa-k1/wadachi") }),
            Item(Sym.LocalCafe, "開発を支援する", "Ko-fi で応援できます", "Ko-fi", external = true, avatar = me.m4sak1.wadachi.R.drawable.kofi_icon, onClick = { open("https://ko-fi.com/m4sak1") }),
            Item(Sym.School, "使い方を見る", "はじめての説明をもう一度見る", primary = false, onClick = onOnboarding),
            Item(Sym.Description, "オープンソースライセンス", "使っているライブラリとフォント", primary = false, onClick = onLicenses),
            Item(Sym.PrivacyTip, "プライバシーポリシー", "記録は端末の中だけに保存します", primary = false, external = true, onClick = { open("https://m4sak1.me/app/wadachi/privacy") }),
            Item(Sym.Info, "バージョン", "", "v${BuildConfig.VERSION_NAME}", primary = false),
        ),
    )

    LazyColumn(
        modifier,
        contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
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
                                icon = {
                                    val a = it.avatar
                                    if (a != null) androidx.compose.foundation.Image(
                                        androidx.compose.ui.graphics.ImageBitmap.imageResource(a), null,
                                        Modifier.size(40.dp),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        filterQuality = if (it.pixelArt) androidx.compose.ui.graphics.FilterQuality.None else androidx.compose.ui.graphics.FilterQuality.Medium,
                                    ) else Icon(it.icon, null, tint = MaterialTheme.colorScheme.let { c -> if (it.primary) c.onPrimaryContainer else c.onSurfaceVariant })
                                },
                                iconPrimary = it.primary,
                                title = it.title,
                                subtitle = it.sub.ifEmpty { null },
                                onClick = if (it.switch != null) ({ it.onSwitch?.invoke(!it.switch); Unit }) else it.onClick,
                                trailing = {
                                    when {
                                        it.switch != null -> Switch(
                                            checked = it.switch, onCheckedChange = it.onSwitch,
                                            modifier = Modifier.semantics { contentDescription = it.title },
                                            thumbContent = if (it.switch) ({ Icon(Sym.Check, null, Modifier.size(16.dp)) }) else null,
                                        )
                                        it.swatches -> Swatches(s.fabColor) { c -> vm.update { st -> st.copy(fabColor = c) } }
                                        else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            if (it.value.isNotEmpty()) Text(it.value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            if (it.onClick != null) Icon(
                                                if (it.external) Sym.OpenInNew else Sym.ChevronRight, null,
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
        Picker.DAY_START -> me.m4sak1.wadachi.ui.log.TimeDialog("日付が変わる時刻", s.dayStartMinute, { picker = null }) { v ->
            vm.update { it.copy(dayStartMinute = v) }; picker = null
        }
        Picker.OVERRUN -> OverrunDialog(s.overrunCheckHours, { picker = null }) { v -> vm.update { it.copy(overrunCheckHours = v) }; picker = null }
        null -> Unit
    }
}

/**
 * お問い合わせのメール。本文の下に、調べるときに使う端末の情報を前もって入れておく。
 * 入れるのはアプリと Android の版、機種、言語だけで、利用者を特定できる情報は入れない。
 */
private fun contactMailUri(): String {
    val info = listOf(
        "",
        "",
        "――――――――――",
        "以下は、不具合を調べるために使います。削除しないでください。",
        "アプリ: wadachi v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        "Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})",
        "機種: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
        "言語: ${java.util.Locale.getDefault().toLanguageTag()}",
    ).joinToString("\n")
    return "mailto:sup@m4sak1.me?subject=" + Uri.encode("wadachi へのお問い合わせ") + "&body=" + Uri.encode(info)
}

/** 「午前 4:00」の形。[minute] は 0時からの分。 */
private fun clockLabel(minute: Int): String {
    val m = ((minute % 1440) + 1440) % 1440
    val h = m / 60
    return "%s %d:%02d".format(if (h < 12) "午前" else "午後", if (h % 12 == 0 && h >= 12) 12 else h % 12, m % 60)
}

/** 止め忘れの確認までの時間を、ダイヤルを回して選ぶ（1〜12時間）。 */
@Composable
private fun OverrunDialog(initial: Int, onDismiss: () -> Unit, onOk: (Int) -> Unit) {
    var hours by remember { mutableStateOf(initial.coerceIn(1, 12)) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("止め忘れの確認") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${hours}時間", style = me.m4sak1.wadachi.ui.theme.WadachiTheme.text.hero.copy(fontSize = 56.sp))
                Text("計測がこの時間を超えたら、通知で確かめます", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                me.m4sak1.wadachi.ui.common.RotaryDial(hours, 1..12, 3, { hours = it }, "止め忘れの確認までの時間")
            }
        },
        confirmButton = { androidx.compose.material3.TextButton({ onOk(hours) }) { Text("決定") } },
        dismissButton = { androidx.compose.material3.TextButton(onDismiss) { Text("キャンセル") } },
    )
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
            ) { if (on) Icon(Sym.Check, null, Modifier.size(18.dp), tint = fg) }
        }
    }
}
