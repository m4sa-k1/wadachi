package me.m4sak1.wadachi.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.clip
import androidx.compose.material3.toShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Terracotta = Color(0xFFA8330F)
private val Cream = Color(0xFFFBF6EE)
@Suppress("unused")
private const val RUTS = "M35.4 78.6 L45.3 78.6 Q50.3 57.5 52.8 37.6 L51.2 37.6 Q45.9 57.5 35.4 78.6 Z M72.6 78.6 L62.7 78.6 Q57.7 57.5 55.2 37.6 L56.8 37.6 Q62.1 57.5 72.6 78.6 Z"

private val Soft = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val RutIn = CubicBezierEasing(0.45f, 0f, 0.85f, 0.35f)
private val RutSettle = CubicBezierEasing(0.34f, 1.8f, 0.64f, 1f)

/** 区間 [a, b]（0〜1 の時間）での進み具合（0〜1）を、イージングをかけて返す。 */
private fun seg(t: Float, a: Float, b: Float, e: Easing = LinearEasing): Float = e.transform(((t - a) / (b - a)).coerceIn(0f, 1f))
private fun mix(a: Float, b: Float, f: Float) = a + (b - a) * f

/** はじめての説明の1枚目（Welcome）と同じ時間軸（4.4秒）。そのうち、動きが落ち着く 58% までを見せる。 */
private const val LOOP_MS = 4400
private const val END = 0.58f

/**
 * アプリ内の起動画面（docs/spec.md §5.3、デザインキャンバスの Splash）。
 * 動きは、はじめての説明の1枚目（Welcome）のロゴとそろえる: 同じクッキー形（M3 の Cookie9Sided）と大きさの比、
 * 同じ時間軸（4.4秒のうち 0〜58%）で、クッキー形がふわっと出ながら回ってはね、轍が奥から手前へだんだん速く敷かれ、
 * 着いた瞬間に一瞬つぶれて戻る。クッキー形は別にゆっくり回る（60秒で1周）。色は起動画面の色（テラコッタの地にクリーム）。
 * ロゴは画面のちょうど真ん中（OS の起動画面のアイコンと同じ位置）に置き、wadachi の文字はロゴのすぐ下に置く。
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SplashOverlay(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val reduce = me.m4sak1.wadachi.ui.theme.reduceMotion()
    val clock = remember { Animatable(if (reduce) END else 0f) }
    val fade = remember { Animatable(1f) }
    val rutPaths = remember {
        listOf(
            PathParser().parsePathString("M35.4 78.6 L45.3 78.6 Q50.3 57.5 52.8 37.6 L51.2 37.6 Q45.9 57.5 35.4 78.6 Z").toPath() to 44.1f,
            PathParser().parsePathString("M72.6 78.6 L62.7 78.6 Q57.7 57.5 55.2 37.6 L56.8 37.6 Q62.1 57.5 72.6 78.6 Z").toPath() to 63.9f,
        )
    }

    LaunchedEffect(Unit) {
        if (!reduce) clock.animateTo(END, tween((LOOP_MS * END).toInt(), easing = LinearEasing))
        delay(if (reduce) 400 else 200)
        fade.animateTo(0f, tween(180))
        onFinished()
    }

    SplashContent({ clock.value }, rutPaths, modifier.graphicsLayer { alpha = fade.value })
}

/** 起動画面の1コマ（[time] は 4.4 秒の時間軸での位置）。見た目のテストからも使う。 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SplashContent(
    time: () -> Float,
    rutPaths: List<Pair<androidx.compose.ui.graphics.Path, Float>> = remember {
        listOf(
            PathParser().parsePathString("M35.4 78.6 L45.3 78.6 Q50.3 57.5 52.8 37.6 L51.2 37.6 Q45.9 57.5 35.4 78.6 Z").toPath() to 44.1f,
            PathParser().parsePathString("M72.6 78.6 L62.7 78.6 Q57.7 57.5 55.2 37.6 L56.8 37.6 Q62.1 57.5 72.6 78.6 Z").toPath() to 63.9f,
        )
    },
    modifier: Modifier = Modifier,
) {
    val clock = object { val value get() = time() }
    val cookieShape = androidx.compose.material3.MaterialShapes.Cookie9Sided.toShape()
    Box(modifier.fillMaxSize().background(Terracotta), contentAlignment = Alignment.Center) {
        // Welcome と同じ比: 260 の枠に 220 のクッキー形、轍は枠いっぱい（108 の座標）
        Box(
            Modifier.size(LogoBox).graphicsLayer {
                val t = clock.value
                val squish = if (t < 0.47f) mix(1f, 1.06f, seg(t, 0.42f, 0.47f, RutSettle)) else mix(1.06f, 1f, seg(t, 0.47f, 0.55f, RutSettle))
                scaleX = squish; scaleY = squish
            },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(LogoBox * (220f / 260f))
                    .graphicsLayer {
                        val t = clock.value
                        val cs = if (t < 0.24f) mix(0.55f, 1.12f, seg(t, 0.04f, 0.24f, Soft)) else mix(1.12f, 1f, seg(t, 0.24f, 0.32f, Soft))
                        val ca = if (t < 0.24f) mix(-120f, 10f, seg(t, 0.04f, 0.24f, Soft)) else mix(10f, 0f, seg(t, 0.24f, 0.32f, Soft))
                        // ゆっくりした回転（60秒で1周）も Welcome と同じ
                        val spin = t * LOOP_MS / 60_000f * 360f
                        rotationZ = spin + ca; scaleX = cs; scaleY = cs; alpha = seg(t, 0.02f, 0.10f)
                    }
                    .clip(cookieShape).background(Cream),
            )
            Canvas(Modifier.size(LogoBox)) {
                val t = clock.value
                val k = size.width / 108f
                drawScale(k, androidx.compose.ui.geometry.Offset.Zero) {
                    // 轍（2本。2本目は約0.1秒遅れる）
                    rutPaths.forEachIndexed { i, (path, pivotX) ->
                        val tt = t - i * 0.023f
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
        // 文字は、ロゴ（クッキー形の下端）のすぐ下。轍が着いてから、下から浮かんで出る
        Text(
            // ホームの見出しの「wadachi」と同じ太い書体（ExtraBold を指定するだけでは、本文の書体のまま細く出る）
            "wadachi", color = Cream, style = me.m4sak1.wadachi.ui.theme.WadachiTheme.text.screenTitle.copy(fontSize = 34.sp, lineHeight = 40.sp),
            modifier = Modifier.offset(y = LogoBox * (220f / 260f) / 2 + 40.dp).graphicsLayer {
                val w = seg(clock.value, 0.44f, END, Soft)
                alpha = w.coerceIn(0f, 1f); translationY = (1f - w) * 12.dp.toPx()
            },
        )
    }
}

/** ロゴの枠の大きさ（クッキー形はこの 220/260）。 */
private val LogoBox = 200.dp
