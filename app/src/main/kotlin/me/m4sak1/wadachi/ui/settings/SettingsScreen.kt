package me.m4sak1.wadachi.ui.settings

import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.verticalScroll
import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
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
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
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
    /** アイコンの代わりに出す他社の公式ロゴ（ベクター）。ロゴの決まりに従い、明るいテーマは黒、暗いテーマは白の1色で出す。 */
    val brand: Int? = null,
    /** ドット絵なので、ぼかさずに拡大・縮小する。 */
    val pixelArt: Boolean = false,
)

private val fabColors = listOf(
    Triple(0xFFFF6F61, R.string.fab_coral, Color(0xFF1F1A16)),
    Triple(0xFFFF5A1F, R.string.fab_orange, Color.White),
    Triple(0xFF8C1D40, R.string.fab_wine, Color.White),
)

private enum class Picker { THEME, DAY_START, OVERRUN, LANGUAGE }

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
    val context = LocalContext.current
    val subjectCount by vm.subjectCount.collectAsStateWithLifecycle()
    val reminder by vm.reminderLabel.collectAsStateWithLifecycle()
    val reminderLabel = reminder?.let { (m, more) -> clockLabel(m).let { t -> if (more > 0) stringResource(R.string.rem_more, t, more) else t } } ?: stringResource(R.string.none)
    var lang by remember { mutableStateOf(me.m4sak1.wadachi.i18n.AppLanguage.current(context)) }
    var picker by remember { mutableStateOf<Picker?>(null) }
    // 開けるアプリが無いときは何もしない
    fun open(url: String) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }

    val dayStart = clockLabel(s.dayStartMinute)
    val groups: List<Pair<String, List<Item>>> = listOf(
        stringResource(R.string.grp_study) to listOf(
            Item(Sym.Book, stringResource(R.string.subjects), stringResource(R.string.set_subjects_sub), stringResource(R.string.count_n, subjectCount), onClick = onSubjects),
            Item(Sym.Flag, stringResource(R.string.goal), stringResource(R.string.set_goal_sub), "", onClick = onGoal),
            Item(Sym.Timer, stringResource(R.string.pomodoro), stringResource(R.string.set_pomo_sub), "${s.pomodoro.focusMinutes} / ${s.pomodoro.shortBreakMinutes} / ${s.pomodoro.longBreakMinutes}", onClick = onPomodoro),
        ),
        stringResource(R.string.grp_notify) to listOf(
            Item(Sym.Notifications, stringResource(R.string.reminders), stringResource(R.string.set_rem_sub), reminderLabel, onClick = onReminders),
            Item(Sym.HourglassBottom, stringResource(R.string.overrun), stringResource(R.string.set_overrun_sub), stringResource(R.string.hours_n, s.overrunCheckHours), onClick = { picker = Picker.OVERRUN }),
            Item(Sym.Vibration, stringResource(R.string.vibration), stringResource(R.string.set_vib_sub), primary = false, switch = s.vibration, onSwitch = { v -> vm.update { it.copy(vibration = v) } }),
        ),
        stringResource(R.string.grp_daystart) to listOf(
            Item(Sym.WbTwilight, stringResource(R.string.daystart), stringResource(R.string.set_daystart_sub), dayStart, onClick = { picker = Picker.DAY_START }),
        ),
        stringResource(R.string.grp_look) to listOf(
            Item(Sym.Language, stringResource(R.string.language), stringResource(R.string.set_lang_sub), me.m4sak1.wadachi.i18n.AppLanguage.nativeName(lang) ?: stringResource(R.string.lang_system), onClick = { picker = Picker.LANGUAGE }),
            Item(Sym.DarkMode, stringResource(R.string.theme), stringResource(R.string.set_theme_sub), stringResource(themeLabel(s.darkMode)), onClick = { picker = Picker.THEME }),
            Item(Sym.Animation, stringResource(R.string.splash), stringResource(R.string.set_splash_sub), primary = false, switch = s.splash, onSwitch = { v -> vm.update { it.copy(splash = v) } }),
            // 選んでいないあいだは、端末の「アニメーションを削除」に合わせた状態を出す
            Item(Sym.Pause, stringResource(R.string.reduce_motion), stringResource(R.string.set_reduce_sub), primary = false, switch = me.m4sak1.wadachi.ui.theme.reduceMotion(), onSwitch = { v -> vm.update { it.copy(reduceMotion = v) } }),
            Item(Sym.RadioButtonChecked, stringResource(R.string.fab_color), stringResource(R.string.set_fab_sub), swatches = true),
        ),
        stringResource(R.string.grp_data) to listOf(
            Item(Sym.Backup, stringResource(R.string.backup), stringResource(R.string.set_backup_sub), onClick = onBackup),
            Item(Sym.SystemUpdate, stringResource(R.string.update_check), stringResource(R.string.set_update_sub), primary = false, switch = s.updateCheckEnabled, onSwitch = { v -> vm.update { it.copy(updateCheckEnabled = v) } }),
        ),
        stringResource(R.string.grp_about) to listOf(
            Item(Sym.Person, stringResource(R.string.operator), "m4sak1", "m4sak1.me", primary = false, external = true, avatar = me.m4sak1.wadachi.R.drawable.operator_avatar, pixelArt = true, onClick = { open("https://m4sak1.me") }),
            Item(Sym.Mail, stringResource(R.string.contact), "sup@m4sak1.me", primary = false, external = true, onClick = { open(contactMailUri(context)) }),
            Item(Sym.Code, stringResource(R.string.source_code), stringResource(R.string.set_source_sub), "GitHub", primary = false, external = true, brand = me.m4sak1.wadachi.R.drawable.ic_github_mark, onClick = { open("https://github.com/m4sa-k1/wadachi") }),
            Item(Sym.LocalCafe, stringResource(R.string.support_dev), stringResource(R.string.set_support_sub), "Ko-fi", external = true, avatar = me.m4sak1.wadachi.R.drawable.kofi_icon, onClick = { open("https://ko-fi.com/m4sak1") }),
            Item(Sym.School, stringResource(R.string.see_howto), stringResource(R.string.set_howto_sub), primary = false, onClick = onOnboarding),
            Item(Sym.Description, stringResource(R.string.licenses), stringResource(R.string.set_lic_sub), primary = false, onClick = onLicenses),
            Item(Sym.PrivacyTip, stringResource(R.string.privacy), stringResource(R.string.set_privacy_sub), primary = false, external = true, onClick = { open("https://m4sak1.me/app/wadachi/privacy") }),
            Item(Sym.Delete, stringResource(R.string.data_deletion), stringResource(R.string.set_data_deletion_sub), primary = false, external = true, onClick = { open("https://m4sak1.me/app/wadachi/data-deletion/") }),
            Item(Sym.Info, stringResource(R.string.version), "", "v${BuildConfig.VERSION_NAME}", primary = false),
        ),
    )

    LazyColumn(
        modifier,
        contentPadding = barsPadding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item { ScreenHeader(stringResource(R.string.settings), "SETTINGS", onBack) }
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
                                    val b = it.brand
                                    if (b != null) Icon(
                                        androidx.compose.ui.res.painterResource(b), null, Modifier.size(24.dp),
                                        tint = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color.White else Color.Black,
                                    ) else if (a != null) androidx.compose.foundation.Image(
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

    val themeNames = DarkMode.entries.associateWith { stringResource(themeLabel(it)) }
    when (picker) {
        Picker.THEME -> ChoiceDialog(stringResource(R.string.theme), DarkMode.entries, s.darkMode, { themeNames.getValue(it) }, { picker = null }) { v -> vm.update { it.copy(darkMode = v) } }
        Picker.DAY_START -> me.m4sak1.wadachi.ui.log.TimeDialog(stringResource(R.string.daystart), s.dayStartMinute, { picker = null }) { v ->
            vm.update { it.copy(dayStartMinute = v) }; picker = null
        }
        Picker.OVERRUN -> OverrunDialog(s.overrunCheckHours, { picker = null }) { v -> vm.update { it.copy(overrunCheckHours = v) }; picker = null }
        Picker.LANGUAGE -> androidx.compose.material3.AlertDialog(
            onDismissRequest = { picker = null },
            title = { Text(stringResource(R.string.language)) },
            text = {
                Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    me.m4sak1.wadachi.i18n.LanguageList(lang, { t ->
                        lang = t; picker = null
                        me.m4sak1.wadachi.i18n.AppLanguage.set(context, t, context as? android.app.Activity)
                    })
                }
            },
            confirmButton = { androidx.compose.material3.TextButton({ picker = null }) { Text(stringResource(R.string.close)) } },
        )
        null -> Unit
    }
}

