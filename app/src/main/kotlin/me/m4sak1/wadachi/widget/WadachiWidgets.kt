package me.m4sak1.wadachi.widget

import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontFamily
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import me.m4sak1.wadachi.MainActivity
import me.m4sak1.wadachi.R
import me.m4sak1.wadachi.domain.timer.TimerMode
import me.m4sak1.wadachi.ui.theme.SubjectColors

/*
 * ホーム画面ウィジェット（docs/spec.md §3 F7、設計書 design/canvas/Widgets.dc.html・WidgetCard.dc.html）。
 * 大きさごとの並びと色・余白・角の丸み・文字の大きさは、設計書の値をそのまま使う。
 */

enum class WidgetSize { SMALL, MEDIUM, LARGE }

/** 背景ごとの色（設計書 WidgetCard の T と同じ）。 */
private class Palette(
    val bg: Color, val fg: Color, val sub: Color, val accent: Color, val onAccent: Color, val track: Color,
    val btnBg: Color, val btnFg: Color, val logoIn: Color, val empty: Color, val dark: Boolean,
)

private fun palette(c: WidgetConfig): Palette {
    val a = c.alphaPct.coerceIn(25, 100) / 100f
    return when (c.bg) {
        WidgetBg.APP -> Palette(
            Color(0xFFF6EFE6).copy(alpha = a), Color(0xFF1F1A16), Color(0xFF54463D), Color(0xFFA8330F), Color.White, Color(0xFFE4DACD),
            Color(0xFFFFDBCF), Color(0xFF3B0900), Color(0xFFFBF6EE), Color(0xFFEBE2D6), dark = false,
        )
        WidgetBg.PEACH -> Palette(
            Color(0xFFFFDBCF).copy(alpha = a), Color(0xFF3B0900), Color(0xFF5C2A17), Color(0xFFA8330F), Color.White, Color(0xFFFFB59C),
            Color(0xFFFBF6EE), Color(0xFF3B0900), Color(0xFFFFDBCF), Color(0xFFFFC7B4), dark = false,
        )
        WidgetBg.DARK -> Palette(
            Color(0xFF2B231E).copy(alpha = a), Color(0xFFF3E9DF), Color(0xFFD8C2B6), Color(0xFFFFB59C), Color(0xFF3B0900), Color(0xFF54463D),
            Color(0xFF5C2A17), Color(0xFFFFDBCF), Color(0xFF2B231E), Color(0xFF3D332C), dark = true,
        )
        // 透明: 壁紙が透けるよう薄く敷く。文字が読める濃さを下限にする（25% でも 0.17）。
        WidgetBg.TRANSPARENT -> Palette(
            Color(0xFF1F1A16).copy(alpha = 0.12f + a * 0.2f), Color.White, Color.White.copy(alpha = 0.86f), Color(0xFFFFDBCF), Color(0xFF3B0900),
            Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.24f), Color.White, Color(0xFFA8330F), Color.White.copy(alpha = 0.18f), dark = true,
        )
    }
}

/** 表示言語の文字。 */
@androidx.compose.runtime.Composable
private fun str(id: Int, vararg args: Any): String = LocalContext.current.getString(id, *args)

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
    /** 実際の大きさで描く（波線と轍の画像を、幅にぴったり合わせるため）。 */
    override val sizeMode = SizeMode.Exact

    /** 選ぶ画面のプレビューの大きさ（設計書の大きさ）。 */
    override val previewSizeMode = SizeMode.Responsive(
        setOf(
            when (size) {
                WidgetSize.SMALL -> DpSize(170.dp, 170.dp)
                WidgetSize.MEDIUM -> DpSize(358.dp, 170.dp)
                WidgetSize.LARGE -> DpSize(358.dp, 358.dp)
            },
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val store = context.widgetEntry().store()
        val firstCfg = WidgetConfig.load(store, appWidgetId)
        val firstSnap = context.loadSnapshot()
        // 値は流れで受け取る。ウィジェットが開いているあいだに記録や計測が変わっても、古い値のまま残らない
        val snaps = context.snapshotFlow()
        val cfgs = WidgetConfig.flow(store, appWidgetId)
        provideContent {
            val snap by snaps.collectAsState(firstSnap)
            val cfg by cfgs.collectAsState(firstCfg)
            WidgetContent(size, snap, cfg)
        }
    }

    /** 選ぶ画面に出すプレビュー（Android 15 以上）。設計書と同じ見本の値で描く。 */
    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { WidgetContent(size, WidgetSnapshot.sample(context), WidgetConfig()) }
    }
}

