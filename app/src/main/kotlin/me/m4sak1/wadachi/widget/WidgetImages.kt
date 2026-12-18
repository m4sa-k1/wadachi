package me.m4sak1.wadachi.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.sin

/** Glance では波線や轍を描けないので、画像にして渡す（docs/spec.md §3 F7）。 */
object WidgetImages {
    private val levels = intArrayOf(0xFFE4DACD.toInt(), 0xFFFFB59C.toInt(), 0xFFE9805A.toInt(), 0xFFC9522A.toInt(), 0xFFA8330F.toInt())

    /** 目標への進み具合の波線。 */
    fun wave(progress: Float, fg: Int, track: Int): Bitmap {
        val w = 480; val h = 36
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 12f; strokeCap = Paint.Cap.ROUND }
        val pad = 8f
        val split = pad + (w - 2 * pad) * progress.coerceIn(0f, 1f)
        p.color = track
        c.drawLine(minOf(split + 14f, w - pad), h / 2f, w - pad, h / 2f, p)
        if (progress > 0f) {
            p.color = fg
            val path = Path().apply {
                var x = pad
                moveTo(x, h / 2f)
                while (x < split) { x += 2f; lineTo(x, h / 2f + 7f * sin((x - pad) / 11f)) }
            }
            c.drawPath(path, p)
        }
        return bmp
    }

    /** 直近5週間の轍（1行が1週間）。-1 はこれからの日。 */
    fun heat(levelsList: List<Int>, todayIndex: Int, emptyColor: Int): Bitmap {
        val cell = 40; val gap = 8
        val cols = 7; val rows = 5
        val bmp = Bitmap.createBitmap(cols * cell + (cols - 1) * gap, rows * cell + (rows - 1) * gap, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        levelsList.forEachIndexed { i, lv ->
            val x = (i % 7) * (cell + gap).toFloat(); val y = (i / 7) * (cell + gap).toFloat()
            val r = RectF(x, y, x + cell, y + cell)
            if (lv < 0) {
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = emptyColor
                p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(6f, 6f), 0f)
                c.drawRoundRect(r.apply { inset(2f, 2f) }, 10f, 10f, p)
                p.pathEffect = null
            } else {
                p.style = Paint.Style.FILL; p.color = if (lv == 0) emptyColor else levels[lv]
                if (i == todayIndex) c.drawOval(r, p) else c.drawRoundRect(r, 10f, 10f, p)
            }
        }
        return bmp
    }
}
