package me.m4sak1.wadachi.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Terracotta = Color(0xFFA8330F)
private val Cream = Color(0xFFFBF6EE)
private const val RUTS = "M35.4 78.6 L45.3 78.6 Q50.3 57.5 52.8 37.6 L51.2 37.6 Q45.9 57.5 35.4 78.6 Z M72.6 78.6 L62.7 78.6 Q57.7 57.5 55.2 37.6 L56.8 37.6 Q62.1 57.5 72.6 78.6 Z"

/**
 * アプリ内の起動画面（docs/spec.md §5.3）。OS の起動画面（静止画）のあとに、約1秒の動きを見せる。
 * クッキー形がはねて回りながら現れ、轍が奥から手前へ敷かれ、下に wadachi が出る。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SplashOverlay(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(0.55f) }
    val angle = remember { Animatable(-120f) }
    val reveal = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    val ruts = remember { PathParser().parsePathString(RUTS).toPath() }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { scale.animateTo(1f, spring(0.45f, Spring.StiffnessMediumLow)) }
            launch { angle.animateTo(0f, spring(0.6f, Spring.StiffnessLow)) }
            launch { delay(250); reveal.animateTo(1f, tween(420)) }
            launch { delay(520); word.animateTo(1f, tween(280)) }
        }
        delay(150)
        fade.animateTo(0f, tween(180))
        onFinished()
    }

    Box(modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(Terracotta), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
            Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(160.dp).scale(scale.value).rotate(angle.value).clip(MaterialShapes.Cookie9Sided.toShape()).background(Cream))
                Canvas(Modifier.size(200.dp).scale(scale.value)) {
                    val r = reveal.value * reveal.value
                    drawScale(size.width / 108f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                        clipRect(top = 36f, bottom = 36f + 44f * r) { drawPath(ruts, Terracotta) }
                    }
                }
            }
            Text(
                "wadachi", color = Cream, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.graphicsLayer { alpha = word.value; translationY = (1f - word.value) * 12.dp.toPx() },
            )
        }
    }
}