/**
 * お問い合わせのメール。本文の下に、調べるときに使う端末の情報を前もって入れておく。
 * 入れるのはアプリと Android の版、機種、言語だけで、利用者を特定できる情報は入れない。
 */
private fun contactMailUri(context: android.content.Context): String {
    val info = listOf(
        "",
        "",
        "――――――――――",
        context.getString(R.string.mail_note),
        "${context.getString(R.string.mail_app)}: wadachi v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        "Android: ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})",
        "${context.getString(R.string.mail_device)}: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}",
        "${context.getString(R.string.mail_lang)}: ${java.util.Locale.getDefault().toLanguageTag()}",
    ).joinToString("\n")
    return "mailto:sup@m4sak1.me?subject=" + Uri.encode(context.getString(R.string.mail_subject)) + "&body=" + Uri.encode(info)
}

/** 「4:00」の形（24時間）。[minute] は 0時からの分。 */
private fun clockLabel(minute: Int): String {
    val m = ((minute % 1440) + 1440) % 1440
    return "%d:%02d".format(m / 60, m % 60)
}

/** 止め忘れの確認までの時間を、ダイヤルを回して選ぶ（1〜12時間）。 */
@Composable
private fun OverrunDialog(initial: Int, onDismiss: () -> Unit, onOk: (Int) -> Unit) {
    var hours by remember { mutableStateOf(initial.coerceIn(1, 12)) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.overrun)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.hours_n, hours), style = me.m4sak1.wadachi.ui.theme.WadachiTheme.text.hero.copy(fontSize = 56.sp))
                Text(stringResource(R.string.overrun_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                me.m4sak1.wadachi.ui.common.RotaryDial(hours, 1..12, 3, { hours = it }, stringResource(R.string.overrun_dial_cd))
            }
        },
        confirmButton = { androidx.compose.material3.TextButton({ onOk(hours) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { androidx.compose.material3.TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun themeLabel(m: DarkMode) = when (m) { DarkMode.AUTO -> R.string.theme_auto; DarkMode.LIGHT -> R.string.theme_light; DarkMode.DARK -> R.string.theme_dark }

/**
 * 丸い色見本。選んでいる色は角丸の四角になり、チェックが入る。
 * 切り替えると、角の丸みと大きさがばね（M3 Expressive の速い空間の動き）で移り、
 * チェックは小さく弾んで現れ、外れた色からは縮んで消える。
 */
@Composable
private fun Swatches(selected: Long, onSelect: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        fabColors.forEach { (c, nameRes, fg) ->
            val on = c == selected
            val name = stringResource(nameRes)
            // 速い空間の動き（少し弾む）と、速い効果の動き（弾まない）
            val spatial = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.6f, stiffness = 800f)
            val effects = androidx.compose.animation.core.spring<Float>(dampingRatio = 1f, stiffness = 3800f)
            // 0 は丸、1 は角丸の四角
            val morph by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, spatial, label = "swatchShape")
            val check by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, spatial, label = "swatchCheck")
            val alpha by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, effects, label = "swatchCheckAlpha")
            val press = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val pressed by press.collectIsPressedAsState()
            val squeeze by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.88f else 1f, spatial, label = "swatchPress")
            val radius = (16f - 6f * morph.coerceIn(0f, 1.2f)).coerceAtLeast(4f).dp
            Box(
                Modifier.size(36.dp).graphicsLayer { scaleX = squeeze; scaleY = squeeze },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(radius)).background(Color(c))
                        .clickable(interactionSource = press, indication = androidx.compose.material3.ripple()) { onSelect(c) }
                        .semantics { contentDescription = name; this.selected = on },
                    contentAlignment = Alignment.Center,
                ) {
                    if (check > 0.01f || alpha > 0.01f) Icon(
                        Sym.Check, null,
                        Modifier.size(18.dp).graphicsLayer { scaleX = check; scaleY = check; this.alpha = alpha },
                        tint = fg,
                    )
                }
            }
        }
    }
}
