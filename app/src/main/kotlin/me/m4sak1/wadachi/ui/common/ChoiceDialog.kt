package me.m4sak1.wadachi.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/**
 * 選択肢から1つ選ぶダイアログ。選択肢は、つながった大きな行にして押しやすくする。
 * 選んでいる行は色で示す（チェックは付けない）。選ぶとすぐ閉じる。
 */
@Composable
fun <T> ChoiceDialog(
    title: String, options: List<T>, selected: T, label: (T) -> String,
    onDismiss: () -> Unit, onPick: (T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerHigh, tonalElevation = 0.dp) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = TextAlign.Center)
                Column(
                    Modifier.weight(1f, fill = false).heightIn(max = 420.dp).verticalScroll(rememberScrollState()).selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    options.forEachIndexed { i, o ->
                        val on = o == selected
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(groupShape(i, options.size))
                                .background(if (on) colors.primaryContainer else colors.surfaceContainerHighest)
                                .selectable(on, role = Role.RadioButton) { onPick(o); onDismiss() }
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                label(o), style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                color = if (on) colors.onPrimaryContainer else colors.onSurface,
                            )
                        }
                    }
                }
                Text(
                    androidx.compose.ui.res.stringResource(me.m4sak1.wadachi.R.string.close), style = MaterialTheme.typography.labelLarge, color = colors.primary, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).clickable(onClick = onDismiss)
                        .padding(vertical = 14.dp),
                )
            }
        }
    }
}
