package me.m4sak1.wadachi.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import kotlin.math.cos
import kotlin.math.sin
import me.m4sak1.wadachi.R
import me.m4sak1.wadachi.service.Celebration
import me.m4sak1.wadachi.service.GoalKind

enum class ShareShape(val width: Int, val height: Int) {
    /** Instagram ストーリー用（9:16）。 */
    STORY(1080, 1920),
    /** X 用（16:9）。 */
    POST(1200, 675),
}

/** ギザギザの丸い形（お祝いの形）。 */
fun burstPath(cx: Float, cy: Float, r: Float, bumps: Int = 12): Path {
    val p = Path()
    val steps = 240
    for (i in 0..steps) {
        val a = (i.toDouble() / steps) * Math.PI * 2
        val rr = r * (1f + 0.07f * cos(bumps * a).toFloat())
        val x = cx + rr * cos(a).toFloat(); val y = cy + rr * sin(a).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    return p
}

/** 達成を画像にする（端末の中で作る。通信しない）。ストーリーは上 約14%・下 約20% に大事な情報を置かない。 */
object ShareImage {
    private const val TERRACOTTA = 0xFFA8330F.toInt()
    private const val CREAM = 0xFFFBF6EE.toInt()
    private const val INK = 0xFF1F1A16.toInt()
    private const val VARIANT = 0xFF54463D.toInt()
    private val levels = intArrayOf(0xFFE4DACD.toInt(), 0xFFFFB59C.toInt(), 0xFFE9805A.toInt(), 0xFFC9522A.toInt(), 0xFFA8330F.toInt())
    private val confetti = intArrayOf(0xFFFFB59C.toInt(), 0xFFFFDBCF.toInt(), 0xFFE9805A.toInt(), 0xFF2C6765.toInt(), 0xFFF0C048.toInt())

    fun render(context: Context, c: Celebration, shape: ShareShape): Bitmap {
        val bmp = Bitmap.createBitmap(shape.width, shape.height, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val locale = context.resources.configuration.locales[0]
        // 中国語のときは、日本の字形の LINE Seed JP ではなく、端末の中国語の書体（SC / TC）で描く
        val chinese = locale.language == "zh"
        val bold = if (chinese) Typeface.create(Typeface.SANS_SERIF, 700, false)
            else ResourcesCompat.getFont(context, R.font.line_seed_jp_bold) ?: Typeface.DEFAULT_BOLD
        val extra = if (chinese) Typeface.create(Typeface.SANS_SERIF, 900, false)
            else ResourcesCompat.getFont(context, R.font.line_seed_jp_extrabold) ?: bold
        textLocales = android.os.LocaleList(locale)
        val mono = ResourcesCompat.getFont(context, R.font.google_sans_code) ?: Typeface.MONOSPACE
        val f = Faces(bold, extra, mono)

        cv.drawColor(CREAM)
        val w = shape.width.toFloat(); val h = shape.height.toFloat()
        val texts = Texts(
            total = hmText(c.totalSec),
            title = context.getString(if (c.kind == GoalKind.DAILY) R.string.goal_reached_daily else R.string.goal_reached_weekly),
            sub = "GOAL REACHED · ${hmText(c.goalMinutes * 60L).uppercase()}",
            week = context.getString(R.string.share_week, c.streak),
            date = "${c.date.year}.%02d.%02d".format(c.date.monthValue, c.date.dayOfMonth),
            locale = context.resources.configuration.locales[0],
        )
        // 文字や形を置く場所。紙吹雪はここを避ける
        val keepOut = if (shape == ShareShape.STORY) story(cv, c, w, h, f, texts) else post(cv, c, w, h, f, texts)
        drawConfetti(cv, w, h, if (shape == ShareShape.STORY) 16 else 12, keepOut)
        return bmp
    }

    private class Faces(val bold: Typeface, val extra: Typeface, val mono: Typeface)
    private class Texts(val total: String, val title: String, val sub: String, val week: String, val date: String, val locale: java.util.Locale)

    /** 文字の言語（中国語の簡体字・繁体字で、OS が正しい字形を選ぶため）。 */
    private var textLocales: android.os.LocaleList = android.os.LocaleList.getDefault()

    private fun paint(color: Int, size: Float, face: Typeface, align: Paint.Align = Paint.Align.CENTER) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = face; textAlign = align; textLocales = this@ShareImage.textLocales }

    /** 幅 [maxWidth] に収まるまで文字を小さくする。 */
    private fun Paint.fit(text: String, maxWidth: Float): Paint {
        while (measureText(text) > maxWidth && textSize > 8f) textSize *= 0.96f
        return this
    }

    /** 文字の高さ（上端から下端）。 */
    private fun Paint.lineHeight(): Float = fontMetrics.let { it.descent - it.ascent }

    /** 上端 [top] に合わせて1行を描き、下端を返す。 */
    private fun Canvas.textAt(text: String, x: Float, top: Float, p: Paint): Float {
        val m = p.fontMetrics
        drawText(text, x, top - m.ascent, p)
        return top + (m.descent - m.ascent)
    }

    /** ギザギザの丸の中に、合計時間を上下左右の中央で描く。 */
    private fun drawBurst(cv: Canvas, cx: Float, cy: Float, r: Float, total: String, f: Faces) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TERRACOTTA }
        cv.drawPath(burstPath(cx, cy, r), fill)
        // 内側の円（凹みの分を引いた半径）の幅の 78% に収める
        val p = paint(0xFFFFFFFF.toInt(), r * 0.5f, f.extra).fit(total, r * 0.93f * 2 * 0.78f)
        val m = p.fontMetrics
        cv.drawText(total, cx, cy - (m.ascent + m.descent) / 2, p)
    }

    /** 9:16。上 14% と下 20% は Instagram の表示と重なるので、中身は間に収める。 */
    private fun story(cv: Canvas, c: Celebration, w: Float, h: Float, f: Faces, t: Texts): List<RectF> {
        val cx = w / 2
        val top = h * 0.15f
        val r = w * 0.24f
        val burstTop = top + 20f
        val cy = burstTop + r * 1.07f
        drawBurst(cv, cx, cy, r, t.total, f)
        var y = cy + r * 1.07f + 48f
        val titleP = paint(INK, 76f, f.extra).fit(t.title, w * 0.84f)
        y = cv.textAt(t.title, cx, y, titleP) + 10f
        y = cv.textAt(t.sub, cx, y, paint(VARIANT, 34f, f.mono)) + 48f
        val weekLeft = w * 0.13f; val weekRight = w * 0.87f
        y = drawWeek(cv, c, weekLeft, y, weekRight, f, t.week, t.locale) + 48f
        y = cv.textAt("wadachi", cx, y, paint(TERRACOTTA, 60f, f.extra)) + 4f
        y = cv.textAt(t.date, cx, y, paint(VARIANT, 32f, f.mono))
        return listOf(RectF(cx - r * 1.15f, burstTop - 10f, cx + r * 1.15f, cy + r * 1.15f), RectF(weekLeft - 20f, cy + r, weekRight + 20f, y + 20f))
    }

    /** 16:9。左にギザギザの丸、右に文字。 */
    private fun post(cv: Canvas, c: Celebration, w: Float, h: Float, f: Faces, t: Texts): List<RectF> {
        val pad = 64f
        val r = h * 0.33f
        val cx = pad + r * 1.07f + 8f; val cy = h / 2
        drawBurst(cv, cx, cy, r, t.total, f)
        val left = cx + r * 1.07f + 72f
        val right = w - pad
        val colW = right - left
        val titleP = paint(INK, 60f, f.extra, Paint.Align.LEFT).fit(t.title, colW)
        val subP = paint(VARIANT, 26f, f.mono, Paint.Align.LEFT).fit(t.sub, colW)
        val brandP = paint(TERRACOTTA, 36f, f.extra, Paint.Align.LEFT)
        val dateP = paint(VARIANT, 26f, f.mono, Paint.Align.LEFT)
        // 右の列全体の高さを先に測り、上下の中央に置く
        val weekH = weekHeight(left, right)
        val blockH = titleP.lineHeight() + 8f + subP.lineHeight() + 44f + weekH + 44f + brandP.lineHeight()
        var y = (h - blockH) / 2
        y = cv.textAt(t.title, left, y, titleP) + 8f
        y = cv.textAt(t.sub, left, y, subP) + 44f
        y = drawWeek(cv, c, left, y, right, f, t.week, t.locale) + 44f
        val brandTop = y
        val bx = left + brandP.measureText("wadachi") + 20f
        y = cv.textAt("wadachi", left, brandTop, brandP)
        // 日付は wadachi と下の線をそろえる
        cv.drawText(t.date, bx, brandTop - brandP.fontMetrics.ascent, dateP)
        return listOf(RectF(cx - r * 1.15f, cy - r * 1.15f, cx + r * 1.15f, cy + r * 1.15f), RectF(left - 24f, (h - blockH) / 2 - 24f, w, y + 24f))
    }

    private const val WEEK_GAP = 12f
    private fun cellSize(left: Float, right: Float) = (right - left - WEEK_GAP * 6) / 7
    private fun weekHeight(left: Float, right: Float): Float {
        val cell = cellSize(left, right)
        return cell * 0.32f * 1.4f + 14f + cell + 10f + cell * 0.3f * 1.4f
    }

    /** 今週の7日。上に見出し、下に曜日。下端を返す。 */
    private fun drawWeek(cv: Canvas, c: Celebration, left: Float, top: Float, right: Float, f: Faces, heading: String, locale: java.util.Locale): Float {
        val cell = cellSize(left, right)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val headP = paint(VARIANT, cell * 0.32f, f.bold, Paint.Align.LEFT).fit(heading, right - left)
        val dayP = paint(VARIANT, cell * 0.3f, f.bold)
        val numP = paint(0xFFFFFFFF.toInt(), cell * 0.42f, f.extra)
        var y = cv.textAt(heading, left, top, headP) + 14f
                for (i in 0 until 7) {
            val x = left + i * (cell + WEEK_GAP)
            val today = i == c.todayIndex
            p.color = if (today) TERRACOTTA else levels[c.weekLevels.getOrElse(i) { 0 }]
            val rect = RectF(x, y, x + cell, y + cell)
            if (today) cv.drawOval(rect, p) else cv.drawRoundRect(rect, cell * 0.28f, cell * 0.28f, p)
            if (today) {
                val m = numP.fontMetrics
                cv.drawText("${c.date.dayOfMonth}", rect.centerX(), rect.centerY() - (m.ascent + m.descent) / 2, numP)
            }
            cv.textAt(me.m4sak1.wadachi.ui.common.weekdayNarrow(c.weekStart.plus(i.toLong()), locale), rect.centerX(), y + cell + 10f, dayP)
        }
        y += cell + 10f + dayP.lineHeight()
        return y
    }

    /** 紙吹雪（丸と角丸の四角）。文字や形に重ねない。 */
    private fun drawConfetti(cv: Canvas, w: Float, h: Float, count: Int, keepOut: List<RectF>) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = java.util.Random(7)
        var placed = 0; var tries = 0
        while (placed < count && tries < 400) {
            tries++
            val s = 18f + rnd.nextFloat() * 26f
            val x = 24f + rnd.nextFloat() * (w - 48f - s); val y = 24f + rnd.nextFloat() * (h - 48f - s)
            val box = RectF(x - 8f, y - 8f, x + s + 8f, y + s + 8f)
            if (keepOut.any { RectF.intersects(it, box) }) continue
            fill.color = confetti[placed % confetti.size]
            if (placed % 2 == 0) cv.drawCircle(x + s / 2, y + s / 2, s / 2, fill)
            else cv.drawRoundRect(RectF(x, y, x + s, y + s), s * 0.3f, s * 0.3f, fill)
            placed++
        }
    }

    private fun hmText(sec: Long): String = me.m4sak1.wadachi.ui.common.hmText(sec)
}
