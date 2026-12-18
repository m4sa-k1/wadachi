package me.m4sak1.wadachi.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 時間を決めるダイヤル（docs/spec.md §4.3）。左右にドラッグして回し、1目盛りごとに軽く振動する。
 * [value] は目盛りの番号（[range] の整数）。単位や表示は呼び出し側で決める。
 */
@Composable
fun RotaryDial(
    value: Int,
    range: IntRange,
    majorEvery: Int,
    onValueChange: (Int) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val current by rememberUpdatedState(value)
    val onChange by rememberUpdatedState(onValueChange)
    // ダイヤルの位置（目盛りの番号の小数）。ドラッグで連続して動き、離すと一番近い目盛りへバネで吸い付く
    val pos = remember { androidx.compose.animation.core.Animatable(value.toFloat()) }
    var dragging by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val snapSpec = androidx.compose.animation.core.spring<Float>(0.7f, androidx.compose.animation.core.Spring.StiffnessMediumLow)

    // ドラッグ以外（読み込みや、読み上げからの操作）で値が変わったときは、そこへ滑らかに動く
    androidx.compose.runtime.LaunchedEffect(value) {
        if (!dragging && abs(pos.value - value) > 0.01f) pos.animateTo(value.toFloat(), snapSpec)
    }

    fun set(v: Int) {
        val c = v.coerceIn(range)
        if (c != current) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            onChange(c)
        }
    }

    Canvas(
        modifier.fillMaxWidth().height(76.dp)
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat())
                setProgress { t -> set(t.roundToInt()); true }
            }
            .pointerInput(range) {
                val pxPerTick = 18.dp.toPx()
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; scope.launch { pos.stop() } },
                    onDragEnd = { dragging = false; scope.launch { pos.animateTo(current.toFloat(), snapSpec) } },
                    onDragCancel = { dragging = false; scope.launch { pos.animateTo(current.toFloat(), snapSpec) } },
                ) { _, dx ->
                    // 左へ動かすと増える。指に合わせて連続して動かす
                    val next = (pos.value - dx / pxPerTick).coerceIn(range.first.toFloat(), range.last.toFloat())
                    scope.launch { pos.snapTo(next) }
                    set(next.roundToInt())
                }
            },
    ) {
        val cx = size.width / 2
        val r = 172.dp.toPx()
        val step = 0.105f
        for (v in range) {
            val off = v - pos.value
            val a = off * step
            if (abs(a) > 1.5f) continue
            val near = (1f - abs(off)).coerceIn(0f, 1f) // 中央に近いほど 1
            val major = v % majorEvery == 0
            val depth = cos(a)
            val base = (if (major) 40f else 26f) * (0.55f + 0.45f * depth)
            val h = (base + (52f - base) * near).dp.toPx()
            val baseW = (if (major) 3f else 2f) * (0.6f + 0.4f * depth)
            val w = (baseW + (4f - baseW) * near).dp.toPx()
            val x = cx + r * sin(a) - w / 2
            val alpha = (0.25f + 0.75f * depth * depth).let { it + (1f - it) * near }
            drawRoundRect(
                color = androidx.compose.ui.graphics.lerp(colors.onSurfaceVariant, colors.primary, near).copy(alpha = alpha),
                topLeft = Offset(x, (size.height - h) / 2),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2),
            )
        }
    }
}
