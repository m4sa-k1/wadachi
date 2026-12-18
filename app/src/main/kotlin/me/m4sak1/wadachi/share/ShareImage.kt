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
        val bold = ResourcesCompat.getFont(context, R.font.line_seed_jp_bold) ?: Typeface.DEFAULT_BOLD
        val extra = ResourcesCompat.getFont(context, R.font.line_seed_jp_extrabold) ?: bold
        val mono = ResourcesCompat.getFont(context, R.font.google_sans_code) ?: Typeface.MONOSPACE
        fun paint(color: Int, size: Float, face: Typeface, align: Paint.Align = Paint.Align.CENTER) =
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = face; textAlign = align }

        cv.drawColor(CREAM)
        val w = shape.width.toFloat(); val h = shape.height.toFloat()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)

        // 紙吹雪（形は丸・角丸の四角を決まった並びで）
        val rnd = java.util.Random(7)
        repeat(if (shape == ShareShape.STORY) 18 else 14) { i ->
            fill.color = confetti[i % confetti.size]
            val x = rnd.nextFloat() * w; val y = rnd.nextFloat() * h
            val s = 18f + rnd.nextFloat() * 26f
            if (i % 2 == 0) cv.drawCircle(x, y, s / 2, fill)
            else cv.drawRoundRect(RectF(x, y, x + s, y + s), s * 0.3f, s * 0.3f, fill)
        }

        val total = hmText(c.totalSec)
        val title = if (c.kind == GoalKind.DAILY) "今日の目標を達成" else "今週の目標を達成"
        val sub = "GOAL REACHED · ${c.goalMinutes / 60}H"
        val date = "${c.date.year}.%02d.%02d".format(c.date.monthValue, c.date.dayOfMonth)

        if (shape == ShareShape.STORY) {
            val cx = w / 2; val cy = h * 0.37f; val r = w * 0.33f
            fill.color = TERRACOTTA; cv.drawPath(burstPath(cx, cy, r), fill)
            cv.drawText(total, cx, cy + w * 0.07f, paint(0xFFFFFFFF.toInt(), w * 0.19f, extra))
            cv.drawText(title, cx, h * 0.60f, paint(INK, 72f, extra))
            cv.drawText(sub, cx, h * 0.60f + 64f, paint(VARIANT, 36f, mono))
            drawWeek(cv, c, w * 0.12f, h * 0.67f, w * 0.88f, bold, mono)
            cv.drawText("wadachi", cx, h * 0.77f, paint(TERRACOTTA, 56f, extra))
            cv.drawText(date, cx, h * 0.77f + 56f, paint(VARIANT, 34f, mono))
        } else {
            val cx = h * 0.5f + 40f; val cy = h / 2; val r = h * 0.36f
            fill.color = TERRACOTTA; cv.drawPath(burstPath(cx, cy, r), fill)
            cv.drawText(total, cx, cy + h * 0.06f, paint(0xFFFFFFFF.toInt(), h * 0.16f, extra))
            val left = h + 40f + 40f
            cv.drawText(title, left, h * 0.30f, paint(INK, 56f, extra, Paint.Align.LEFT))
            cv.drawText(sub, left, h * 0.30f + 48f, paint(VARIANT, 28f, mono, Paint.Align.LEFT))
            drawWeek(cv, c, left, h * 0.55f, w - 60f, bold, mono)
            cv.drawText("wadachi  $date", left, h * 0.88f, paint(TERRACOTTA, 34f, extra, Paint.Align.LEFT))
        }
        return bmp
    }

    private fun drawWeek(cv: Canvas, c: Celebration, left: Float, top: Float, right: Float, bold: Typeface, mono: Typeface) {
        val gap = 14f
        val cell = (right - left - gap * 6) / 7
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = mono; textSize = cell * 0.34f; textAlign = Paint.Align.CENTER; color = VARIANT }
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = bold; textSize = cell * 0.5f; textAlign = Paint.Align.CENTER; color = 0xFFFFFFFF.toInt() }
        cv.drawText("今週の轍 · ${c.streak}日連続", left, top - 24f, Paint(t).apply { textAlign = Paint.Align.LEFT; textSize = cell * 0.36f })
        val days = "月火水木金土日"
        for (i in 0 until 7) {
            val x = left + i * (cell + gap)
            p.color = levels[c.weekLevels.getOrElse(i) { 0 }]
            val rect = RectF(x, top, x + cell, top + cell)
            if (i == c.todayIndex) cv.drawOval(rect, p) else cv.drawRoundRect(rect, cell * 0.28f, cell * 0.28f, p)
            if (i == c.todayIndex) cv.drawText("${c.date.dayOfMonth}", rect.centerX(), rect.centerY() + label.textSize * 0.35f, label)
            cv.drawText(days[(c.weekStart.value - 1 + i) % 7].toString(), rect.centerX(), top + cell + cell * 0.45f, t)
        }
    }

    private fun hmText(sec: Long): String {
        val h = sec / 3600; val m = sec % 3600 / 60
        return if (h > 0) "${h}h ${"%02d".format(m)}m" else "${m}m"
    }
}
