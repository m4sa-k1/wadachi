package me.m4sak1.wadachi.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * つながったボタンで1つを選ぶ（Material 3 Expressive の connected button group）。
 * 選ぶと、そのボタンは角がすべて丸くなり、押しているあいだは少しつぶれる。形の変化は M3 のバネの動き。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ConnectedToggleGroup(
    options: List<Pair<T, String>>,
    selected: T,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    /** 項目名の下に2段目として出す文字（分など）。あると、切れずに2行で並ぶ。 */
    secondary: Map<T, String>? = null,
    onSelect: (T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { i, (value, label) ->
            ToggleButton(
                checked = value == selected,
                onCheckedChange = { onSelect(value) },
                modifier = Modifier.weight(1f).height(height).semantics { role = Role.RadioButton },
                shapes = when {
                    options.size == 1 -> androidx.compose.material3.ToggleButtonShapes(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        pressedShape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        checkedShape = androidx.compose.foundation.shape.CircleShape,
                    )
                    i == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    i == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = androidx.compose.material3.ToggleButtonColors(
                    containerColor = colors.surfaceContainerHigh,
                    contentColor = colors.onSurface,
                    disabledContainerColor = colors.onSurface.copy(alpha = 0.1f),
                    disabledContentColor = colors.onSurface.copy(alpha = 0.38f),
                    checkedContainerColor = colors.primary,
                    checkedContentColor = colors.onPrimary,
                ),
            ) {
                val sub = secondary?.get(value)
                if (sub == null) Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                else androidx.compose.foundation.layout.Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(sub, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }
            }
        }
    }
}

/**
 * 1つずつオン・オフできるボタン（曜日など）。M3 Expressive のトグルボタンと同じく、
 * オフは丸、オンは角の丸い四角に形が変わる。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShapeToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    ToggleButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        // M3 Expressive のトグル: オフは丸、押すとつぶれ、オンは角の丸い四角
        shapes = androidx.compose.material3.ToggleButtonShapes(
            shape = androidx.compose.foundation.shape.CircleShape,
            pressedShape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            checkedShape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        ),
        colors = androidx.compose.material3.ToggleButtonColors(
            containerColor = colors.surfaceContainerHigh,
            contentColor = colors.onSurfaceVariant,
            disabledContainerColor = colors.onSurface.copy(alpha = 0.1f),
            disabledContentColor = colors.onSurface.copy(alpha = 0.38f),
            checkedContainerColor = if (dimmed) colors.outline.copy(alpha = 0.4f) else colors.primary,
            checkedContentColor = if (dimmed) colors.onSurfaceVariant else colors.onPrimary,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) { Text(label, style = MaterialTheme.typography.labelLarge) }
}
