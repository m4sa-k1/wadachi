package me.m4sak1.wadachi.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.gestures.draggable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.customActions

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

/** アプリのお知らせの見た目。角丸の明るい面に、丸いアイコンと文言、右に丸いボタン。左右にはらうと消える。 */
@Composable
private fun Notice(data: SnackbarData) {
    val closeLabel = androidx.compose.ui.res.stringResource(me.m4sak1.wadachi.R.string.close)
    val colors = MaterialTheme.colorScheme
    val v = data.visuals
    val icon = (v as? NoticeVisuals)?.icon ?: Sym.Info
    val shape = RoundedCornerShape(24.dp)
    // 指で左右にはらうと消える。位置は指にそのまま付いていき、離したら速さを引き継いで抜けるか、元へ戻る
    var dx by androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    var width by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(1) }
    val drag = androidx.compose.foundation.gestures.rememberDraggableState { d -> dx += d }
    Row(
        Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(min = 48.dp)
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .graphicsLayer {
                translationX = dx
                // 影は付けない（はらうときに影だけが残って見えるため）。少しずつ薄くする
                alpha = 1f - (kotlin.math.abs(dx) / width).coerceIn(0f, 1f) * 0.7f
            }
            .draggable(
                drag, androidx.compose.foundation.gestures.Orientation.Horizontal,
                onDragStopped = { velocity ->
                    val far = kotlin.math.abs(dx) > width * 0.25f || kotlin.math.abs(velocity) > 1000f
                    if (far) {
                        val dir = if (velocity != 0f && kotlin.math.abs(velocity) > 1000f) kotlin.math.sign(velocity) else kotlin.math.sign(dx).takeIf { it != 0f } ?: 1f
                        androidx.compose.animation.core.animate(
                            dx, dir * width * 1.2f, initialVelocity = velocity,
                            animationSpec = androidx.compose.animation.core.tween(180, easing = androidx.compose.animation.core.LinearOutSlowInEasing),
                        ) { v, _ -> dx = v }
                        data.dismiss()
                    } else {
                        androidx.compose.animation.core.animate(dx, 0f, initialVelocity = velocity, animationSpec = androidx.compose.animation.core.spring(0.8f, 600f)) { v, _ -> dx = v }
                    }
                },
            )
            .semantics { customActions = listOf(androidx.compose.ui.semantics.CustomAccessibilityAction(closeLabel) { data.dismiss(); true }) }
            .clip(shape).background(colors.primaryContainer)
            .border(1.dp, colors.primary.copy(alpha = 0.18f), shape)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 18.dp, end = if (v.actionLabel != null) 8.dp else 20.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // アイコンは丸で囲まず、文字と同じくらいの大きさで控えめに添える
        Icon(icon, null, Modifier.size(20.dp), tint = colors.primary)
        Text(v.message, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = colors.onPrimaryContainer)
        v.actionLabel?.let { label ->
            Box(
                Modifier.heightIn(min = 36.dp).clip(CircleShape).background(colors.primary)
                    .clickable(role = Role.Button) { data.performAction() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Text(label, style = MaterialTheme.typography.labelLarge, color = colors.onPrimary) }
        }
    }
}
