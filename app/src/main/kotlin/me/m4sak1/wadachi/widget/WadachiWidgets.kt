package me.m4sak1.wadachi.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.runBlocking
import me.m4sak1.wadachi.MainActivity
import me.m4sak1.wadachi.domain.timer.TimerMode
import me.m4sak1.wadachi.ui.theme.SubjectColors

enum class WidgetSize { SMALL, MEDIUM, LARGE }

private val Terracotta = Color(0xFFA8330F)

private class Palette(val bg: Color, val text: Color, val sub: Color, val chip: Color, val track: Color)

private fun palette(c: WidgetConfig): Palette {
    val a = (c.alphaPct.coerceIn(25, 100)) / 100f
    return when (c.bg) {
        WidgetBg.APP -> Palette(Color(0xFFFBF6EE).copy(alpha = a), Color(0xFF1F1A16), Color(0xFF54463D), Color(0xFFEBE2D6), Color(0xFFE4DACD))
        WidgetBg.PEACH -> Palette(Color(0xFFFFDBCF).copy(alpha = a), Color(0xFF3B0900), Color(0xFF5C2A17), Color(0xFFFFFFFF).copy(alpha = 0.55f), Color(0xFFF3B9A5))
        WidgetBg.DARK -> Palette(Color(0xFF1A1310).copy(alpha = a), Color(0xFFEFE0D7), Color(0xFFD8C2B7), Color(0xFF322924), Color(0xFF3D332D))
        // 透明のときは、文字が読める濃さを下限にする
        WidgetBg.TRANSPARENT -> Palette(Color(0xFF000000).copy(alpha = maxOf(a * 0.5f, 0.25f)), Color(0xFFFFFFFF), Color(0xFFE0E0E0), Color(0xFFFFFFFF).copy(alpha = 0.18f), Color(0xFFFFFFFF).copy(alpha = 0.3f))
    }
}

/** 大きな「1h 01m」。数字は大きく、単位（h・m）は小さく薄く。設計書の大きさに合わせる。 */
@Composable
private fun HeroHm(sec: Long, p: Palette, size: WidgetSize, k: Float) {
    val big = (if (size == WidgetSize.SMALL) 32f else 40f) * (if (k > 1f) 1.2f else 1f)
    val unit = if (size == WidgetSize.SMALL) 15f else 18f
    val h = sec / 3600; val m = sec % 3600 / 60
    Row(verticalAlignment = Alignment.Bottom) {
        if (h > 0) {
            Text("$h", style = TextStyle(color = ColorProvider(p.text), fontSize = big.sp, fontWeight = FontWeight.Bold))
            Text("h ", style = TextStyle(color = ColorProvider(p.sub), fontSize = unit.sp, fontWeight = FontWeight.Bold))
            Text("%02d".format(m), style = TextStyle(color = ColorProvider(p.text), fontSize = big.sp, fontWeight = FontWeight.Bold))
        } else Text("$m", style = TextStyle(color = ColorProvider(p.text), fontSize = big.sp, fontWeight = FontWeight.Bold))
        Text("m", style = TextStyle(color = ColorProvider(p.sub), fontSize = unit.sp, fontWeight = FontWeight.Bold))
    }
}

private fun hm(sec: Long): String { val h = sec / 3600; val m = sec % 3600 / 60; return if (h > 0) "${h}h ${m}m" else "${m}m" }

private val SubjectIdKey = ActionParameters.Key<String>("subject_id")

class StartCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.widgetEntry().timer().start(TimerMode.STOPWATCH, parameters[SubjectIdKey])
    }
}
class PauseCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.widgetEntry().timer().togglePause()
    }
}
class FinishCallback : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val t = context.widgetEntry().timer()
        t.finish(save = (t.state.value?.focusMs(t.now()) ?: 0L) >= 60_000L)
    }
}

abstract class BaseWidget(private val size: WidgetSize) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val cfg = WidgetConfig.load(context.widgetEntry().store(), appWidgetId)
        val snap = context.loadSnapshot()
        provideContent { Content(size, snap, cfg) }
    }
}

class SmallWidget : BaseWidget(WidgetSize.SMALL)
class MediumWidget : BaseWidget(WidgetSize.MEDIUM)
class LargeWidget : BaseWidget(WidgetSize.LARGE)
class WidgetSmallReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = SmallWidget() }
class WidgetMediumReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = MediumWidget() }
class WidgetLargeReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = LargeWidget() }

@Composable
private fun Content(size: WidgetSize, s: WidgetSnapshot, c: WidgetConfig) {
    val p = palette(c)
    val radius = when (c.shape) { WidgetShape.ROUND -> 24.dp; WidgetShape.LARGE -> 36.dp; WidgetShape.COOKIE -> if (size == WidgetSize.SMALL) 48.dp else 24.dp }
    val scale = if (c.textLarge) 1.15f else 1f
    Box(
        GlanceModifier.fillMaxSize().background(ColorProvider(p.bg)).cornerRadius(radius)
            .clickable(actionStartActivity(android.content.Intent(androidx.glance.LocalContext.current, MainActivity::class.java))).padding(14.dp),
    ) {
        when (size) {
            WidgetSize.SMALL -> Today(s, c, p, scale, size)
            WidgetSize.MEDIUM -> Row(GlanceModifier.fillMaxSize()) {
                Box(GlanceModifier.defaultWeight()) { if (s.timer != null) Running(s, p, scale) else Today(s, c, p, scale, size) }
                Spacer(GlanceModifier.width(10.dp))
                Side(s, c, p, scale)
            }
            WidgetSize.LARGE -> Column(GlanceModifier.fillMaxSize()) {
                Row(GlanceModifier.fillMaxWidth().defaultWeight()) {
                    Box(GlanceModifier.defaultWeight()) { if (s.timer != null) Running(s, p, scale) else Today(s, c, p, scale, size) }
                    Spacer(GlanceModifier.width(10.dp))
                    Side(s, c, p, scale)
                }
                if (c.showHeatmap) {
                    Spacer(GlanceModifier.height(8.dp))
                    Image(
                        ImageProvider(WidgetImages.heat(s.heat, s.todayIndex, p.track.toArgb())), "直近5週間の轍",
                        GlanceModifier.fillMaxWidth().height(86.dp), contentScale = ContentScale.Fit,
                    )
                }
                if (c.showStreak) Text("${s.streak}日連続 · 最長 ${s.best}日", style = TextStyle(color = ColorProvider(p.sub), fontSize = (12 * scale).sp))
            }
        }
    }
}

