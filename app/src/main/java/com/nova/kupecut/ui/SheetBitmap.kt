package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import com.nova.kupecut.engine.EdgeLetter
import com.nova.kupecut.engine.EdgeRules
import com.nova.kupecut.engine.Nesting

/**
 * رسمة لوح التقطيع كصورة للـPDF — بنفس شكل شاشة التقطيع:
 * اللوح أفقي، مقاساته على حرفين، كل قطعة بلون نوعها ومكتوب عليها مقاسيها واسمها ورقم وحدتها،
 * وشريط الحافة خط متقطع بالحرف و«م» للمفحار.
 */
object SheetBitmap {

    fun draw(ctx: Context, sheet: Nesting.Sheet, wPx: Int = 1400, hPx: Int = 760): Bitmap {
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)

        val swap = sheet.boardH > sheet.boardW
        val bw = (if (swap) sheet.boardH else sheet.boardW).toFloat()
        val bh = (if (swap) sheet.boardW else sheet.boardH).toFloat()

        val padT = 46f
        val padR = 40f
        val padL = 26f
        val padB = 26f
        val availW = wPx - padL - padR
        val availH = hPx - padT - padB
        val sc = minOf(availW / bw, availH / bh)
        val ox = padL + (availW - bw * sc) / 2f
        val oy = padT + (availH - bh * sc) / 2f

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = Color.parseColor("#2E6F6A")
        }
        val boardLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = Color.parseColor("#8FA39F")
        }
        val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#17877D")
            pathEffect = DashPathEffect(floatArrayOf(9f, 6f), 0f)
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#132A3A")
            textAlign = Paint.Align.CENTER
        }
        val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5F7480")
            textAlign = Paint.Align.CENTER
        }
        val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E9A13B")
            textAlign = Paint.Align.CENTER
            textSize = 15f
        }

        fill.color = Color.parseColor("#F7F4EC")
        c.drawRect(ox, oy, ox + bw * sc, oy + bh * sc, fill)
        c.drawRect(ox, oy, ox + bw * sc, oy + bh * sc, boardLine)

        dim.textSize = 22f
        c.drawText(mmText(bw.toInt()), ox + bw * sc / 2f, oy - 16f, dim)
        c.save()
        c.rotate(-90f, ox + bw * sc + 26f, oy + bh * sc / 2f)
        c.drawText(mmText(bh.toInt()), ox + bw * sc + 26f, oy + bh * sc / 2f, dim)
        c.restore()

        sheet.placements.forEach { pl ->
            val px = if (swap) pl.y else pl.x
            val py = if (swap) pl.x else pl.y
            val pw = if (swap) pl.h else pl.w
            val ph = if (swap) pl.w else pl.h

            val l = ox + px * sc
            val t = oy + py * sc
            val r = l + pw * sc
            val b = t + ph * sc

            fill.color = SheetCanvas.colorOf(pl.label)
            c.drawRect(l + 1f, t + 1f, r - 1f, b - 1f, fill)
            c.drawRect(l + 1f, t + 1f, r - 1f, b - 1f, stroke)

            val code = pl.edge.trim()
            if (code.isNotEmpty()) {
                when (EdgeRules.sides("", pl.label, code)) {
                    "4" -> {
                        c.drawLine(l + 2f, t + 2f, r - 2f, t + 2f, dash)
                        c.drawLine(l + 2f, b - 2f, r - 2f, b - 2f, dash)
                        c.drawLine(l + 2f, t + 2f, l + 2f, b - 2f, dash)
                        c.drawLine(r - 2f, t + 2f, r - 2f, b - 2f, dash)
                    }
                    "3T" -> {
                        c.drawLine(l + 2f, t + 2f, r - 2f, t + 2f, dash)
                        c.drawLine(l + 2f, t + 2f, l + 2f, b - 2f, dash)
                        c.drawLine(r - 2f, t + 2f, r - 2f, b - 2f, dash)
                    }
                    "2H" -> {
                        c.drawLine(l + 2f, t + 2f, l + 2f, b - 2f, dash)
                        c.drawLine(r - 2f, t + 2f, r - 2f, b - 2f, dash)
                    }
                    "H" -> c.drawLine(r - 2f, t + 2f, r - 2f, b - 2f, dash)
                    "2W" -> {
                        c.drawLine(l + 2f, t + 2f, r - 2f, t + 2f, dash)
                        c.drawLine(l + 2f, b - 2f, r - 2f, b - 2f, dash)
                    }
                    "W" -> c.drawLine(l + 2f, t + 2f, r - 2f, t + 2f, dash)
                    "2" -> {
                        c.drawLine(l + 2f, t + 2f, r - 2f, t + 2f, dash)
                        c.drawLine(r - 2f, t + 2f, r - 2f, b - 2f, dash)
                    }
                }
                if (r - l > 60f && b - t > 40f) {
                    dim.textSize = 15f
                    c.drawText(EdgeLetter.ofCode(code), r - 14f, b - 10f, dim)
                }
                if (code.uppercase().contains("M")) {
                    c.drawText("م", l + 14f, b - 10f, mark)
                }
            }

            val cw = r - l
            val chh = b - t
            if (cw > 120f && chh > 70f) {
                text.textSize = 18f
                c.drawText(pl.label, (l + r) / 2f, (t + b) / 2f, text)
                text.textSize = 15f
                c.drawText("(وحدة ${pl.unitNo})", (l + r) / 2f, (t + b) / 2f + 22f, text)
            }
            if (cw > 90f && chh > 34f) {
                dim.textSize = 14f
                c.drawText(mmText(pl.w), (l + r) / 2f, t + 18f, dim)
                c.save()
                c.rotate(-90f, l + 14f, (t + b) / 2f)
                c.drawText(mmText(pl.h), l + 14f, (t + b) / 2f, dim)
                c.restore()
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
