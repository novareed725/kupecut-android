package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/**
 * رسمة 2D للوحدة: منظر أمامي بالمقاسات.
 * الإطار الخارجي، الضلف بقواطعها ومقابضها، الرفوف بخط متقطع بعددها، الأدراج بشرايطها،
 * والجزء الثابت. نفس الرسمة بتستخدم على الشاشة وفي الـPDF، ومش بتغيّر أي حساب.
 */
object UnitDrawing {

    // على الشاشة (غامق): خطوط تركواز فاتح على كارت غامق — وفي الـPDF (فاتح): خطوط غامقة على ورقة بيضا.
    private const val BRAND = 0xFF0E4C55.toInt()
    private const val ACCENT = 0xFFDFF3EE.toInt()
    private const val INK_SOFT = 0xFF6B7C82.toInt()
    private const val LINE = 0xFF8FA6A3.toInt()

    private const val D_BRAND = 0xFF48C7BD.toInt()
    private const val D_ACCENT = 0xFF1E2A3D.toInt()
    private const val D_INK_SOFT = 0xFF7F8EA3.toInt()
    private const val D_LINE = 0xFF3EB4AA.toInt()
    private const val D_BG = 0xFF161F2E.toInt()

    fun bitmap(
        ctx: Context,
        u: UnitSpec,
        settings: AppSettings,
        widthPx: Int,
        heightPx: Int,
        dark: Boolean = false
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(if (dark) D_BG else Color.WHITE)
        draw(c, u, settings, widthPx.toFloat(), heightPx.toFloat(), dark)
        return bmp
    }

    fun draw(c: Canvas, u: UnitSpec, settings: AppSettings, w: Float, h: Float, dark: Boolean = false) {
        if (u.width <= 0 || u.height <= 0) return
        val uw = u.width.toFloat()
        val uh = u.height.toFloat()
        val brand = if (dark) D_BRAND else BRAND
        val fillColor = if (dark) D_ACCENT else ACCENT
        val softColor = if (dark) D_INK_SOFT else INK_SOFT
        val lineColor = if (dark) D_LINE else LINE

        val frame = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(2.5f, w * 0.007f)
            color = brand
        }
        val fill = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL; color = fillColor }
        val thin = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.6f, w * 0.0045f)
            color = lineColor
        }
        val dashed = Paint(thin).apply {
            pathEffect = DashPathEffect(floatArrayOf(maxOf(7f, w * 0.02f), maxOf(5f, w * 0.014f)), 0f)
        }
        val handle = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(3f, w * 0.009f)
            color = brand
            strokeCap = Paint.Cap.ROUND
        }
        val dim = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.2f, w * 0.0035f)
            color = softColor
        }
        val text = Paint().apply {
            isAntiAlias = true
            color = softColor
            textSize = maxOf(12f, w * 0.042f)
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        val labelGap = h * 0.13f
        val sideGap = w * 0.17f
        val left = sideGap
        val right = w * 0.96f
        val top = h * 0.05f
        val bottom = h - labelGap

        // نسبة الوحدة الحقيقية: العرض × الارتفاع
        val boxW = right - left
        val boxH = bottom - top
        val scale = minOf(boxW / uw, boxH / uh)
        val dw = uw * scale
        val dh = uh * scale
        val cx = (left + right) / 2f
        val cy = (top + bottom) / 2f
        val box = RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f)

        c.drawRect(box, fill)
        c.drawRect(box, frame)

        // الأدراج: شرايط أفقية بعددها + مقبض في نص كل درج
        if (UnitTypes.hasDrawers(u.type) && u.drawerCount > 0) {
            val bandH = dh / u.drawerCount
            for (i in 1 until u.drawerCount) {
                val y = box.top + bandH * i
                c.drawLine(box.left, y, box.right, y, frame)
            }
            for (i in 0 until u.drawerCount) {
                val y = box.top + bandH * (i + 0.5f)
                val hw = dw * 0.10f
                c.drawLine(cx - hw, y, cx + hw, y, handle)
            }
        }

        // الرفوف: خط متقطع بعددها جوه الوحدة
        if (UnitTypes.hasShelves(u.type) && u.shelfCount > 0 && !UnitTypes.hasDrawers(u.type)) {
            val usable = dh * 0.84f
            for (i in 1..u.shelfCount) {
                val y = box.top + dh * 0.08f + usable * i / (u.shelfCount + 1)
                c.drawLine(box.left + dw * 0.02f, y, box.right - dw * 0.02f, y, dashed)
            }
        }

        // الضلف: قاطع رأسي بين كل ضلفتين + مقبض على حرف كل ضلفة
        if (UnitTypes.hasDoors(u.type) && u.doorCount > 0) {
            val doorW = dw / u.doorCount
            for (i in 1 until u.doorCount) {
                val x = box.left + doorW * i
                c.drawLine(x, box.top, x, box.bottom, frame)
            }
            for (i in 0 until u.doorCount) {
                val xCenter = box.left + doorW * (i + 0.5f)
                val hw = doorW * 0.22f
                // المقبض على ناحية القاطع، في نص ارتفاع الضلفة
                val xHandle = if (i == 0) xCenter + doorW * 0.28f else xCenter - doorW * 0.28f
                val y = box.top + dh * 0.5f
                c.drawLine(xHandle - hw / 2f, y, xHandle + hw / 2f, y, handle)
            }
        }

        // الجزء الثابت: مستطيل في نص الوحدة (زي الموقع: جزء ثابت في النص)
        if (UnitTypes.hasFixedPart(u.type) && u.fixedPart > 0) {
            val fh = (u.fixedPart.toFloat() * scale).coerceAtMost(dh * 0.5f)
            val fr = RectF(box.left, box.bottom - fh, box.right, box.bottom)
            c.drawRect(fr, thin)
        }

        // سهم العرض تحت الوحدة + سهم الارتفاع على الشمال
        val arrowY = box.bottom + labelGap * 0.42f
        arrow(c, box.left, arrowY, box.right, arrowY, dim)
        c.drawText("${fmt(u.width)} سم", cx, arrowY + text.textSize * 1.05f, text)

        val arrowX = box.left - sideGap * 0.45f
        arrow(c, arrowX, box.top, arrowX, box.bottom, dim)
        c.save()
        c.rotate(-90f, arrowX - text.textSize * 0.9f, cy)
        c.drawText("${fmt(u.height)} سم", arrowX - text.textSize * 0.9f, cy + text.textSize * 0.35f, text)
        c.restore()
    }

    /** سهم بأطرافه — للعرض والارتفاع. */
    private fun arrow(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, p: Paint) {
        c.drawLine(x1, y1, x2, y2, p)
        val a = p.strokeWidth * 4f
        if (y1 == y2) {
            c.drawLine(x1, y1, x1 + a, y1 - a * 0.6f, p)
            c.drawLine(x1, y1, x1 + a, y1 + a * 0.6f, p)
            c.drawLine(x2, y2, x2 - a, y2 - a * 0.6f, p)
            c.drawLine(x2, y2, x2 - a, y2 + a * 0.6f, p)
        } else {
            c.drawLine(x1, y1, x1 - a * 0.6f, y1 + a, p)
            c.drawLine(x1, y1, x1 + a * 0.6f, y1 + a, p)
            c.drawLine(x2, y2, x2 - a * 0.6f, y2 - a, p)
            c.drawLine(x2, y2, x2 + a * 0.6f, y2 - a, p)
        }
    }
}