class SmallWidget : BaseWidget(WidgetSize.SMALL)
class MediumWidget : BaseWidget(WidgetSize.MEDIUM)
class LargeWidget : BaseWidget(WidgetSize.LARGE)
class WidgetSmallReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = SmallWidget() }
class WidgetMediumReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = MediumWidget() }
class WidgetLargeReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget = LargeWidget() }

/** 右の列の幅と、左の列との間。 */
private val RightW = 150.dp
private val ColGap = 12.dp
/** 大の轍のかたまりの高さ（見出し 18 + 間 8 + マス 5×18 と間 4×4）。 */
private val HeatBlockH = 132.dp

private class Ui(val p: Palette, val d: Float, val small: Boolean, val big: Boolean) {
    val smallSp get() = if (big) 14f else 12f
}

@Composable
fun WidgetContent(size: WidgetSize, s: WidgetSnapshot, c: WidgetConfig) {
    val ctx = LocalContext.current
    val box = LocalSize.current
    val p = palette(c)
    val ui = Ui(p, ctx.resources.displayMetrics.density, size == WidgetSize.SMALL, c.textLarge)
    val cookie = size == WidgetSize.SMALL && c.shape == WidgetShape.COOKIE
    val soft = c.shape == WidgetShape.LARGE
    val pad = when { cookie -> 34.dp; size == WidgetSize.SMALL -> 18.dp; else -> 16.dp }
    // 丸み大: 小はまん丸、中と大は 56dp。角丸とクッキー（中・大）は 28dp。
    val radius = if (soft) (if (size == WidgetSize.SMALL) 200.dp else 56.dp) else 28.dp
    val innerW = (box.width - pad * 2).coerceAtLeast(40.dp)
    val innerH = (box.height - pad * 2).coerceAtLeast(40.dp)
    val open = actionStartActivity(Intent(ctx, MainActivity::class.java))

    val bgMod = if (cookie) GlanceModifier.fillMaxSize() else GlanceModifier.fillMaxSize().background(ColorProvider(p.bg)).cornerRadius(radius)
    Box(bgMod.clickable(open), contentAlignment = Alignment.Center) {
        if (cookie) {
            val side = if (box.width < box.height) box.width else box.height
            Image(ImageProvider(WidgetImages.cookie(side.value, p.bg.toArgb(), ui.d)), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        Box(GlanceModifier.fillMaxSize().padding(pad)) {
            val showRight = size != WidgetSize.SMALL && (s.timer != null || c.showButtons)
            val leftW = if (showRight) innerW - RightW - ColGap else innerW
            when (size) {
                WidgetSize.SMALL -> Left(s, c, ui, leftW, spread = true, center = cookie || soft, showHeatBelow = false)
                WidgetSize.MEDIUM -> Top(s, c, ui, leftW, innerH, showRight, spread = true, showHeatBelow = false)
                WidgetSize.LARGE -> {
                    val heat = c.showHeatmap
                    val topH = if (heat) (innerH - ColGap - HeatBlockH).coerceAtLeast(96.dp) else innerH
                    Column(GlanceModifier.fillMaxSize()) {
                        Box(GlanceModifier.fillMaxWidth().height(topH)) {
                            Top(s, c, ui, leftW, topH, showRight, spread = false, showHeatBelow = heat)
                        }
                        if (heat) {
                            Spacer(GlanceModifier.height(ColGap))
                            Heat(s, c, ui, innerW)
                        }
                    }
                }
            }
        }
    }
}

/** 中と大の上の段。左に今日（または計測中）、右にボタン。 */
@Composable
private fun Top(s: WidgetSnapshot, c: WidgetConfig, ui: Ui, leftW: Dp, height: Dp, showRight: Boolean, spread: Boolean, showHeatBelow: Boolean) {
    Row(GlanceModifier.fillMaxSize()) {
        Box(GlanceModifier.defaultWeight().fillMaxHeight()) {
            Left(s, c, ui, leftW, spread = spread, center = false, showHeatBelow = showHeatBelow)
        }
        if (showRight) {
            Spacer(GlanceModifier.width(ColGap))
            if (s.timer != null) RunningButtons(s.timer, ui, height) else SubjectButtons(s, c, ui)
        }
    }
}

@Composable
private fun Left(s: WidgetSnapshot, c: WidgetConfig, ui: Ui, width: Dp, spread: Boolean, center: Boolean, showHeatBelow: Boolean) {
    if (s.timer != null) Running(s, s.timer, ui, spread) else Today(s, c, ui, width, spread, center, showHeatBelow)
}

/** 縦に並べるときの間。spread なら上下いっぱいに均等に広げる（設計書の space-between）。 */
@Composable
private fun ColumnScope.Gap(spread: Boolean, dp: Dp) {
    if (spread) Spacer(GlanceModifier.defaultWeight()) else Spacer(GlanceModifier.height(dp))
}

private fun style(color: Color, sp: Float, bold: Boolean = false, mono: Boolean = false) = TextStyle(
    color = ColorProvider(color), fontSize = sp.sp,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    fontFamily = if (mono) FontFamily.Monospace else null,
)

@Composable
private fun Today(s: WidgetSnapshot, c: WidgetConfig, ui: Ui, width: Dp, spread: Boolean, center: Boolean, showHeatBelow: Boolean) {
    val p = ui.p
    val cookie = ui.small && c.shape == WidgetShape.COOKIE
    val showGoal = c.showGoal && !cookie && s.goalMinutes > 0
    val showStreak = c.showStreak && !showHeatBelow
    Column(GlanceModifier.fillMaxSize(), horizontalAlignment = if (center) Alignment.CenterHorizontally else Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(ImageProvider(WidgetImages.logo(p.accent.toArgb(), p.logoIn.toArgb(), ui.d)), null, GlanceModifier.size(16.dp))
            Spacer(GlanceModifier.width(6.dp))
            Text("TODAY", style = style(p.sub, 10f, bold = true, mono = true))
        }
        Gap(spread, 2.dp)
        Hero(s.todaySec, ui, str(me.m4sak1.wadachi.R.string.n_today, hm(s.todaySec)))
        if (showGoal) {
            Gap(spread, 6.dp)
            val left = (s.goalMinutes * 60L - s.todaySec).coerceAtLeast(0)
            val pct = (s.progress * 100).toInt()
            Image(
                ImageProvider(WidgetImages.wave(width.value, s.progress, p.accent.toArgb(), p.track.toArgb(), ui.d)),
                str(me.m4sak1.wadachi.R.string.w_goal_pct_cd, pct), GlanceModifier.fillMaxWidth().height(12.dp), contentScale = ContentScale.FillBounds,
            )
            Spacer(GlanceModifier.height(2.dp))
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (left == 0L) str(me.m4sak1.wadachi.R.string.w_goal_done) else str(me.m4sak1.wadachi.R.string.w_left, hm(left)), GlanceModifier.defaultWeight(), style = style(p.sub, ui.smallSp), maxLines = 1)
                Text("$pct%", style = style(p.sub, ui.smallSp, bold = true, mono = true))
            }
        }
        if (showStreak && s.streak > 0) {
            Gap(spread, 6.dp)
            Text(str(me.m4sak1.wadachi.R.string.w_streak_days, s.streak), style = style(p.sub, ui.smallSp, bold = true))
        }
    }
}

