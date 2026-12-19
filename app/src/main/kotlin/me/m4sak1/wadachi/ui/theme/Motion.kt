package me.m4sak1.wadachi.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * 「画面の動きを減らす」（設定 → 見た目）。オンのときは、飾りの動き（開いたときに数字やバーが伸びる、
 * お祝いの回転と紙吹雪、計測中の波、使い方の見本の繰り返しなど）を止め、画面の切り替えはふわっと替わるだけにする。
 * 押したときの反応や、選んだ状態の形の変化のように、操作の結果を伝える短い動きは残す。
 */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** 飾りの動きを止めるか。 */
@Composable
@ReadOnlyComposable
fun reduceMotion(): Boolean = LocalReduceMotion.current

/** 端末の「アニメーションを削除」（ユーザー補助）や、開発者向けオプションでアニメーションをオフにしているか。 */
fun Context.systemReducesMotion(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * 開いたときの進み具合（0→1）。[key] が変わるたびに最初から進む。動きを減らすときは、はじめから 1。
 * 値はラムダで渡すので、描画（graphicsLayer・Canvas）の中で読めば、進むあいだに組み直しは起きない。
 */
@Composable
fun rememberAppear(key: Any? = Unit, durationMs: Int = 1000): () -> Float {
    val reduce = reduceMotion()
    val a = androidx.compose.runtime.remember(key) { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(key, reduce) {
        if (reduce) a.snapTo(1f)
        else a.animateTo(1f, androidx.compose.animation.core.tween(durationMs, easing = androidx.compose.animation.core.LinearEasing))
    }
    return { a.value }
}

/** 全体の進み [p] のうち、[start] から [length] の長さの区間の進み（0→1）。 */
fun segment(p: Float, start: Float, length: Float): Float = ((p - start) / length).coerceIn(0f, 1f)

/** M3 の「強調して減速」。止まり際がやわらかい。 */
val EmphasizedDecelerate = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** 少し行き過ぎて戻る（M3 Expressive の弾む動きに近い）。 */
val Overshoot = androidx.compose.animation.core.CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

/** 下から浮かび上がって出てくる。[start] は全体の進みのうち、動き始める位置。 */
fun androidx.compose.ui.Modifier.riseIn(
    progress: () -> Float,
    start: Float,
    length: Float = 0.45f,
    distance: androidx.compose.ui.unit.Dp = 24.dp,
): androidx.compose.ui.Modifier = this.then(
    androidx.compose.ui.Modifier.graphicsLayer {
        val t = EmphasizedDecelerate.transform(segment(progress(), start, length))
        alpha = t
        translationY = (1f - t) * distance.toPx()
    },
)

/** 小さい形から、少し弾んで出てくる。 */
fun androidx.compose.ui.Modifier.popIn(progress: () -> Float, start: Float, length: Float = 0.35f): androidx.compose.ui.Modifier = this.then(
    androidx.compose.ui.Modifier.graphicsLayer {
        val raw = segment(progress(), start, length)
        val s = Overshoot.transform(raw)
        alpha = (raw * 2f).coerceAtMost(1f)
        scaleX = 0.6f + 0.4f * s
        scaleY = 0.6f + 0.4f * s
    },
)
