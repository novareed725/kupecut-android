package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import com.nova.kupecut.R
import com.nova.kupecut.engine.EdgeLetter
import com.nova.kupecut.engine.EdgeRules
import com.nova.kupecut.engine.Nesting
import androidx.core.content.ContextCompat

/**
 * رسمة لوح التقطيع زي شاشة الموقع: اللوح أفقي، مقاساته على حرفين، وكل قطعة بلون نوعها،
 * وعليها مقاسيها واسمها ورقم وحدتها، وشريط الحافة خط متقطع بالحرف، و«م» للمفحار.
 * الرسم عرض بس — مفيش أي حساب هنا.
 */
class SheetCanvas(ctx: Context) : View(ctx) {

    private var sheet: Nesting.Sheet? = null

    private val dens = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * dens
    }
    private val dash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f * dens
        pathEffect = DashPathEffect(floatArrayOf(4f * dens, 3f * dens), 0f)
    }
    private val boardLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f * dens
        color = Color.parseColor("#8FA39F")
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.ink)
        textAlign = Paint.Align.CENTER
    }
    private val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.ink_soft)
        textAlign = Paint.Align.CENTER
    }
    private val edgeText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.brand_light)
        textAlign = Paint.Align.CENTER
        textSize = 8.5f * dens
    }
    private val markText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E9A13B")
        textAlign = Paint.Align.CENTER
        textSize = 9.5f * dens
    }

    fun setSheet(s: Nesting.Sheet) {
        sheet = s
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val s = sheet ?: return
        if (width <= 0 || height <= 0) return

        // اللوح بيتعرض أفقي دايمًا: الضلع الأطول على المحور الأفقي
        val swap = s.boardH > s.boardW
        val bw = (if (swap) s.boardH else s.boardW).toFloat()
        val bh = (if (swap) s.boardW else s.boardH).toFloat()

        val padL = 26f * dens
        val padR = 26f * dens
        val padT = 24f * dens
        val padB = 10f * dens
        val availW = width - padL - padR
        val availH = height - padT - padB
        val sc = minOf(availW / bw, availH / bh)
        val ox = padL + (availW - bw * sc) / 2f
        val oy = padT + (availH - bh * sc) / 2f

        // جسم اللوح (المساحة اللي هتضيع = خلفية اللوح)
        fill.color = Color.parseColor("#F7F4EC")
        canvas.drawRect(ox, oy, ox + bw * sc, oy + bh * sc, fill)
        canvas.drawRect(ox, oy, ox + bw * sc, oy + bh * sc, boardLine)

        // مقاسات اللوح على الحرفين
        dim.textSize = 10f * dens
        canvas.drawText(mmText(bw.toInt()), ox + bw * sc / 2f, oy - 8f * dens, dim)
        canvas.save()
        canvas.rotate(-90f, ox + bw * sc + 14f * dens, oy + bh * sc / 2f)
        canvas.drawText(mmText(bh.toInt()), ox + bw * sc + 14f * dens, oy + bh * sc / 2f, dim)
        canvas.restore()

        s.placements.forEach { pl ->
            val px = if (swap) pl.y else pl.x
            val py = if (swap) pl.x else pl.y
            val pw = if (swap) pl.h else pl.w
            val ph = if (swap) pl.w else pl.h

            val l = ox + px * sc
            val t = oy + py * sc
            val r = l + pw * sc
            val b = t + ph * sc

            fill.color = colorOf(pl.label)
            canvas.drawRect(l + 0.5f, t + 0.5f, r - 0.5f, b - 0.5f, fill)
            stroke.color = Color.parseColor("#2E6F6A")
            canvas.drawRect(l + 0.5f, t + 0.5f, r - 0.5f, b - 0.5f, stroke)

            // شريط الحافة: خط متقطع على الأجناب اللي عليها شريط
            drawEdges(canvas, pl, l, t, r, b, swap)

            val wCm = mmText(pl.w)
            val hCm = mmText(pl.h)

            // الاسم ورقم الوحدة في النص، والمقاسات على ضلعين
            val cw = r - l
            val ch = b - t
            if (cw > 54f * dens && ch > 30f * dens) {
                text.textSize = 9.5f * dens
                canvas.drawText(pl.label, (l + r) / 2f, (t + b) / 2f, text)
                text.textSize = 8.5f * dens
                canvas.drawText("(وحدة ${pl.unitNo})", (l + r) / 2f, (t + b) / 2f + 11f * dens, text)
            }
            if (cw > 44f * dens && ch > 18f * dens) {
                dim.textSize = 8.5f * dens
                canvas.drawText(wCm, (l + r) / 2f, t + 10f * dens, dim)
                canvas.save()
                canvas.rotate(-90f, l + 9f * dens, (t + b) / 2f)
                canvas.drawText(hCm, l + 9f * dens, (t + b) / 2f, dim)
                canvas.restore()
            }
        }
    }

    /** الأجناب اللي عليها شريط حسب كود القطعة، والحرف بيتكتب على أول جنب، و«م» لو فيه مفحار. */
    private fun drawEdges(
        canvas: Canvas,
        pl: Nesting.Placement,
        l: Float,
        t: Float,
        r: Float,
        b: Float,
        swap: Boolean
    ) {
        val code = pl.edge.trim()
        if (code.isEmpty()) return
        val sides = EdgeRules.sides("", pl.label, code) ?: return
        if (sides == "0") return
        dash.color = ContextCompat.getColor(context, R.color.brand)

        val top = sides == "4" || sides == "3T" || sides == "2W" || sides == "W" || sides == "2"
        val bottom = sides == "4" || sides == "2W"
        val left = sides == "4" || sides == "3T" || sides == "2H" || sides == "2"
        val right = sides == "4" || sides == "3T" || sides == "2H" || sides == "H" || sides == "2"

        if (top) canvas.drawLine(l + 1f, t + 1f, r - 1f, t + 1f, dash)
        if (bottom) canvas.drawLine(l + 1f, b - 1f, r - 1f, b - 1f, dash)
        if (left) canvas.drawLine(l + 1f, t + 1f, l + 1f, b - 1f, dash)
        if (right) canvas.drawLine(r - 1f, t + 1f, r - 1f, b - 1f, dash)

        val letter = EdgeLetter.ofCode(code)
        if (r - l > 26f * dens && b - t > 22f * dens) {
            edgeText.textSize = 8.5f * dens
            canvas.drawText(letter, r - 7f * dens, b - 5f * dens, edgeText)
        }
        // مفحار: حرف «م» بلون عنبري على جنب من القطعة
        if (code.uppercase().contains("M")) {
            markText.textSize = 9.5f * dens
            canvas.drawText("م", l + 7f * dens, b - 5f * dens, markText)
        }
    }

    companion object {

        /** ألوان القطع حسب نوعها — نفس تقسيم الموقع: قاعدة · رف · أدراج · مرايا · ضلف · ظهر. */
        fun colorOf(label: String): Int = when {
            label.contains("قاعدة") || label.contains("برنيطة") || label.contains("قاعده") ->
                Color.parseColor("#D9E4EE")
            label.contains("رف") -> Color.parseColor("#FBE4CB")
            label.contains("درج") || label.contains("قاع") -> Color.parseColor("#F8D8DE")
            label.contains("مراي") -> Color.parseColor("#D8EBD9")
            label.contains("ضلف") || label.contains("باب") -> Color.parseColor("#E6E1F2")
            label.contains("ظهر") -> Color.parseColor("#EAE4D8")
            label.contains("جانب") -> Color.parseColor("#DCEBE9")
            label.contains("قاطع") || label.contains("فاصل") || label.contains("فيلر") ->
                Color.parseColor("#F0E4D2")
            else -> Color.parseColor("#E9F3F2")
        }

        /** اسم العائلة لعرضها في مفتاح الألوان. */
        fun familyOf(label: String): String = when {
            label.contains("قاعدة") || label.contains("برنيطة") || label.contains("قاعده") -> "قاعدة"
            label.contains("رف") -> "رف"
            label.contains("درج") || label.contains("قاع") -> "أدراج"
            label.contains("مراي") -> "مرايا"
            label.contains("ضلف") || label.contains("باب") -> "ضلف"
            label.contains("ظهر") -> "ظهر"
            label.contains("جانب") -> "جوانب"
            label.contains("قاطع") || label.contains("فاصل") || label.contains("فيلر") -> "قواطع"
            else -> "قطع"
        }

        /** مفتاح الألوان للقطع اللي على اللوح، من غير تكرار. */
        fun legend(sheet: Nesting.Sheet): List<Pair<String, Int>> {
            val out = linkedMapOf<String, Int>()
            sheet.placements.forEach { pl ->
                val f = familyOf(pl.label)
                if (!out.containsKey(f)) out[f] = colorOf(pl.label)
            }
            return out.toList()
        }
    }

    private fun mmText(mm: Int): String {
        val v = mm / 10.0
        val r = Math.round(v * 10.0) / 10.0
        return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
    }

    /** مستطيل اللوح كـRectF — للاختبارات البصرية. */
    fun boardRect(): RectF = RectF(0f, 0f, width.toFloat(), height.toFloat())
}
