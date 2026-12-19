package me.m4sak1.wadachi.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset

/**
 * 項目（集中・休憩・長い休憩など）を切り替えたときに、中身を上下に入れ替える。
 * 右（後ろ）の項目へは下から、左（前）へは上から入る。動きは M3 Expressive のばね（少し弾む）。
 * 同じ項目のまま中身が変わる（目盛りを回すなど）ときは、入れ替えずにそのまま変わる。
 */
@Composable
fun <T : Enum<T>> SwapByOrder(target: T, content: @Composable (T) -> Unit) {
    val reduce = me.m4sak1.wadachi.ui.theme.reduceMotion()
    AnimatedContent(
        targetState = target,
        transitionSpec = {
            // 動きを減らすときは、動かさずに替える
            if (reduce) return@AnimatedContent fadeIn(spring(stiffness = 1600f)) togetherWith fadeOut(spring(stiffness = 1600f))
            val down = targetState.ordinal > initialState.ordinal
            val move = spring<IntOffset>(dampingRatio = 0.8f, stiffness = 380f)
            val fade = spring<Float>(dampingRatio = 1f, stiffness = 1600f)
            ((slideInVertically(move) { h -> if (down) h / 2 else -h / 2 } + fadeIn(fade) +
                scaleIn(spring(0.6f, 500f), 0.85f, TransformOrigin(0f, 1f))) togetherWith
                (slideOutVertically(move) { h -> if (down) -h / 2 else h / 2 } + fadeOut(fade)))
                .using(SizeTransform(clip = false) { _, _ -> spring(0.8f, 380f) })
        },
        contentAlignment = Alignment.BottomStart,
        label = "swapByOrder",
    ) { content(it) }
}
