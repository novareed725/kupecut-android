package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * مجسّم الوحدة ثلاثي الأبعاد: صندوق بيتلف بالإصبع.
 * سحب أفقي = دوران حوالين المحور الرأسي، سحب رأسي = ميل، وضغطة مزدوجة ترجّع الزاوية.
 * الرسم كله بـ Canvas عادي (مفيش مكتبات زيادة)، فالدوران خفيف على الأجهزة الضعيفة.
 */
class UnitView3D(ctx: Context) : View(ctx) {

    private var w = 100.0
    private var h = 80.0
    private var d = 60.0
    private var doors = 0
    private var drawers = 0
    private var shelves = 0

    private var yaw = -34.0
    private var pitch = 14.0

    private val dens = resources.displayMetrics.density

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * dens
        color = Color.parseColor("#0F2A44")
    }
    private val inner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.1f * dens
        color = Color.parseColor("#5F7480")
    }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#5F7480")
        textSize = 10f * dens
        textAlign = Paint.Align.CENTER
    }
    private val path = Path()

    /** أربع نقط في الفراغ (x, y, z) بالسنتيمتر، ولون الوش. */
    private class Quad(val pts: FloatArray, val color: Int, val outline: Boolean)

    private val quads = ArrayList<Quad>(48)

    fun setUnit(u: UnitSpec) {
        w = u.width.coerceAtLeast(1.0)
        h = u.height.coerceAtLeast(1.0)
        d = u.depth.coerceAtLeast(1.0)
        doors = if (UnitTypes.hasDoors(u.type)) u.doorCount else 0
        drawers = if (UnitTypes.hasDrawers(u.type)) u.drawerCount else 0
        shelves = if (UnitTypes.hasShelves(u.type)) u.shelfCount else 0
        built = false
        invalidate()
    }

    fun reset() {
        yaw = -34.0
        pitch = 14.0
        invalidate()
    }

    private var lastX = 0f
    private var lastY = 0f
    private var dragging = false

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = e.x
                lastY = e.y
                dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.x - lastX
                val dy = e.y - lastY
                if (Math.abs(dx) + Math.abs(dy) > 2f * dens) dragging = true
                yaw += dx * 0.45
                pitch = (pitch - dy * 0.30).coerceIn(-65.0, 65.0)
                lastX = e.x
                lastY = e.y
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!dragging) performClick()
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    override fun performClick(): Boolean {
        reset()
        return super.performClick()
    }

    // ===== بناء الصندوق =====

    private fun box(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, color: Int) {
        // الوش الأمامي (z1) · الخلفي (z0) · اليمين (x1) · الشمال (x0) · العلوي (y1) · السفلي (y0)
        quads.add(quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, color))
        quads.add(quad(x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, shade(color, 0.90f)))
        quads.add(quad(x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, shade(color, 0.95f)))
        quads.add(quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, shade(color, 0.88f)))
        quads.add(quad(x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, shade(color, 1.06f)))
        quads.add(quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, shade(color, 0.84f)))
    }

    private fun quad(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float,
        dx: Float, dy: Float, dz: Float,
        color: Int,
        outline: Boolean = true
    ): Quad = Quad(floatArrayOf(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz), color, outline)

    private fun shade(color: Int, k: Float): Int {
        val r = min(255, (Color.red(color) * k).toInt())
        val g = min(255, (Color.green(color) * k).toInt())
        val b = min(255, (Color.blue(color) * k).toInt())
        return Color.rgb(r, g, b)
    }

    /** يبني الوحدة: صندوق بجوانبه، ووش بأبوابه أو أدراجه، وأرفف لو كانت مفتوحة. */
    private fun build() {
        quads.clear()
        val hw = (w / 2).toFloat()
        val hh = (h / 2).toFloat()
        val hd = (d / 2).toFloat()
        val front = Color.parseColor("#E9F3F2")
        val gap = 0.35f

        box(-hw, -hh, -hd, hw, hh, hd, front)

        val open = doors <= 0 && drawers <= 0
        if (open) {
            // مفتوحة: بنشوف الجوه — أرفف بسماكة ١٫٨ سم على كامل العرض
            val th = 0.9f
            val span = if (shelves > 0) shelves else 0
            for (i in 1..span) {
                val y = -hh + h * i / (span + 1.0)
                quads.add(
                    quad(
                        -hw + 0.6f, (y - th).toFloat(), -hd + 0.6f,
                        hw - 0.6f, (y - th).toFloat(), -hd + 0.6f,
                        hw - 0.6f, (y + th).toFloat(), -hd + 0.6f,
                        -hw + 0.6f, (y + th).toFloat(), -hd + 0.6f,
                        shade(front, 1.10f)
                    )
                )
                quads.add(
                    quad(
                        -hw + 0.6f, (y - th).toFloat(), hd - 0.6f,
                        hw - 0.6f, (y - th).toFloat(), hd - 0.6f,
                        hw - 0.6f, (y + th).toFloat(), hd - 0.6f,
                        -hw + 0.6f, (y + th).toFloat(), hd - 0.6f,
                        shade(front, 1.04f)
                    )
                )
            }
            return
        }

        // وش الوحدة: أدراج فوق بعض لو النوع فيه أدراج، وإلا ضلف جنب بعض
        val z = hd + 0.25f
        if (drawers > 0) {
            val each = h / drawers
            for (i in 0 until drawers) {
                val yTop = (hh - each * i).toFloat()
                val yBot = (hh - each * (i + 1)).toFloat()
                quads.add(
                    quad(
                        -hw + gap, yBot + gap, z, hw - gap, yBot + gap, z,
                        hw - gap, yTop - gap, z, -hw + gap, yTop - gap, z,
                        Color.parseColor("#E3EFEC")
                    )
                )
                // مقبض الدرج: خط عريض في النص
                val hy = ((yTop + yBot) / 2)
                quads.add(
                    quad(
                        -hw * 0.35f, (hy - 0.5).toFloat(), z + 0.1f,
                        hw * 0.35f, (hy - 0.5).toFloat(), z + 0.1f,
                        hw * 0.35f, (hy + 0.5).toFloat(), z + 0.1f,
                        -hw * 0.35f, (hy + 0.5).toFloat(), z + 0.1f,
                        Color.parseColor("#3EB4AA")
                    )
                )
            }
        } else {
            val each = w / doors
            for (i in 0 until doors) {
                val xLeft = (-hw + each * i).toFloat()
                val xRight = (-hw + each * (i + 1)).toFloat()
                quads.add(
                    quad(
                        xLeft + gap, -hh + gap, z, xRight - gap, -hh + gap, z,
                        xRight - gap, hh - gap, z, xLeft + gap, hh - gap, z,
                        Color.parseColor("#E3EFEC")
                    )
                )
            }
        }
    }

    // ===== الرسم =====

    // مساحات الرسم بتكبر مع عدد الأوجه (مش ثابتة على ٣ أوجه)
    private var sx = FloatArray(0)
    private var sy = FloatArray(0)
    private var depth = FloatArray(0)

    /** الوحدة اتبنت مرة واحدة؛ السحب بيعيد الرسم بس مش البناء. */
    private var built = false

    override fun onDraw(canvas: Canvas) {
        if (width == 0 || height == 0) return
        if (!built) {
            build()
            built = true
        }
        val quadCount = quads.size
        if (quadCount == 0) return
        if (sx.size < quadCount * 4) {
            sx = FloatArray(quadCount * 4)
            sy = FloatArray(quadCount * 4)
            depth = FloatArray(quadCount * 4)
        }

        val ay = Math.toRadians(yaw)
        val ax = Math.toRadians(pitch)
        val cy = cos(ay).toFloat()
        val syy = sin(ay).toFloat()
        val cx = cos(ax).toFloat()
        val sxx = sin(ax).toFloat()

        val maxDim = max(w, max(h, d)).toFloat()
        val cam = maxDim * 3.2f
        val pad = 14f * dens

        // ١) تدوير + إسقاط، وبعدين حدود الرسمة عشان نعرف المقياس
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        val order = ArrayList<Int>(quads.size)
        val meanZ = FloatArray(quads.size)

        quads.forEachIndexed { qi, q ->
            var mz = 0f
            for (i in 0 until 4) {
                val x = q.pts[i * 3]
                val y = q.pts[i * 3 + 1]
                val z = q.pts[i * 3 + 2]
                val x1 = x * cy + z * syy
                val z1 = -x * syy + z * cy
                val y2 = y * cx - z1 * sxx
                val z2 = y * sxx + z1 * cx
                val f = cam / (cam - z2).coerceAtLeast(cam * 0.35f)
                val px = x1 * f
                val py = -y2 * f
                sx[qi * 4 + i] = px
                sy[qi * 4 + i] = py
                depth[qi * 4 + i] = z2
                mz += z2
                if (px < minX) minX = px
                if (px > maxX) maxX = px
                if (py < minY) minY = py
                if (py > maxY) maxY = py
            }
            meanZ[qi] = mz / 4f
            order.add(qi)
        }
        if (order.isEmpty()) return

        val bw = (maxX - minX).coerceAtLeast(1f)
        val bh = (maxY - minY).coerceAtLeast(1f)
        val scale = min((width - pad * 2) / bw, (height - pad * 2) / bh)
        val offX = width / 2f - (minX + maxX) / 2f * scale
        val offY = height / 2f - (minY + maxY) / 2f * scale

        // ٢) من الأبعد للأقرب
        order.sortBy { meanZ[it] }

        for (qi in order) {
            val q = quads[qi]
            path.reset()
            for (i in 0 until 4) {
                val px = sx[qi * 4 + i] * scale + offX
                val py = sy[qi * 4 + i] * scale + offY
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            fill.color = q.color
            canvas.drawPath(path, fill)
            if (q.outline) canvas.drawPath(path, edge)
        }

        // ٣) سطر توضيحي صغير تحت الرسمة
        canvas.drawText(
            "${num(w)} × ${num(h)} × ${num(d)} سم",
            width / 2f,
            height - 3f * dens,
            label
        )
    }

    private fun num(v: Double): String {
        val r = Math.round(v * 10.0) / 10.0
        return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
    }
}