/** 大きな「2h 30m」。数字は大きく太く、単位は小さく薄く。 */
@Composable
private fun Hero(sec: Long, ui: Ui, description: String) {
    val p = ui.p
    val bigSp = if (ui.small) (if (ui.big) 38f else 32f) else (if (ui.big) 46f else 40f)
    val unitSp = if (ui.small) 15f else 18f
    // 文字の下の余白の差だけ単位を持ち上げ、数字と単位の並びをそろえる
    val lift = ((bigSp - unitSp) * 0.22f).dp
    val h = sec / 3600; val m = sec % 3600 / 60
    Row(GlanceModifier.semantics { contentDescription = description }, verticalAlignment = Alignment.Bottom) {
        if (h > 0) {
            Text("$h", style = style(p.fg, bigSp, bold = true), maxLines = 1)
            Text("h", GlanceModifier.padding(bottom = lift), style = style(p.sub, unitSp, bold = true), maxLines = 1)
            Text(" $m", style = style(p.fg, bigSp, bold = true), maxLines = 1)
        } else Text("$m", style = style(p.fg, bigSp, bold = true), maxLines = 1)
        Text("m", GlanceModifier.padding(bottom = lift), style = style(p.sub, unitSp, bold = true), maxLines = 1)
    }
}

/** 科目の色の点。背景色の細い輪で囲む。 */
@Composable
private fun Dot(color: Color, ring: Color) {
    Box(GlanceModifier.size(12.dp).background(ColorProvider(ring)).cornerRadius(6.dp), contentAlignment = Alignment.Center) {
        Box(GlanceModifier.size(8.dp).background(ColorProvider(color)).cornerRadius(4.dp)) {}
    }
}

