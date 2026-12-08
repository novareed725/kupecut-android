package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.nova.kupecut.R
import com.nova.kupecut.engine.Nesting
import androidx.core.content.ContextCompat

/** رسمة لوح التقطيع كصورة للـPDF: حدود اللوح، والقطع بمقاساتها وأسمائها. */
object SheetBitmap {

    fun draw(ctx: Context, sheet: Nesting.Sheet, wPx: Int = 1400, hPx: Int = 900): Bitmap {
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)

        val pad = 24f
        val bw = sheet.boardW.toFloat()
        val bh = sheet.boardH.toFloat()
        val sc = minOf((wPx - pad * 2) / bw, (hPx - pad * 2) / bh)
        val ox = (wPx - bw * sc) / 2f
        val oy = (hPx - bh * sc) / 2f

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val t = Paint(Paint.ANTI_ALIAS_FLAG)

        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#F6F1E8")
        c.drawRect(ox, oy, ox + bw * sc, oy + bh * sc, p)

        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = Color.parseColor("#B9AE9B")
        c.drawRect(ox, oy, ox + bw * sc, oy + bh * sc, p)

        t.color = ContextCompat.getColor(ctx, R.color.ink)
        t.textAlign = Paint.Align.CENTER

        sheet.placements.forEach { pl ->
            val l = ox + pl.x * sc
            val tp = oy + pl.y * sc
            val r = l + pl.w * sc
            val b = tp + pl.h * sc

            p.style = Paint.Style.FILL
            p.color = Color.parseColor(if (pl.rotated) "#D7EFEA" else "#E9F6F3")
            c.drawRect(l + 2f, tp + 2f, r - 2f, b - 2f, p)

            p.style = Paint.Style.STROKE
            p.strokeWidth = 2f
            p.color = ContextCompat.getColor(ctx, R.color.brand)
            c.drawRect(l + 2f, tp + 2f, r - 2f, b - 2f, p)

            val rw = r - l
            val rh = b - tp
            if (rw > 90f && rh > 34f) {
                t.textSize = minOf(rw / 9f, 20f).coerceAtLeast(12f)
                c.drawText(pl.label, (l + r) / 2f, (tp + b) / 2f, t)
                if (rh > 62f) {
                    t.textSize = t.textSize * 0.78f
                    val wCm = mmText(pl.w)
                    val hCm = mmText(pl.h)
                    c.drawText("$wCm × $hCm", (l + r) / 2f, (tp + b) / 2f + t.textSize * 1.4f, t)
                }
            }
        }
        return bmp
    }

    private fun mmText(mm: Int): String {
        val v = mm / 10.0
        val r = Math.round(v * 10.0) / 10.0
        return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
    }
}
