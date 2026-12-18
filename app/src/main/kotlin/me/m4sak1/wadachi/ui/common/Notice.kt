package me.m4sak1.wadachi.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** お知らせの中身。標準の Snackbar の内容に、左のアイコンを足したもの。 */
class NoticeVisuals(
    override val message: String,
    val icon: ImageVector,
    override val actionLabel: String? = null,
    override val duration: SnackbarDuration = SnackbarDuration.Short,
) : SnackbarVisuals {
    override val withDismissAction: Boolean get() = false
}

/** アプリの見た目のお知らせを出す。[actionLabel] を付けると、右に押せるボタンが出る（「元に戻す」など）。 */
suspend fun SnackbarHostState.notice(message: String, icon: ImageVector = Sym.Check, actionLabel: String? = null): SnackbarResult =
    showSnackbar(NoticeVisuals(message, icon, actionLabel))

/** お知らせを出す場所。標準の SnackbarHost の代わりに使う。 */
@Composable
fun NoticeHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { Notice(it) }
}

/** アプリのお知らせの見た目。角丸の明るい面に、丸いアイコンと文言、右に丸いボタン。 */
@Composable
private fun Notice(data: SnackbarData) {
    val colors = MaterialTheme.colorScheme
    val v = data.visuals
    val icon = (v as? NoticeVisuals)?.icon ?: Sym.Info
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = 56.dp)
            .shadow(6.dp, shape).clip(shape).background(colors.primaryContainer)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 10.dp, end = if (v.actionLabel != null) 8.dp else 20.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(colors.primary), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(20.dp), tint = colors.onPrimary)
        }
        Text(v.message, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = colors.onPrimaryContainer)
        v.actionLabel?.let { label ->
            Box(
                Modifier.heightIn(min = 40.dp).clip(CircleShape).background(colors.primary)
                    .clickable(role = Role.Button) { data.performAction() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.labelLarge, color = colors.onPrimary) }
        }
    }
}