@Composable
private fun Running(s: WidgetSnapshot, t: WidgetTimer, ui: Ui, spread: Boolean) {
    val p = ui.p
    Column(GlanceModifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Dot(SubjectColors.color(t.subjectColorKey, p.dark), p.logoIn)
            Spacer(GlanceModifier.width(4.dp))
            Text("${t.subjectName} · ${t.label}", style = style(p.fg, ui.smallSp, bold = true), maxLines = 1)
        }
        Gap(spread, 2.dp)
        // 経過時間は秒を進めず、分単位で更新する（電池のため）
        Hero(t.focusSec, ui, str(me.m4sak1.wadachi.R.string.w_elapsed, hm(t.focusSec)))
        Gap(spread, 6.dp)
        if (t.sets > 0) {
            val n = t.sets.coerceIn(1, 12)
            Image(
                ImageProvider(WidgetImages.sets(n, t.done, t.current, p.accent.toArgb(), p.track.toArgb(), ui.d)),
                str(me.m4sak1.wadachi.R.string.w_sets_cd, t.sets, t.done), GlanceModifier.width((n * 10 + (n - 1) * 5).dp).height(10.dp),
            )
        } else {
            Text(str(me.m4sak1.wadachi.R.string.n_today, hm(s.todaySec + t.focusSec)), style = style(p.sub, ui.smallSp), maxLines = 1)
        }
    }
}

/** 形の画像を敷いたボタン。角の丸みが四隅で違うボタンは、Glance の角丸では描けないため。 */
@Composable
private fun ShapedButton(modifier: GlanceModifier, shape: Int, color: Color, action: Action, content: @Composable () -> Unit) {
    Box(modifier.clickable(action), contentAlignment = Alignment.Center) {
        Image(ImageProvider(shape), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.FillBounds, colorFilter = ColorFilter.tint(ColorProvider(color)))
        content()
    }
}

