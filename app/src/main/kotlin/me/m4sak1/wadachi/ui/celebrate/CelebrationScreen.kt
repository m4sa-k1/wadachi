package me.m4sak1.wadachi.ui.celebrate

import me.m4sak1.wadachi.R
import androidx.compose.ui.res.stringResource
import me.m4sak1.wadachi.ui.common.Sym

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import me.m4sak1.wadachi.ui.common.ConnectedToggleGroup
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.m4sak1.wadachi.service.Celebration
import me.m4sak1.wadachi.service.GoalKind
import me.m4sak1.wadachi.share.ShareActions
import me.m4sak1.wadachi.share.ShareImage
import me.m4sak1.wadachi.share.ShareShape
import me.m4sak1.wadachi.share.burstPath
import me.m4sak1.wadachi.ui.common.hmText
import me.m4sak1.wadachi.ui.theme.WadachiTheme

private val confetti = listOf(Color(0xFFFFB59C), Color(0xFFFFDBCF), Color(0xFFE9805A), Color(0xFF2C6765), Color(0xFFF0C048))

/** 目標達成のお祝い（全画面。docs/spec.md §5.3）。 */
@Composable
fun CelebrationScreen(c: Celebration, onHome: () -> Unit, onContinue: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var share by remember { mutableStateOf(false) }
    // 「動きを減らす」のときは止める
    val still = me.m4sak1.wadachi.ui.theme.reduceMotion()
    val t = rememberInfiniteTransition(label = "celebrate")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    val drift by t.animateFloat(0f, 1f, infiniteRepeatable(tween(4_000), RepeatMode.Reverse), label = "drift")

    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides colors.onBackground) {
    Box(Modifier.fillMaxSize().background(colors.background)) {
        IconButton(onHome, Modifier.statusBarsPadding().padding(12.dp).align(Alignment.TopStart)) { Icon(Sym.Close, stringResource(R.string.close)) }

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.padding(top = 56.dp).fillMaxWidth().height(280.dp), contentAlignment = Alignment.Center) {
                // 紙吹雪（丸と角丸の四角）。ギザギザの丸のまわりだけに置き、下の文字には重ねない
                Canvas(Modifier.fillMaxSize()) {
                    val rnd = java.util.Random(11)
                    val cx = size.width / 2; val cy = size.height / 2
                    val keep = 150.dp.toPx()
                    var placed = 0; var tries = 0
                    while (placed < 14 && tries < 200) {
                        tries++
                        val s = (10 + rnd.nextInt(14)).dp.toPx()
                        val x = rnd.nextFloat() * (size.width - s)
                        val y = rnd.nextFloat() * (size.height - s)
                        val dx = x + s / 2 - cx; val dy = y + s / 2 - cy
                        if (dx * dx + dy * dy < keep * keep) continue
                        val d = if (still) 0f else drift * 10.dp.toPx() * (if (placed % 2 == 0) 1 else -1)
                        val col = confetti[placed % confetti.size]
                        if (placed % 2 == 0) drawCircle(col, s / 2, Offset(x + s / 2, y + s / 2 + d))
                        else drawRoundRect(col, Offset(x, y + d), androidx.compose.ui.geometry.Size(s, s), androidx.compose.ui.geometry.CornerRadius(s * 0.3f))
                        placed++
                    }
                }
                Canvas(Modifier.size(280.dp).rotate(if (still) 0f else spin)) {
                    drawPath(burstPath(size.width / 2, size.height / 2, size.minDimension * 0.46f).asComposePath(), colors.primary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Sym.Flag, null, tint = colors.onPrimary)
                    // 長い時間（12h 30m など）でも形からはみ出さないよう、幅に合わせて文字を小さくする
                    androidx.compose.foundation.text.BasicText(
                        hmText(c.totalSec),
                        Modifier.width(196.dp).semantics { contentDescription = hmText(c.totalSec) },
                        style = WadachiTheme.text.hero.copy(fontSize = 52.sp, lineHeight = 56.sp, color = colors.onPrimary, textAlign = TextAlign.Center),
                        maxLines = 1,
                        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 52.sp, stepSize = 2.sp),
                    )
                }
            }
            Column(Modifier.padding(top = 28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(if (c.kind == GoalKind.DAILY) R.string.goal_reached_daily else R.string.goal_reached_weekly), style = MaterialTheme.typography.headlineMedium)
                Text("GOAL REACHED", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
                Text(
                    if (c.overSec >= 60) stringResource(R.string.cele_over, hmText(c.goalMinutes * 60L), hmText(c.overSec), c.streak)
                    else stringResource(R.string.cele_exact, hmText(c.goalMinutes * 60L), c.streak),
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
            Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Stat(stringResource(R.string.cele_sessions, c.sessionsToday), stringResource(R.string.cele_sessions_label), Modifier.weight(1f))
                Stat(stringResource(R.string.days_n, c.streak), stringResource(R.string.streak), Modifier.weight(1f))
                Stat(hmText(c.weekTotalSec), stringResource(R.string.week_total), Modifier.weight(1f))
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            Button({ share = true }, Modifier.fillMaxWidth().height(60.dp), shape = RoundedCornerShape(20.dp)) {
                Icon(Sym.IosShare, null); Text(stringResource(R.string.share_as_image), Modifier.padding(start = 8.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (c.replay) {
                    // 記録の画面から見返しているときは、閉じるだけ
                    FilledTonalButton(onHome, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(26.dp)) { Text(stringResource(R.string.back_to_log)) }
                } else {
                FilledTonalButton(onHome, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(26.dp, 8.dp, 8.dp, 26.dp)) { Text(stringResource(R.string.back_to_home)) }
                FilledTonalButton(onContinue, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(8.dp, 26.dp, 26.dp, 8.dp)) { Text(stringResource(R.string.keep_going)) }
                }
            }
        }
    }
    }
    if (share) ShareSheet(c) { share = false }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 画像で共有（ストーリー／ポストの切り替えと、共有先）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShareSheet(c: Celebration, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var shape by remember { mutableStateOf(ShareShape.STORY) }
    // 2つの形を一度だけ作り、見本と共有の両方に使う
    val images = remember(c) { ShareShape.entries.associateWith { ShareImage.render(context, c, it) } }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = colors.surfaceContainerLow) {
        ShareSheetContent(c, shape, { shape = it }, images, Modifier.navigationBarsPadding())
    }
}

/** 共有シートの中身。見本の枠は、ストーリー（縦長）とポスト（横長）で大きさを動かして切り替える。 */
@Composable
internal fun ShareSheetContent(
    c: Celebration,
    shape: ShareShape,
    onShape: (ShareShape) -> Unit,
    images: Map<ShareShape, Bitmap>,
    modifier: Modifier = Modifier,
) {
    val text = stringResource(if (c.kind == GoalKind.DAILY) R.string.share_text_daily else R.string.share_text_weekly, hmText(c.goalMinutes * 60L))
    ShareSheetBody(text, shape, onShape, images, modifier)
}

/**
 * 画像で共有するシートの中身（お祝いと、その日の記録で共通）。見本の枠は、ストーリー（縦長）と
 * ポスト（横長）で大きさを動かして切り替える。[text] は X などへ画像と一緒に渡す文。
 */
@Composable
internal fun ShareSheetBody(
    text: String,
    shape: ShareShape,
    onShape: (ShareShape) -> Unit,
    images: Map<ShareShape, Bitmap>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val bmp = images.getValue(shape)
    Column(modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text(stringResource(R.string.share_title), style = MaterialTheme.typography.headlineSmall)
            Text("SHARE", style = WadachiTheme.text.eyebrow, color = colors.onSurfaceVariant)
        }
        // 見出しの下に横いっぱいに置く（言語によって見出しが長くなっても折り返さない）
        ConnectedToggleGroup(
            listOf(ShareShape.STORY to stringResource(R.string.share_story), ShareShape.POST to stringResource(R.string.share_post)), shape,
            Modifier.fillMaxWidth(), height = 44.dp, onSelect = onShape,
        )
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth().height(380.dp), contentAlignment = Alignment.Center) {
            // 縦長は高さいっぱい、横長は幅いっぱい。どちらも画像と同じ縦横の比
            val story = DpSize(maxHeight * (ShareShape.STORY.width.toFloat() / ShareShape.STORY.height), maxHeight)
            val post = DpSize(maxWidth, maxWidth * (ShareShape.POST.height.toFloat() / ShareShape.POST.width))
            val target = if (shape == ShareShape.STORY) story else post
            val spec = spring<Dp>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
            val w by animateDpAsState(target.width, spec, label = "w")
            val h by animateDpAsState(target.height, spec, label = "h")
            val radius by animateDpAsState(if (shape == ShareShape.STORY) 24.dp else 20.dp, label = "r")
            Box(Modifier.size(w, h).clip(RoundedCornerShape(radius)).background(Color(0xFFFBF6EE))) {
                Crossfade(shape, animationSpec = tween(240), label = "image") { s ->
                    Image(
                        images.getValue(s).asImageBitmap(), stringResource(R.string.share_preview),
                        Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            FilledTonalButton({ ShareActions.instagram(context, images.getValue(ShareShape.STORY)) }, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(26.dp, 8.dp, 8.dp, 26.dp)) { Text("Instagram") }
            FilledTonalButton({ ShareActions.x(context, images.getValue(ShareShape.POST), text) }, Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(8.dp, 26.dp, 26.dp, 8.dp)) { Text("X") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            TextButton({ ShareActions.copy(context, bmp) }, Modifier.weight(1f)) { Icon(Sym.ContentCopy, null, Modifier.size(18.dp)); Text(stringResource(R.string.copy), Modifier.padding(start = 6.dp)) }
            TextButton({ ShareActions.save(context, bmp) }, Modifier.weight(1f)) { Icon(Sym.Download, null, Modifier.size(18.dp)); Text(stringResource(R.string.save_short), Modifier.padding(start = 6.dp)) }
            TextButton({ ShareActions.other(context, bmp, text) }, Modifier.weight(1f)) { Icon(Sym.MoreHoriz, null, Modifier.size(18.dp)); Text(stringResource(R.string.more), Modifier.padding(start = 6.dp)) }
        }
    }
}
