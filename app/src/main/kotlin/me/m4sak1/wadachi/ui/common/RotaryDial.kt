package me.m4sak1.wadachi.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
    var acc by remember { mutableFloatStateOf(0f) }
    // 値が変わったとき、目盛りがバネで中央に吸い付く
    val slide = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    fun set(v: Int) {
        val c = v.coerceIn(range)
        if (c != current) {
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            val jump = (c - current).toFloat()
            scope.launch {
                slide.snapTo(slide.value + jump)
                slide.animateTo(0f, androidx.compose.animation.core.spring(0.55f, androidx.compose.animation.core.Spring.StiffnessMedium))
            }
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
                detectHorizontalDragGestures(onDragStart = { acc = 0f }) { _, dx ->
                    acc -= dx / pxPerTick // 左へ動かすと増える
                    val steps = acc.toInt()
                    if (steps != 0) { acc -= steps; set(current + steps) }
                }
            },
    ) {
        val cx = size.width / 2
        val r = 172.dp.toPx()
        val step = 0.105f
        for (v in range) {
            val a = (v - value + slide.value) * step
            if (abs(a) > 1.5f) continue
            val center = v == value
            val major = v % majorEvery == 0
            val depth = cos(a)
            val h = (if (center) 52f else (if (major) 40f else 26f) * (0.55f + 0.45f * depth)).dp.toPx()
            val w = (if (center) 4f else (if (major) 3f else 2f) * (0.6f + 0.4f * depth)).dp.toPx()
            val x = cx + r * sin(a) - w / 2
            val alpha = if (center) 1f else 0.25f + 0.75f * depth * depth
            drawRoundRect(
                color = (if (center) colors.primary else colors.onSurfaceVariant).copy(alpha = alpha),
                topLeft = Offset(x, (size.height - h) / 2),
                size = Size(w, h),
                cornerRadius = CornerRadius(w / 2),
            )
        }
    }
}