@Composable
private fun SubjectButtons(s: WidgetSnapshot, c: WidgetConfig, ui: Ui) {
    val p = ui.p
    val list = if (c.fixedSubjects.isNotEmpty()) c.fixedSubjects.mapNotNull { id -> s.all.firstOrNull { it.id == id } }.take(3) else s.recent.take(3)
    Column(GlanceModifier.width(RightW).fillMaxHeight()) {
        if (list.isEmpty()) {
            ShapedButton(GlanceModifier.fillMaxWidth().defaultWeight(), R.drawable.widget_btn_single, p.btnBg,
                actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))) {
                Text(str(me.m4sak1.wadachi.R.string.w_add_subjects), GlanceModifier.padding(horizontal = 12.dp), style = style(p.btnFg, 12f, bold = true))
            }
        }
        list.forEachIndexed { i, sub ->
            if (i > 0) Spacer(GlanceModifier.height(3.dp))
            val shape = when {
                list.size == 1 -> R.drawable.widget_btn_single
                i == 0 -> R.drawable.widget_btn_top
                i == list.lastIndex -> R.drawable.widget_btn_bottom
                else -> R.drawable.widget_btn_mid
            }
            ShapedButton(GlanceModifier.fillMaxWidth().defaultWeight(), shape, p.btnBg, actionRunCallback<StartCallback>(actionParametersOf(SubjectIdKey to sub.id))) {
                Row(GlanceModifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(ImageProvider(R.drawable.widget_ic_play), null, GlanceModifier.size(18.dp), colorFilter = ColorFilter.tint(ColorProvider(p.btnFg)))
                    Spacer(GlanceModifier.width(8.dp))
                    Text(sub.name, GlanceModifier.defaultWeight(), style = style(p.btnFg, 13f, bold = true), maxLines = 1)
                    Dot(SubjectColors.color(sub.colorKey, p.dark), p.logoIn)
                }
            }
        }
    }
}

@Composable
private fun RunningButtons(t: WidgetTimer, ui: Ui, height: Dp) {
    val p = ui.p
    // 設計書の 3:2。Glance は比率で分けられないので、高さを計算して分ける。
    val pauseH = (height - 3.dp) * 0.6f
    val stopH = height - 3.dp - pauseH
    Column(GlanceModifier.width(RightW).fillMaxHeight()) {
        ShapedButton(GlanceModifier.fillMaxWidth().height(pauseH), R.drawable.widget_btn_pause, p.accent, actionRunCallback<PauseCallback>()) {
            Row(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(if (t.paused) R.drawable.widget_ic_play else R.drawable.widget_ic_pause), null, GlanceModifier.size(26.dp), colorFilter = ColorFilter.tint(ColorProvider(p.onAccent)))
                Spacer(GlanceModifier.width(6.dp))
                Text(str(if (t.paused) me.m4sak1.wadachi.R.string.resume else me.m4sak1.wadachi.R.string.pause), style = style(p.onAccent, 13f, bold = true), maxLines = 1)
            }
        }
        Spacer(GlanceModifier.height(3.dp))
        ShapedButton(GlanceModifier.fillMaxWidth().height(stopH), R.drawable.widget_btn_stop, p.btnBg, actionRunCallback<FinishCallback>()) {
            Row(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(R.drawable.widget_ic_stop), null, GlanceModifier.size(20.dp), colorFilter = ColorFilter.tint(ColorProvider(p.btnFg)))
                Spacer(GlanceModifier.width(6.dp))
                Text(str(me.m4sak1.wadachi.R.string.finish), style = style(p.btnFg, 13f, bold = true), maxLines = 1)
            }
        }
    }
}

/** 大の下の段。直近5週間の轍と連続記録。 */
@Composable
private fun Heat(s: WidgetSnapshot, c: WidgetConfig, ui: Ui, width: Dp) {
    val p = ui.p
    Column(GlanceModifier.fillMaxWidth()) {
        Row(GlanceModifier.fillMaxWidth().height(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(str(me.m4sak1.wadachi.R.string.w_trail), GlanceModifier.defaultWeight(), style = style(p.fg, 13f, bold = true))
            if (c.showStreak) Text(str(me.m4sak1.wadachi.R.string.w_streak_best, s.streak, s.best), style = style(p.sub, 12f, bold = true), maxLines = 1)
        }
        Spacer(GlanceModifier.height(8.dp))
        Image(
            ImageProvider(WidgetImages.heat(width.value, s.heat, s.todayIndex, p.empty.toArgb(), p.track.toArgb(), ui.d)),
            str(me.m4sak1.wadachi.R.string.w_heat_cd), GlanceModifier.fillMaxWidth().height(106.dp), contentScale = ContentScale.FillBounds,
        )
    }
}
