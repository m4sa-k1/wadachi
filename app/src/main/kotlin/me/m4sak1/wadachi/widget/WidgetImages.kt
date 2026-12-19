package me.m4sak1.wadachi.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Glance では波線・轍・クッキー形・ロゴを描けないので、端末で画像にして渡す（docs/spec.md §3 F7）。
 * 形と数値は設計書 design/canvas/WidgetCard.dc.html に合わせる。d は 1dp あたりのピクセル数。
 */
object WidgetImages {
    /** 轍の濃さ（1〜4）。0 は背景ごとの「空」の色を使う。 */
    private val levels = intArrayOf(0, 0xFFFFB59C.toInt(), 0xFFE9805A.toInt(), 0xFFC9522A.toInt(), 0xFFA8330F.toInt())

    private fun px(dp: Float, d: Float) = (dp * d).roundToInt().coerceAtLeast(1)

    /** 円の周りを n 回ふくらませた形（クッキー）。設計書の shapePath と同じ式。 */
    private fun cookiePath(cx: Float, cy: Float, r: Float, a: Float, n: Int, steps: Int = 240) = Path().apply {
        for (i in 0..steps) {
            val th = i.toFloat() / steps * 2 * PI
            val rr = r + a * cos(n * th)
            val x = (cx + rr * cos(th)).toFloat(); val y = (cy + rr * sin(th)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** 左上のアイコン（16dp）。丸の中にクッキーと2本の轍。 */
    fun logo(accent: Int, inner: Int, d: Float): Bitmap {
        val s = px(16f, d)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(s / 108f, s / 108f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = accent; c.drawCircle(54f, 54f, 54f, p)
        p.color = inner; c.drawPath(cookiePath(54f, 54f, 34f, 3.2f, 9, 120), p)
        p.color = accent
        c.drawPath(Path().apply {
            moveTo(35.4f, 78.6f); lineTo(45.3f, 78.6f); quadTo(50.3f, 57.5f, 52.8f, 37.6f); lineTo(51.2f, 37.6f); quadTo(45.9f, 57.5f, 35.4f, 78.6f); close()
            moveTo(72.6f, 78.6f); lineTo(62.7f, 78.6f); quadTo(57.7f, 57.5f, 55.2f, 37.6f); lineTo(56.8f, 37.6f); quadTo(62.1f, 57.5f, 72.6f, 78.6f); close()
        }, p)
        return bmp
    }

    /**
     * 目標への進み具合の波線（高さ 12dp）。進んだぶんは波、残りは平らな線。
     * 設計書の波（幅 250・高さ 16 の箱に 線の太さ 5、山の間隔 28）を、高さ 12dp に縮めた大きさで描く。
     */
    fun wave(widthDp: Float, progress: Float, fg: Int, track: Int, d: Float): Bitmap {
        val w = px(widthDp, d); val h = px(12f, d)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val stroke = 3.75f * d
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND }
        val pad = stroke / 2 + 1f
        val mid = h / 2f
        val amp = 2.25f * d
        val wavelength = 16f * d
        val split = pad + (w - 2 * pad) * progress.coerceIn(0f, 1f)
        val gap = 6f * d
        if (split + gap < w - pad) {
            p.color = track
            c.drawLine(if (progress > 0f) split + gap else pad, mid, w - pad, mid, p)
        }
        if (progress > 0f) {
            p.color = fg
            val path = Path()
            var x = pad
            path.moveTo(x, mid)
            while (x < split) { x = minOf(x + 1f, split); path.lineTo(x, mid - amp * sin((x - pad) / wavelength * 2 * PI).toFloat()) }
            c.drawPath(path, p)
        }
        return bmp
    }

    /** ポモドーロのセット（10dp の四角、間 5dp）。終えたセットは塗り、いまのセットは枠、これからは薄い色。 */
    fun sets(total: Int, done: Int, current: Int, accent: Int, track: Int, d: Float): Bitmap {
        val n = total.coerceIn(1, 12)
        val cell = 10f * d; val gap = 5f * d
        val bmp = Bitmap.createBitmap(px(n * 10f + (n - 1) * 5f, d), px(10f, d), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = 3f * d
        for (i in 0 until n) {
            val x = i * (cell + gap)
            val rect = RectF(x, 0f, x + cell, cell)
            when {
                i == current -> {
                    p.style = Paint.Style.STROKE; p.strokeWidth = 2f * d; p.color = accent
                    c.drawRoundRect(RectF(rect).apply { inset(d, d) }, r - d, r - d, p)
                }
                i < done -> { p.style = Paint.Style.FILL; p.color = accent; c.drawRoundRect(rect, r, r, p) }
                else -> { p.style = Paint.Style.FILL; p.color = track; c.drawRoundRect(rect, r, r, p) }
            }
        }
        return bmp
    }

    /**
     * 直近5週間の轍（1行が1週間、7列）。マスは高さ 18dp・間 4dp・角 5dp。今日は丸、これからの日は点線の枠。
     * -1 はこれからの日。
     */
    fun heat(widthDp: Float, cells: List<Int>, todayIndex: Int, empty: Int, track: Int, d: Float): Bitmap {
        val gap = 4f * d; val ch = 18f * d
        val w = px(widthDp, d); val h = px(5 * 18f + 4 * 4f, d)
        val cw = (w - 6 * gap) / 7f
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val r = 5f * d
        cells.take(35).forEachIndexed { i, lv ->
            val x = (i % 7) * (cw + gap); val y = (i / 7) * (ch + gap)
            val rect = RectF(x, y, x + cw, y + ch)
            if (lv < 0) {
                p.style = Paint.Style.STROKE; p.strokeWidth = d; p.color = track
                p.pathEffect = DashPathEffect(floatArrayOf(3f * d, 2f * d), 0f)
                c.drawRoundRect(RectF(rect).apply { inset(d / 2, d / 2) }, r, r, p)
                p.pathEffect = null
            } else {
                p.style = Paint.Style.FILL
                p.color = if (lv == 0) empty else levels[lv.coerceIn(1, 4)]
                val rr = if (i == todayIndex) ch / 2 else r
                c.drawRoundRect(rect, rr, rr, p)
            }
        }
        return bmp
    }

    /** 小のクッキー形の背景。設計書と同じく、170 の箱に 半径 78・ふくらみ 6・9か所。 */
    fun cookie(sizeDp: Float, color: Int, d: Float): Bitmap {
        val s = px(sizeDp, d)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(s / 170f, s / 170f)
        c.drawPath(cookiePath(85f, 85f, 78f, 6f, 9), Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        return bmp
    }
}
