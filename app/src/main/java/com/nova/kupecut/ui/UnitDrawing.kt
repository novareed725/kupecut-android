package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/**
 * رسمة 2D بسيطة للوحدة: منظر أمامي بالمقاسات.
 * نفس الرسمة بتستخدم على الشاشة وفي الـPDF، ومش بتغيّر أي حساب.
 */
object UnitDrawing {

    // على الشاشة (غامق): خطوط تركواز فاتح على كارت غامق — وفي الـPDF (فاتح): خطوط غامقة على ورقة بيضا.
    private const val BRAND = 0xFF0E4C55.toInt()
    private const val ACCENT = 0xFFDFF3EE.toInt()
    private const val INK_SOFT = 0xFF6B7C82.toInt()
    private const val LINE = 0xFFCBD9D7.toInt()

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
        val fixed = u.fixedPart.toFloat()

        val stroke = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(2f, w * 0.006f)
            color = if (dark) D_BRAND else BRAND
        }
        val fill = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
            color = if (dark) D_ACCENT else ACCENT
        }
        val thin = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.4f, w * 0.004f)
            color = if (dark) D_LINE else LINE
        }
        val text = Paint().apply {
            isAntiAlias = true
            color = if (dark) D_INK_SOFT else INK_SOFT
            textSize = maxOf(11f, w * 0.045f)
            typeface = Typeface.DEFAULT
            textAlign = Paint.Align.CENTER
        }

        val labelGap = h * 0.09f
        val left = w * 0.16f
        val right = w * 0.94f
        val top = h * 0.06f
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
        c.drawRect(box, stroke)

        // الأدراج: شرايط أفقية فوق
        if (UnitTypes.hasDrawers(u.type) && u.drawerCount > 0) {
            val bandH = dh / u.drawerCount
            for (i in 1 until u.drawerCount) {
                val y = box.top + bandH * i
                c.drawLine(box.left, y, box.right, y, thin)
            }
            for (i in 0 until u.drawerCount) {
                val y = box.top + bandH * (i + 0.5f)
                val hw = dw * 0.12f
                c.drawLine(cx - hw, y, cx + hw, y, stroke)
            }
        }

        // الضلف: قواطع رأسية + مقابض
        if (UnitTypes.hasDoors(u.type) && u.doorCount > 0) {
            val doorW = dw / u.doorCount
            for (i in 1 until u.doorCount) {
                val x = box.left + doorW * i
                c.drawLine(x, box.top, x, box.bottom, thin)
            }
            for (i in 0 until u.doorCount) {
                val x = box.left + doorW * (i + 0.5f)
                val hy = dh * 0.10f
                c.drawLine(x - dw * 0.03f, box.top + dh * 0.5f - hy, x + dw * 0.03f, box.top + dh * 0.5f - hy, stroke)
            }
        }

        // الرفوف: خطوط أفقية داخل الوحدة
        if (UnitTypes.hasShelves(u.type) && u.shelfCount > 0 && !UnitTypes.hasDrawers(u.type)) {
            val usable = dh * 0.86f
            for (i in 1..u.shelfCount) {
                val y = box.top + dh * 0.07f + usable * i / (u.shelfCount + 1)
                c.drawLine(box.left, y, box.right, y, thin)
            }
        }

        // الجزء الثابت: مستطيل صغير في النص
        if (UnitTypes.hasFixedPart(u.type) && u.fixedPart > 0) {
            val fh = (fixed * scale).coerceAtMost(dh * 0.5f)
            val fr = RectF(box.left, box.bottom - fh, box.right, box.bottom)
            c.drawRect(fr, thin)
        }

        // المقاسات: العرض تحت، الارتفاع على الشمال
        c.drawText("${fmt(u.width)} سم", cx, box.bottom + labelGap * 0.85f, text)
        c.save()
        c.rotate(-90f, box.left - w * 0.07f, cy)
        c.drawText("${fmt(u.height)} سم", box.left - w * 0.07f, cy + text.textSize * 0.35f, text)
        c.restore()
    }
}
