package me.m4sak1.wadachi.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import java.time.format.TextStyle
import java.util.Locale
import me.m4sak1.wadachi.R
import me.m4sak1.wadachi.ui.log.DayReport
import me.m4sak1.wadachi.ui.theme.SubjectColors

/**
 * その日の記録を画像にする（端末の中で作る。通信しない）。
 * 合計時間、その日の「轍」（時刻の道に、勉強した時間を科目の色で刻んだもの）、科目ごとの割合を描く。
 * ストーリーは上 約14%・下 約20% に大事な情報を置かない（Instagram の表示と重なるため）。
 */
object DayShareImage {
    private const val TERRACOTTA = 0xFFA8330F.toInt()
    private const val CREAM = 0xFFFBF6EE.toInt()
    private const val PANEL = 0xFFF3EADF.toInt()
    private const val TRACK = 0xFFE4DACD.toInt()
    private const val INK = 0xFF1F1A16.toInt()
    private const val VARIANT = 0xFF54463D.toInt()
    private const val LINE = 0xFFD8CCBE.toInt()

    private class Faces(val bold: Typeface, val extra: Typeface, val mono: Typeface, val locales: android.os.LocaleList)

    fun render(context: Context, r: DayReport, shape: ShareShape): Bitmap {
        val bmp = Bitmap.createBitmap(shape.width, shape.height, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val locale = context.resources.configuration.locales[0]
        // 中国語のときは、日本の字形の LINE Seed JP ではなく、端末の中国語の書体（SC / TC）で描く
        val chinese = locale.language == "zh"
        val bold = if (chinese) Typeface.create(Typeface.SANS_SERIF, 700, false)
            else ResourcesCompat.getFont(context, R.font.line_seed_jp_bold) ?: Typeface.DEFAULT_BOLD
        val extra = if (chinese) Typeface.create(Typeface.SANS_SERIF, 900, false)
            else ResourcesCompat.getFont(context, R.font.line_seed_jp_extrabold) ?: bold
        val mono = ResourcesCompat.getFont(context, R.font.google_sans_code) ?: Typeface.MONOSPACE
        val f = Faces(bold, extra, mono, android.os.LocaleList(locale))
        cv.drawColor(CREAM)
        val names = r.subjects.map { it.name ?: context.getString(R.string.uncategorized) }
        val sliceNames = r.slices.map { it.subjectName ?: context.getString(R.string.uncategorized) }
        val date = "${r.date.year}.%02d.%02d ".format(r.date.monthValue, r.date.dayOfMonth) +
            r.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
        val sub = "STUDY LOG · ${r.slices.size} SESSION${if (r.slices.size == 1) "" else "S"} · " +
            "${DayReport.clock(r.firstStart)}–${DayReport.clock(r.lastEnd)}"
        if (shape == ShareShape.STORY) story(cv, r, shape, f, date, sub, names, sliceNames)
        else post(cv, r, shape, f, date, sub, names, sliceNames)
        return bmp
    }

    private fun Faces.paint(color: Int, size: Float, face: Typeface, align: Paint.Align = Paint.Align.CENTER) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = face; textAlign = align; textLocales = locales }

    private fun Paint.fit(text: String, maxWidth: Float): Paint {
        while (measureText(text) > maxWidth && textSize > 8f) textSize *= 0.96f
        return this
    }

    private fun Paint.lineHeight(): Float = fontMetrics.let { it.descent - it.ascent }

    private fun Canvas.textAt(text: String, x: Float, top: Float, p: Paint): Float {
        val m = p.fontMetrics
        drawText(text, x, top - m.ascent, p)
        return top + (m.descent - m.ascent)
    }

    /** 長すぎる名前は、末尾を「…」にして幅に収める。 */
    private fun Paint.ellipsize(text: String, maxWidth: Float): String {
        if (measureText(text) <= maxWidth) return text
        var t = text
        while (t.isNotEmpty() && measureText("$t…") > maxWidth) t = t.dropLast(1)
        return "$t…"
    }

    private fun color(key: String?): Int = SubjectColors.color(key, false).toArgb()

    private fun hm(sec: Long) = me.m4sak1.wadachi.ui.common.hmText(sec)

    /** 1時間ごとの目盛りの間隔（時間の幅が広いときは間引く）。 */
    private fun step(hours: Int) = when { hours <= 8 -> 1; hours <= 16 -> 2; else -> 3 }

