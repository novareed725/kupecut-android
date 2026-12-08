package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import com.nova.kupecut.R
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/**
 * رسمة الوحدة: منظور 3D بسيط (وش أمامي + سطح + جنب) بالمقاسات.
 * الوش الأمامي فيه الضلف بقواطعها ومقابضها، الرفوف بخط متقطع، الأدراج بشرايطها، والجزء الثابت.
 * الرسمة توضيحية بس — مش بتغيّر أي حساب، ونفسها بتستخدم على الشاشة وفي الـPDF.
 */
object UnitDrawing {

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
        c.drawColor(col(ctx, dark, "drawing_bg"))
        draw(c, u, settings, widthPx.toFloat(), heightPx.toFloat(), dark, ctx)
        return bmp
    }

    private fun col(ctx: Context, dark: Boolean, name: String): Int {
        val id = ctx.resources.getIdentifier(name + if (dark) "" else "_light", "color", ctx.packageName)
        return if (id != 0) ContextCompat.getColor(ctx, id) else 0xFF000000.toInt()
    }

    fun draw(
        c: Canvas,
        u: UnitSpec,
        settings: AppSettings,
        w: Float,
        h: Float,
        dark: Boolean = false,
        ctx: Context? = null
    ) {
        if (u.width <= 0 || u.height <= 0) return
        val uw = u.width.toFloat()
        val uh = u.height.toFloat()
        val ud = u.depth.toFloat().coerceAtLeast(0f)

        val cEdge = if (ctx != null) col(ctx, dark, "drawing_edge") else if (dark) 0xFF48C7BD.toInt() else 0xFF0E4C55.toInt()
        val cInner = if (ctx != null) col(ctx, dark, "drawing_inner") else cEdge
        val cText = if (ctx != null) col(ctx, dark, "drawing_text") else 0xFF7F8EA3.toInt()
        val cFront = if (ctx != null) col(ctx, dark, "drawing_front") else if (dark) 0xFF1E2A3D.toInt() else 0xFFDFF3EE.toInt()
        val cTop = if (ctx != null) col(ctx, dark, "drawing_top") else if (dark) 0xFF26344A.toInt() else 0xFFEEF2F7.toInt()
        val cSide = if (ctx != null) col(ctx, dark, "drawing_side") else if (dark) 0xFF18222F.toInt() else 0xFFCFE3DF.toInt()

        val edge = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(2.2f, w * 0.006f)
            color = cEdge
        }
        val inner = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.4f, w * 0.004f)
            color = cInner
        }
        val dashed = Paint(inner).apply {
            pathEffect = DashPathEffect(floatArrayOf(maxOf(7f, w * 0.02f), maxOf(5f, w * 0.014f)), 0f)
        }
        val handle = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(3f, w * 0.009f)
            color = cEdge
            strokeCap = Paint.Cap.ROUND
        }
        val fillFront = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL; color = cFront }
        val fillTop = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL; color = cTop }
        val fillSide = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL; color = cSide }
        val dim = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.2f, w * 0.0035f)
            color = cText
        }
        val text = Paint().apply {
            isAntiAlias = true
            color = cText
            textSize = maxOf(12f, w * 0.042f)
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        // مساحة الرسمة بعد ما نحجز مكان المقاسات
        val labelGap = h * 0.13f
        val sideGap = w * 0.15f
        val areaLeft = sideGap
        val areaRight = w * 0.97f
        val areaTop = h * 0.06f
        // نسيب مساحة تحت لحرف العرض ونصه — من غيرها النص بيتقص في الـPDF
        val areaBottom = h - labelGap - text.textSize * 1.1f

        // عمق المنظور: نسبة من العمق الحقيقي، محدودة عشان الرسمة ما تتشوهش
        val depthRatio = if (uw > 0f) (ud / uw).coerceIn(0.35f, 1.1f) else 0.5f
        val scaleW = (areaRight - areaLeft) / (uw * (1f + 0.42f * depthRatio))
        val scaleH = (areaBottom - areaTop) / (uh * (1f + 0.21f * depthRatio))
        val scale = minOf(scaleW, scaleH)

        val dw = uw * scale
        val dh = uh * scale
        val dx = dw * 0.42f * depthRatio
        val dy = dx * 0.5f

        val totalW = dw + dx
        val totalH = dh + dy
        val cx = (areaLeft + areaRight) / 2f
        val cy = (areaTop + areaBottom) / 2f
        val frontLeft = cx - totalW / 2f
        val frontTop = cy - totalH / 2f + dy
        val front = RectF(frontLeft, frontTop, frontLeft + dw, frontTop + dh)

        // السطح (فوق) والجنب
        val topPath = Path().apply {
            moveTo(front.left, front.top)
            lineTo(front.left + dx, front.top - dy)
            lineTo(front.right + dx, front.top - dy)
            lineTo(front.right, front.top)
            close()
        }
        val sidePath = Path().apply {
            moveTo(front.right, front.top)
            lineTo(front.right + dx, front.top - dy)
            lineTo(front.right + dx, front.bottom - dy)
            lineTo(front.right, front.bottom)
            close()
        }
        c.drawPath(topPath, fillTop)
        c.drawPath(sidePath, fillSide)
        c.drawRect(front, fillFront)

        // الأدراج: شرايط أفقية بعددها + مقبض في نص كل درج
        if (UnitTypes.hasDrawers(u.type) && u.drawerCount > 0) {
            val bandH = dh / u.drawerCount
            for (i in 1 until u.drawerCount) {
                val y = front.top + bandH * i
                c.drawLine(front.left, y, front.right, y, edge)
            }
            for (i in 0 until u.drawerCount) {
                val y = front.top + bandH * (i + 0.5f)
                val hw = dw * 0.10f
                c.drawLine(cx - hw, y, cx + hw, y, handle)
            }
        }

        // الرفوف: خط متقطع بعددها
        if (UnitTypes.hasShelves(u.type) && u.shelfCount > 0 && !UnitTypes.hasDrawers(u.type)) {
            val usable = dh * 0.84f
            for (i in 1..u.shelfCount) {
                val y = front.top + dh * 0.08f + usable * i / (u.shelfCount + 1)
                c.drawLine(front.left + dw * 0.02f, y, front.right - dw * 0.02f, y, dashed)
            }
        }

        // الضلف: قاطع رأسي + مقبض على حرف كل ضلفة
        if (UnitTypes.hasDoors(u.type) && u.doorCount > 0) {
            val doorW = dw / u.doorCount
            for (i in 1 until u.doorCount) {
                val x = front.left + doorW * i
                c.drawLine(x, front.top, x, front.bottom, edge)
            }
            for (i in 0 until u.doorCount) {
                val xCenter = front.left + doorW * (i + 0.5f)
                val hw = doorW * 0.22f
                val xHandle = if (i == 0) xCenter + doorW * 0.28f else xCenter - doorW * 0.28f
                val y = front.top + dh * 0.5f
                c.drawLine(xHandle - hw / 2f, y, xHandle + hw / 2f, y, handle)
            }
        }

        // الحوض: بيتزبط بين المرايات العلوية — رسم بس، ومش بيدخل في حساب القطع
        if (UnitTypes.isSink(u.type) || u.hasSink) {
            val sw = dw * 0.72f
            val sh = (dh * 0.20f).coerceAtMost(dh * 0.35f)
            val sink = RectF(
                front.left + (dw - sw) / 2f,
                front.top + dh * 0.06f,
                front.left + (dw + sw) / 2f,
                front.top + dh * 0.06f + sh
            )
            c.drawRoundRect(sink, sh * 0.25f, sh * 0.25f, inner)
            c.drawCircle(sink.right - sw * 0.16f, sink.centerY(), sh * 0.07f, inner)
        }

        // الجزء الثابت
        if (UnitTypes.hasFixedPart(u.type) && u.fixedPart > 0) {
            val fh = (u.fixedPart.toFloat() * scale).coerceAtMost(dh * 0.5f)
            c.drawRect(RectF(front.left, front.bottom - fh, front.right, front.bottom), inner)
        }

        // الحدود الخارجية
        c.drawRect(front, edge)
        c.drawPath(topPath, edge)
        c.drawPath(sidePath, edge)

        // المقاسات: العرض تحت، الارتفاع على الشمال، والعمق على حرف السطح
        val arrowY = front.bottom + labelGap * 0.42f
        arrow(c, front.left, arrowY, front.right, arrowY, dim)
        c.drawText("${fmt(u.width)} سم", (front.left + front.right) / 2f, arrowY + text.textSize * 1.05f, text)

        val arrowX = front.left - sideGap * 0.45f
        arrow(c, arrowX, front.top, arrowX, front.bottom, dim)
        c.save()
        c.rotate(-90f, arrowX - text.textSize * 0.9f, (front.top + front.bottom) / 2f)
        c.drawText("${fmt(u.height)} سم", arrowX - text.textSize * 0.9f, (front.top + front.bottom) / 2f + text.textSize * 0.35f, text)
        c.restore()

        if (ud > 0f) {
            // العمق: جوه وش السطح نفسه — فوقه بيتقصّ من حد الرسمة ويركب على الحرف
            val depthText = Paint(text).apply { textAlign = Paint.Align.CENTER }
            c.drawText(
                "${fmt(u.depth)} سم",
                (front.left + front.right) / 2f + dx / 2f,
                front.top - dy / 2f + text.textSize * 0.36f,
                depthText
            )
        }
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
