package me.m4sak1.wadachi.i18n

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import me.m4sak1.wadachi.R
import me.m4sak1.wadachi.ui.common.Sym
import me.m4sak1.wadachi.ui.common.groupShape

/** 言語を1つ選ぶ一覧（はじめての説明と設定の両方で使う）。 */
@Composable
fun LanguageList(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        AppLanguage.tags.forEachIndexed { i, tag ->
            val on = tag == selected
            val radius by animateDpAsState(if (on) 14.dp else 20.dp, label = "mark")
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(groupShape(i, AppLanguage.tags.size))
                    .background(if (on) colors.secondaryContainer else colors.surfaceContainerLow)
                    .selectable(on, role = Role.RadioButton) { onSelect(tag) }
                    .padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(radius)).background(if (on) colors.primary else colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    if (tag.isEmpty()) Icon(Sym.Language, null, Modifier.size(22.dp), tint = if (on) colors.onPrimary else colors.onSurfaceVariant)
                    else Text(
                        when (tag) { "ja" -> "あ"; "en" -> "A"; "zh-Hans" -> "简"; else -> "繁" },
                        style = MaterialTheme.typography.titleMedium, color = if (on) colors.onPrimary else colors.onSurfaceVariant,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(AppLanguage.nativeName(tag) ?: stringResource(R.string.lang_system), style = MaterialTheme.typography.titleMedium)
                    if (tag.isEmpty()) Text(stringResource(R.string.lang_system_sub), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                if (on) Icon(Sym.Check, null, tint = colors.primary)
            }
        }
    }
}