    private fun roundRect(cv: Canvas, rect: RectF, radius: Float, color: Int) {
        cv.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    /** 科目ごとの割合の棒。両端だけ丸く、区切りは少しあける。 */
    private fun drawBar(cv: Canvas, r: DayReport, left: Float, top: Float, right: Float, h: Float) {
        val total = r.subjects.sumOf { it.sec }.coerceAtLeast(1L)
        val gap = 6f
        val full = right - left - gap * (r.subjects.size - 1)
        var x = left
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        r.subjects.forEachIndexed { i, s ->
            val w = full * s.sec / total
            val big = h / 2; val small = 6f
            val first = i == 0; val last = i == r.subjects.lastIndex
            val radii = floatArrayOf(
                if (first) big else small, if (first) big else small, if (last) big else small, if (last) big else small,
                if (last) big else small, if (last) big else small, if (first) big else small, if (first) big else small,
            )
            p.color = color(s.colorKey)
            cv.drawPath(Path().apply { addRoundRect(RectF(x, top, x + w, top + h), radii, Path.Direction.CW) }, p)
            x += w + gap
        }
    }

    /** 科目の一覧（色の丸、名前、時間）。[cols] 列に並べ、入りきらない分は「+N」にまとめる。下端を返す。 */
    private fun drawLegend(cv: Canvas, r: DayReport, names: List<String>, left: Float, top: Float, right: Float, cols: Int, rows: Int, size: Float, f: Faces): Float {
        val colW = (right - left - 32f * (cols - 1)) / cols
        val nameP = f.paint(INK, size, f.bold, Paint.Align.LEFT)
        val timeP = f.paint(VARIANT, size * 0.9f, f.mono, Paint.Align.RIGHT)
        val rowH = nameP.lineHeight() + 14f
        val max = cols * rows
        val shown = if (r.subjects.size > max) max - 1 else r.subjects.size
        val dot = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until shown) {
            val s = r.subjects[i]
            val x = left + (i % cols) * (colW + 32f)
            val y = top + (i / cols) * rowH
            dot.color = color(s.colorKey)
            cv.drawCircle(x + size * 0.35f, y + nameP.lineHeight() / 2, size * 0.32f, dot)
            val time = hm(s.sec)
            val tw = timeP.measureText(time)
            val nameX = x + size * 0.95f
            cv.textAt(nameP.ellipsize(names[i], colW - (nameX - x) - tw - 16f), nameX, y, nameP)
            cv.textAt(time, x + colW, y + (nameP.lineHeight() - timeP.lineHeight()) / 2, timeP)
        }
        if (r.subjects.size > shown) {
            val i = shown
            val x = left + (i % cols) * (colW + 32f)
            val y = top + (i / cols) * rowH
            val rest = r.subjects.drop(shown).sumOf { it.sec }
            cv.textAt("+${r.subjects.size - shown}", x, y, f.paint(VARIANT, size, f.bold, Paint.Align.LEFT))
            cv.textAt(hm(rest), x + colW, y + (nameP.lineHeight() - timeP.lineHeight()) / 2, timeP)
        }
        val used = ((minOf(r.subjects.size, max) + cols - 1) / cols)
        return top + used * rowH - 14f
    }