@Composable
private fun Today(s: WidgetSnapshot, c: WidgetConfig, p: Palette, k: Float, size: WidgetSize) {
    Column(GlanceModifier.fillMaxSize()) {
        Text("TODAY", style = TextStyle(color = ColorProvider(p.sub), fontSize = (11 * k).sp, fontWeight = FontWeight.Medium))
        HeroHm(s.todaySec, p, size, k)
        if (c.showGoal) {
            Spacer(GlanceModifier.height(4.dp))
            Image(ImageProvider(WidgetImages.wave(s.progress, Terracotta.toArgb().let { if (c.bg == WidgetBg.DARK) 0xFFFFB59C.toInt() else it }, p.track.toArgb())), "目標の達成度", GlanceModifier.fillMaxWidth().height(14.dp), contentScale = ContentScale.FillBounds)
            val left = (s.goalMinutes * 60L - s.todaySec).coerceAtLeast(0)
            Text(if (left == 0L) "目標を達成 · 100%" else "あと ${hm(left)} · ${(s.progress * 100).toInt()}%", style = TextStyle(color = ColorProvider(p.sub), fontSize = (12 * k).sp))
        }
        if (c.showStreak) Text("${s.streak}日連続", style = TextStyle(color = ColorProvider(p.sub), fontSize = (12 * k).sp, fontWeight = FontWeight.Medium))
    }
}

@Composable
private fun Running(s: WidgetSnapshot, p: Palette, k: Float) {
    val t = s.timer ?: return
    Column(GlanceModifier.fillMaxSize()) {
        Text(t.subjectName, style = TextStyle(color = ColorProvider(p.sub), fontSize = (13 * k).sp, fontWeight = FontWeight.Medium))
        // 経過時間は秒を進めず、分単位で更新する（電池のため）
        Text(hm(t.focusSec), style = TextStyle(color = ColorProvider(p.text), fontSize = (30 * k).sp, fontWeight = FontWeight.Bold))
        Text(t.label, style = TextStyle(color = ColorProvider(p.sub), fontSize = (12 * k).sp))
    }
}

@Composable
private fun Side(s: WidgetSnapshot, c: WidgetConfig, p: Palette, k: Float) {
    if (s.timer != null) {
        Column(GlanceModifier.width(110.dp).fillMaxSize()) {
            Box(GlanceModifier.fillMaxWidth().defaultWeight().background(ColorProvider(Terracotta)).cornerRadius(18.dp).clickable(actionRunCallback<PauseCallback>()), contentAlignment = Alignment.Center) {
                Text(if (s.timer.paused) "再開" else "一時停止", style = TextStyle(color = ColorProvider(Color.White), fontSize = (14 * k).sp, fontWeight = FontWeight.Bold))
            }
            Spacer(GlanceModifier.height(4.dp))
            Box(GlanceModifier.fillMaxWidth().defaultWeight().background(ColorProvider(p.chip)).cornerRadius(18.dp).clickable(actionRunCallback<FinishCallback>()), contentAlignment = Alignment.Center) {
                Text("終了", style = TextStyle(color = ColorProvider(p.text), fontSize = (14 * k).sp, fontWeight = FontWeight.Medium))
            }
        }
        return
    }
    if (!c.showButtons) return
    val list = if (c.fixedSubjects.isNotEmpty()) c.fixedSubjects.mapNotNull { id -> s.all.firstOrNull { it.id == id } }.take(3) else s.recent
    Column(GlanceModifier.width(110.dp).fillMaxSize()) {
        if (list.isEmpty()) Text("科目を追加すると、ここから始められます", style = TextStyle(color = ColorProvider(p.sub), fontSize = (11 * k).sp))
        list.forEachIndexed { i, sub ->
            if (i > 0) Spacer(GlanceModifier.height(4.dp))
            Row(
                GlanceModifier.fillMaxWidth().defaultWeight().background(ColorProvider(p.chip)).cornerRadius(16.dp).padding(horizontal = 10.dp)
                    .clickable(actionRunCallback<StartCallback>(actionParametersOf(SubjectIdKey to sub.id))),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(GlanceModifier.size(10.dp).background(ColorProvider(SubjectColors.color(sub.colorKey, c.bg == WidgetBg.DARK || c.bg == WidgetBg.TRANSPARENT))).cornerRadius(5.dp)) {}
                Spacer(GlanceModifier.width(8.dp))
                Text(sub.name, style = TextStyle(color = ColorProvider(p.text), fontSize = (13 * k).sp, fontWeight = FontWeight.Medium), maxLines = 1)
            }
        }
    }
}
