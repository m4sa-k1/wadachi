package me.m4sak1.wadachi.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Terracotta = Color(0xFFA8330F)
private val Cream = Color(0xFFFBF6EE)
private const val RUTS = "M35.4 78.6 L45.3 78.6 Q50.3 57.5 52.8 37.6 L51.2 37.6 Q45.9 57.5 35.4 78.6 Z M72.6 78.6 L62.7 78.6 Q57.7 57.5 55.2 37.6 L56.8 37.6 Q62.1 57.5 72.6 78.6 Z"

private val Soft = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val RutIn = CubicBezierEasing(0.45f, 0f, 0.85f, 0.35f)
private val RutSettle = CubicBezierEasing(0.34f, 1.8f, 0.64f, 1f)

/** 区間 [a, b]（0〜1 の時間）での進み具合（0〜1）を、イージングをかけて返す。 */
private fun seg(t: Float, a: Float, b: Float, e: Easing = LinearEasing): Float = e.transform(((t - a) / (b - a)).coerceIn(0f, 1f))
private fun mix(a: Float, b: Float, f: Float) = a + (b - a) * f

/**
 * アプリ内の起動画面（docs/spec.md §5.3、デザインキャンバスの Splash）。
 * デザインの動き（4.4秒のループ）を、約1.8秒の時間軸に縮めて1回だけ見せる:
 * クッキー形が回りながらはね、轍が奥から手前へ敷かれて（一瞬つぶれてから戻る）、最後に wadachi が出る。
 */
@Composable
fun SplashOverlay(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val clock = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val rutPaths = remember {
        listOf(
            PathParser().parsePathString("M35.4 78.6 L45.3 78.6 Q50.3 57.5 52.8 37.6 L51.2 37.6 Q45.9 57.5 35.4 78.6 Z").toPath() to 44.1f,
            PathParser().parsePathString("M72.6 78.6 L62.7 78.6 Q57.7 57.5 55.2 37.6 L56.8 37.6 Q62.1 57.5 72.6 78.6 Z").toPath() to 63.9f,
        )
    }
    val cookie = remember {
        androidx.compose.ui.graphics.Path().apply {
            val n = 240
            for (i in 0..n) {
                val t = i.toDouble() / n * 2 * Math.PI
                val r = 34.0 + 3.2 * Math.cos(9 * t)
                val x = (54 + r * Math.cos(t)).toFloat(); val y = (54 + r * Math.sin(t)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }

    LaunchedEffect(Unit) {
        clock.animateTo(0.62f, tween(1116, easing = LinearEasing)) // 時間軸 1800ms のうち、動きがある 62% まで
        delay(150)
        fade.animateTo(0f, tween(180))
        onFinished()
    }

    val t = clock.value
    Box(modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(Terracotta), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
            Canvas(Modifier.size(200.dp)) {
                val sc = size.width / 108f
                val center = androidx.compose.ui.geometry.Offset(size.width / 2, size.height / 2)
                // 全体のつぶれ（轍が着いた瞬間に少し膨らむ）
                val squish = if (t < 0.47f) mix(1f, 1.06f, seg(t, 0.42f, 0.47f, RutSettle)) else mix(1.06f, 1f, seg(t, 0.47f, 0.55f, RutSettle))
                drawScale(squish, center) {
                    // クッキー形
                    val cs = if (t < 0.24f) mix(0.55f, 1.12f, seg(t, 0.04f, 0.24f, Soft)) else mix(1.12f, 1f, seg(t, 0.24f, 0.32f, Soft))
                    val ca = if (t < 0.24f) mix(-120f, 10f, seg(t, 0.04f, 0.24f, Soft)) else mix(10f, 0f, seg(t, 0.24f, 0.32f, Soft))
                    drawScale(sc, androidx.compose.ui.geometry.Offset.Zero) {
                        rotate(ca, androidx.compose.ui.geometry.Offset(54f, 54f)) {
                            drawScale(cs, androidx.compose.ui.geometry.Offset(54f, 54f)) { drawPath(cookie, Cream) }
                        }
                        // 轍（2本。2本目は少し遅れる）
                        rutPaths.forEachIndexed { i, (path, pivotX) ->
                            val tt = t - i * 0.0273f
                            val reveal = seg(tt, 0.28f, 0.42f, RutIn)
                            val settle = seg(tt, 0.42f, 0.54f, RutSettle)
                            val sx = if (tt < 0.42f) mix(1f, 0.86f, reveal) else mix(0.86f, 1f, settle)
                            val sy = if (tt < 0.42f) mix(1f, 1.16f, reveal) else mix(1.16f, 1f, settle)
                            val shown = if (tt < 0.42f) reveal else 1f
                            if (shown > 0f) drawScale(sx, sy, androidx.compose.ui.geometry.Offset(pivotX, 37.6f)) {
                                clipRect(top = 37.6f, bottom = 37.6f + 41f * shown) { drawPath(path, Terracotta) }
                            }
                        }
                    }
                }
            }
            val w = seg(t, 0.46f, 0.60f, Soft)
            Text(
                "wadachi", color = Cream, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.graphicsLayer { alpha = w.coerceIn(0f, 1f); translationY = (1f - w) * 12.dp.toPx() },
            )
        }
    }
}