    /** 9:16。上から日付、合計、縦の轍、科目の割合、wadachi。 */
    private fun story(cv: Canvas, r: DayReport, shape: ShareShape, f: Faces, date: String, sub: String, names: List<String>, sliceNames: List<String>) {
        val w = shape.width.toFloat(); val h = shape.height.toFloat()
        val cx = w / 2
        val left = 96f; val right = w - 96f
        var y = h * 0.15f
        y = cv.textAt(date, cx, y, f.paint(VARIANT, 34f, f.mono)) + 12f
        val total = hm(r.totalSec)
        y = cv.textAt(total, cx, y, f.paint(INK, 168f, f.extra).fit(total, w * 0.8f)) + 6f
        y = cv.textAt(sub, cx, y, f.paint(VARIANT, 30f, f.mono).fit(sub, right - left)) + 40f

        // 縦の轍の枠
        val panel = RectF(left, y, right, y + 560f)
        roundRect(cv, panel, 48f, PANEL)
        val startH = r.firstStart / 60
        val endH = maxOf((r.lastEnd + 59) / 60, startH + 1)
        val hours = endH - startH
        val top = panel.top + 48f; val bottom = panel.bottom - 48f
        val perMin = (bottom - top) / (hours * 60f)
        fun yy(min: Int) = top + (min - startH * 60) * perMin
        val axisP = f.paint(VARIANT, 26f, f.mono, Paint.Align.RIGHT)
        val railX = panel.left + 170f; val railW = 40f
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LINE; strokeWidth = 2f; pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 8f), 0f) }
        val st = step(hours)
        for (hh in startH..endH step st) {
            val ly = yy(hh * 60)
            cv.drawLine(railX - 16f, ly, panel.right - 40f, ly, line)
            cv.drawText("${hh % 24}:00", railX - 32f, ly - (axisP.fontMetrics.ascent + axisP.fontMetrics.descent) / 2, axisP)
        }
        roundRect(cv, RectF(railX, top, railX + railW, bottom), railW / 2, TRACK)
        val labelP = f.paint(INK, 32f, f.bold, Paint.Align.LEFT)
        val timeP = f.paint(VARIANT, 26f, f.mono, Paint.Align.LEFT)
        val labelH = labelP.lineHeight()
        var lastLabel = Float.NEGATIVE_INFINITY
        val labelX = railX + railW + 32f
        r.slices.forEachIndexed { i, s ->
            val y0 = yy(s.startMin); val y1 = maxOf(yy(s.endMin), y0 + 10f)
            roundRect(cv, RectF(railX, y0, railX + railW, y1), railW / 2, color(s.colorKey))
            // 札は重ならないときだけ書く（短い記録が続くときは、色の刻みだけ）
            val ly = (y0 + y1) / 2 - labelH / 2
            if (ly >= lastLabel + 6f && ly + labelH <= panel.bottom - 16f) {
                val time = hm(s.session.durationSec)
                val tw = timeP.measureText(time)
                val maxName = panel.right - 40f - labelX - tw - 20f
                val name = labelP.ellipsize(sliceNames[i], maxName)
                cv.textAt(name, labelX, ly, labelP)
                cv.textAt(time, labelX + labelP.measureText(name) + 20f, ly + (labelH - timeP.lineHeight()) / 2, timeP)
                lastLabel = ly + labelH
            }
        }
        y = panel.bottom + 40f
        drawBar(cv, r, left, y, right, 28f)
        y = drawLegend(cv, r, names, left, y + 28f + 28f, right, 2, 2, 32f, f) + 36f
        val brandP = f.paint(TERRACOTTA, 60f, f.extra)
        cv.textAt("wadachi", cx, y, brandP)
    }

    /** 16:9。左に日付・合計・科目、右に横の轍。 */
    private fun post(cv: Canvas, r: DayReport, shape: ShareShape, f: Faces, date: String, sub: String, names: List<String>, sliceNames: List<String>) {
        val w = shape.width.toFloat(); val h = shape.height.toFloat()
        val pad = 56f
        val colRight = 520f
        var y = pad + 8f
        y = cv.textAt(date, pad, y, f.paint(VARIANT, 26f, f.mono, Paint.Align.LEFT)) + 6f
        val total = hm(r.totalSec)
        y = cv.textAt(total, pad, y, f.paint(INK, 110f, f.extra, Paint.Align.LEFT).fit(total, colRight - pad)) + 4f
        y = cv.textAt(sub, pad, y, f.paint(VARIANT, 22f, f.mono, Paint.Align.LEFT).fit(sub, colRight - pad)) + 32f
        drawBar(cv, r, pad, y, colRight, 22f)
        drawLegend(cv, r, names, pad, y + 22f + 24f, colRight, 1, 4, 26f, f)
        val brandP = f.paint(TERRACOTTA, 40f, f.extra, Paint.Align.LEFT)
        cv.textAt("wadachi", pad, h - pad - brandP.lineHeight(), brandP)

        // 横の轍
        val panel = RectF(colRight + 40f, pad, w - pad, h - pad)
        roundRect(cv, panel, 40f, PANEL)
        val startH = r.firstStart / 60
        val endH = maxOf((r.lastEnd + 59) / 60, startH + 1)
        val hours = endH - startH
        val left = panel.left + 40f; val right = panel.right - 40f
        val perMin = (right - left) / (hours * 60f)
        fun xx(min: Int) = left + (min - startH * 60) * perMin
        val railTop = panel.centerY() - 22f; val railH = 44f
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LINE; strokeWidth = 2f; pathEffect = android.graphics.DashPathEffect(floatArrayOf(4f, 8f), 0f) }
        val axisP = f.paint(VARIANT, 22f, f.mono)
        val st = step(hours)
        for (hh in startH..endH step st) {
            val lx = xx(hh * 60)
            cv.drawLine(lx, railTop - 30f, lx, railTop + railH + 30f, line)
            cv.textAt("${hh % 24}", lx, railTop + railH + 40f, axisP)
        }
        roundRect(cv, RectF(left, railTop, right, railTop + railH), railH / 2, TRACK)
        val labelP = f.paint(INK, 24f, f.bold)
        val timeP = f.paint(VARIANT, 20f, f.mono)
        // 札は上と下に交互に置き、重なるものは書かない
        val lastEnd = floatArrayOf(Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY)
        r.slices.forEachIndexed { i, s ->
            val x0 = xx(s.startMin); val x1 = maxOf(xx(s.endMin), x0 + 8f)
            roundRect(cv, RectF(x0, railTop, x1, railTop + railH), railH / 2, color(s.colorKey))
            val cxm = (x0 + x1) / 2
            val time = hm(s.session.durationSec)
            val name = labelP.ellipsize(sliceNames[i], 170f)
            val bw = maxOf(labelP.measureText(name), timeP.measureText(time))
            val side = i % 2
            val lx0 = (cxm - bw / 2).coerceIn(panel.left + 16f, panel.right - 16f - bw)
            if (lx0 >= lastEnd[side] + 12f) {
                val cxl = lx0 + bw / 2
                if (side == 0) {
                    val top = railTop - 54f - labelP.lineHeight() - timeP.lineHeight()
                    val ny = cv.textAt(name, cxl, top, labelP)
                    cv.textAt(time, cxl, ny, timeP)
                } else {
                    val top = railTop + railH + 76f
                    val ny = cv.textAt(name, cxl, top, labelP)
                    cv.textAt(time, cxl, ny, timeP)
                }
                lastEnd[side] = lx0 + bw
            }
        }
    }
}
