package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import com.nova.kupecut.engine.WardrobeDesigner
import kotlin.math.abs
import kotlin.math.min

/**
 * رسم الدولاب المخصص — نفس منطق رسم البروتوتايب (designer v3) على Canvas:
 * شبكة ١٠ سم · شريحة عمق · ألواح بسماكة T · فتحات ومحتواها · قواطع · أبعاد.
 * الألوان من هوية التطبيق (#3EB4AA / #0F2A44)، والشريط عنبري.
 */
class DesignerView(context: Context) : View(context) {

    var designer: WardrobeDesigner = WardrobeDesigner()
    var selected: String = "root"
    var onSelect: ((String) -> Unit)? = null

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private var zoom = 1f
    private var panX = 0f
    private var panY = 0f
    private var lastX = 0f
    private var lastY = 0f
    private var dragMoved = false

    private val colBrand = Color.parseColor("#3EB4AA")
    private val colBrandSoft = Color.parseColor("#E8F5F3")
    private val colNavy = Color.parseColor("#0F2A44")
    private val colWood = Color.parseColor("#E9DFD0")
    private val colWoodLine = Color.parseColor("#BDA98D")
    private val colBand = Color.parseColor("#E8A33D")
    private val colLine = Color.parseColor("#D8E0E9")
    private val colInk = Color.parseColor("#16222E")
    private val colSoft = Color.parseColor("#6C7C8D")
    private val colFace = Color.parseColor("#FBFDFD")
    private val colDrawer = Color.parseColor("#E4572E")
    private val colGrid = Color.parseColor("#EDF2F7")

    private val dens: Float get() = resources.displayMetrics.density

    init {
        setBackgroundColor(Color.WHITE)
        tp.textSize = 10f * dens
        tp.typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    fun refresh() {
        invalidate()
    }

    fun resetView() {
        zoom = 1f
        panX = 0f
        panY = 0f
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d = designer
        val w = d.width
        val h = d.height
        if (w <= 0.0 || h <= 0.0) return
        val padL = 40f * dens
        val padT = 22f * dens
        val padR = 34f * dens
        val padB = 46f * dens
        val availW = width - padL - padR
        val availH = height - padT - padB
        if (availW <= 0f || availH <= 0f) return
        val sc = min(availW / w.toFloat(), availH / h.toFloat()) * zoom
        val ox = padL + (availW - w.toFloat() * sc) / 2f + panX
        val oy = padT + (availH - h.toFloat() * sc) / 2f + panY
        val t = d.thicknessCm
        val th = maxOf(2f, (t * sc).toFloat())

        fun X(v: Double): Float = ox + v.toFloat() * sc
        fun Y(v: Double): Float = oy + v.toFloat() * sc
        fun L(v: Double): Float = v.toFloat() * sc

        // شبكة ١٠ سم
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1f
        p.color = colGrid
        var gx = 10.0
        while (gx < w) {
            canvas.drawLine(X(gx), Y(0.0), X(gx), Y(h), p)
            gx += 10.0
        }
        var gy = 10.0
        while (gy < h) {
            canvas.drawLine(X(0.0), Y(gy), X(w), Y(gy), p)
            gy += 10.0
        }

        // شريحة العمق (إحساس ثلاثي الأبعاد)
        val dd = maxOf(16f * dens, min(L(d.depth) * 0.45f, 90f * dens))
        val ddy = -dd * 0.55f
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#F4EEE4")
        val topSlab = android.graphics.Path().apply {
            moveTo(X(0.0), Y(0.0)); lineTo(X(w), Y(0.0))
            lineTo(X(w) + dd, Y(0.0) + ddy); lineTo(X(0.0) + dd, Y(0.0) + ddy); close()
        }
        canvas.drawPath(topSlab, p)
        p.color = Color.parseColor("#E3D9C8")
        val sideSlab = android.graphics.Path().apply {
            moveTo(X(w), Y(0.0)); lineTo(X(w) + dd, Y(0.0) + ddy)
            lineTo(X(w) + dd, Y(h) + ddy); lineTo(X(w), Y(h)); close()
        }
        canvas.drawPath(sideSlab, p)

        // الظهر
        if (d.hasBack) {
            p.color = Color.parseColor("#F7F5F0")
            canvas.drawRect(X(0.0), Y(0.0), X(w), Y(h), p)
        }
        p.color = Color.WHITE
        canvas.drawRect(X(0.0), Y(0.0), X(w), Y(h), p)

        // الجنبان والقاعدة والبرنيطة
        p.style = Paint.Style.FILL
        p.color = colWood
        canvas.drawRect(X(0.0), Y(0.0), X(0.0) + th, Y(h), p)
        canvas.drawRect(X(w) - th, Y(0.0), X(w), Y(h), p)
        canvas.drawRect(X(0.0), Y(0.0), X(w), Y(0.0) + th, p)
        canvas.drawRect(X(0.0), Y(h) - th, X(w), Y(h), p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1f
        p.color = colWoodLine
        canvas.drawRect(X(0.0), Y(0.0), X(w), Y(h), p)

        // الوزرة
        if (d.hasPlinth) {
            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#EFE7DC")
            canvas.drawRect(X(0.0), Y(h), X(w), Y(h) + L(d.plinthHeight), p)
        }

        val lay = d.layout()

        // محتوى الفتحات
        for (op in lay.openings) {
            val isSel = op.id == selected
            p.style = Paint.Style.FILL
            p.color = if (isSel) colBrandSoft else colFace
            canvas.drawRect(X(op.x), Y(op.y), X(op.x + op.w), Y(op.y + op.h), p)

            canvas.save()
            canvas.clipRect(X(op.x), Y(op.y), X(op.x + op.w), Y(op.y + op.h))
            for (c in d.contents.filter { it.openingId == op.id }) {
                when (c) {
                    is WardrobeDesigner.Content.Shelves -> {
                        for (pos in d.shelfPositions(op, c)) {
                            if (c.vertical) {
                                val x = X(op.x + pos)
                                p.style = Paint.Style.FILL
                                p.color = colWood
                                canvas.drawRect(x - th / 2f, Y(op.y), x + th / 2f, Y(op.y + op.h), p)
                            } else {
                                val y = Y(op.y + pos)
                                p.style = Paint.Style.FILL
                                p.color = colWood
                                canvas.drawRect(X(op.x), y - th / 2f, X(op.x + op.w), y + th / 2f, p)
                                p.color = colBand
                                canvas.drawRect(X(op.x), y + th / 2f - 1.6f * dens, X(op.x + op.w), y + th / 2f, p)
                                if (L(op.w) > 46f * dens) {
                                    tp.color = colSoft
                                    tp.textSize = 9f * dens
                                    canvas.drawText(one(pos), X(op.x) + 4f * dens, y - 3f * dens, tp)
                                }
                            }
                        }
                    }
                    is WardrobeDesigner.Content.Drawers -> {
                        val top = d.drawerTopY(op, c)
                        p.style = Paint.Style.STROKE
                        p.strokeWidth = 1.4f * dens
                        for (i in 0 until c.count) {
                            val y = Y(top + i * c.drawerHeight)
                            val r = RectF(X(op.x) + 1.2f, y + 1.2f, X(op.x + op.w) - 1.2f, y + L(c.drawerHeight) - 1.2f)
                            p.color = colDrawer
                            canvas.drawRoundRect(r, 2f, 2f, p)
                            p.style = Paint.Style.FILL
                            p.color = Color.WHITE
                            canvas.drawRoundRect(RectF(r.left + 1.6f, r.top + 1.6f, r.right - 1.6f, r.bottom - 1.6f), 2f, 2f, p)
                            p.color = Color.parseColor("#98A7B6")
                            val hw = min(r.width() * 0.4f, 44f * dens)
                            canvas.drawRect(r.centerX() - hw / 2f, r.top + r.height() * 0.32f, r.centerX() + hw / 2f, r.top + r.height() * 0.32f + 2.6f * dens, p)
                            p.style = Paint.Style.STROKE
                            p.strokeWidth = 1.4f * dens
                            p.color = colDrawer
                        }
                        for (f in d.fillerRects(op, c)) {
                            p.style = Paint.Style.FILL
                            p.color = Color.parseColor("#FBEEDD")
                            canvas.drawRect(X(f.x), Y(f.y), X(f.x + f.w), Y(f.y + f.h), p)
                        }
                    }
                    is WardrobeDesigner.Content.Doors -> {
                        val mat = d.doorMaterialOf(op.id)
                        val doorFill = when (mat) {
                            "glass" -> "#D9EEF6"
                            "mirror" -> "#E3E7EE"
                            else -> "#E4F4F1"
                        }
                        val step = op.w / c.count
                        for (k in 0 until c.count) {
                            val left = op.x + step * k
                            p.style = Paint.Style.FILL
                            p.color = Color.parseColor(doorFill)
                            canvas.drawRect(X(left) + 1f, Y(op.y) + 1f, X(left + step) - 1f, Y(op.y + op.h) - 1f, p)
                            p.style = Paint.Style.STROKE
                            p.strokeWidth = 1.4f * dens
                            p.color = colBrand
                            canvas.drawRect(X(left) + 1f, Y(op.y) + 1f, X(left + step) - 1f, Y(op.y + op.h) - 1f, p)
                            if (mat != "wood") {
                                // إطار داخلي: الضلفة الزجاج/المراية بتترسم مزدوجة
                                val ins = 4f * dens
                                p.strokeWidth = 1f * dens
                                canvas.drawRect(
                                    X(left) + 1f + ins, Y(op.y) + 1f + ins,
                                    X(left + step) - 1f - ins, Y(op.y + op.h) - 1f - ins, p
                                )
                            }
                            // سهم اتجاه الفتح
                            val hingeRight = k % 2 == 1
                            val hx = if (hingeRight) X(left + step) - 1f else X(left) + 1f
                            val hy = Y(op.y + op.h * 0.5)
                            val dir = if (hingeRight) -1f else 1f
                            val rr = min(L(step) * 0.5f, L(op.h) * 0.22f)
                            p.style = Paint.Style.FILL
                            p.color = colBrand
                            canvas.drawCircle(hx, hy, 2.4f * dens, p)
                            p.style = Paint.Style.STROKE
                            p.strokeWidth = 1.2f * dens
                            canvas.drawLine(hx, hy, hx + dir * rr, hy, p)
                            canvas.drawCircle(hx + dir * rr, hy, 2f * dens, p)
                        }
                    }
                    is WardrobeDesigner.Content.Rail -> {
                        p.style = Paint.Style.FILL
                        p.color = Color.parseColor("#DCE3EA")
                        val rh = 2.6f * dens
                        canvas.drawRect(X(op.x), Y(op.y + op.h * 0.14) - rh, X(op.x + op.w), Y(op.y + op.h * 0.14), p)
                    }
                }
            }

            // ضلف النموذج: معلومة على النموذج (عدد + خامة)، بتترسم شريط رفيع فوق الفتحة
            // عشان التقسيم الداخلي يفضل باين — زي السبيك §٣١.
            val dc = d.doorCountOf(op.id)
            if (dc > 0) {
                val fill = when (d.doorMaterialOf(op.id)) {
                    "glass" -> "#BFE3F2"
                    "mirror" -> "#CDD5E0"
                    else -> "#B9DED8"
                }
                val band = 5f * dens
                val stepW = L(op.w) / dc
                for (k in 0 until dc) {
                    val lx = X(op.x) + stepW * k
                    p.style = Paint.Style.FILL
                    p.color = Color.parseColor(fill)
                    canvas.drawRect(lx + 1f, Y(op.y) + 1f, lx + stepW - 1f, Y(op.y) + 1f + band, p)
                }
            }
            canvas.restore()

            // إطار الفتحة + مقاسها
            p.style = Paint.Style.STROKE
            p.strokeWidth = if (isSel) 2.2f * dens else 1f
            p.color = if (isSel) colBrand else colLine
            canvas.drawRect(X(op.x), Y(op.y), X(op.x + op.w), Y(op.y + op.h), p)

            if (L(op.w) > 44f * dens) {
                tp.color = colInk
                tp.textSize = 9.5f * dens
                val label = one(op.w) + "×" + one(op.h)
                canvas.drawText(label, X(op.x) + 4f * dens, Y(op.y) + 12f * dens, tp)
            }
            // سلسلة العرض تحت الدولاب
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1f
            p.color = Color.parseColor("#9FB0C0")
            val yb = Y(h) + 16f * dens
            canvas.drawLine(X(op.x), yb, X(op.x + op.w), yb, p)
            canvas.drawLine(X(op.x), yb - 3f * dens, X(op.x), yb + 3f * dens, p)
            canvas.drawLine(X(op.x + op.w), yb - 3f * dens, X(op.x + op.w), yb + 3f * dens, p)
            tp.color = colSoft
            tp.textSize = 9f * dens
            canvas.drawText(one(op.w), X(op.x + op.w / 2) - 10f * dens, yb + 11f * dens, tp)
        }

        // القواطع
        p.style = Paint.Style.FILL
        for (r in lay.dividerRects.values) {
            p.color = colWood
            canvas.drawRect(X(r.x), Y(r.y), X(r.x + r.w), Y(r.y + r.h), p)
            p.color = colBand
            canvas.drawRect(X(r.x), Y(r.y), X(r.x) + 2f * dens, Y(r.y + r.h), p)
        }

        // الأبعاد الكلية
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1.2f * dens
        p.color = Color.parseColor("#5F7488")
        val yt = Y(h) + (if (d.hasPlinth) L(d.plinthHeight) else 0f) + 34f * dens
        canvas.drawLine(X(0.0), yt, X(w), yt, p)
        canvas.drawLine(X(0.0), yt - 4f * dens, X(0.0), yt + 4f * dens, p)
        canvas.drawLine(X(w), yt - 4f * dens, X(w), yt + 4f * dens, p)
        tp.color = colNavy
        tp.textSize = 10f * dens
        canvas.drawText("العرض " + one(w) + " سم", X(w / 2) - 26f * dens, yt + 13f * dens, tp)
        tp.color = colSoft
        tp.textSize = 9.5f * dens
        canvas.drawText("العمق " + one(d.depth) + " سم", X(w) + dd / 2f - 22f * dens, Y(0.0) + ddy - 6f * dens, tp)
        canvas.drawText("الارتفاع " + one(h) + " سم", 4f * dens, Y(h / 2), tp)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                dragMoved = false
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastX
                val dy = event.y - lastY
                if (abs(dx) > 4f * dens || abs(dy) > 4f * dens) dragMoved = true
                panX += dx
                panY += dy
                lastX = event.x
                lastY = event.y
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                if (!dragMoved) {
                    val hit = openingAt(event.x, event.y)
                    if (hit != null) {
                        selected = hit
                        onSelect?.invoke(hit)
                        invalidate()
                    }
                }
            }
        }
        return true
    }

    /** الفتحة اللي تحت الإصبع — بنستخدم نفس حسابات الرسم. */
    private fun openingAt(px: Float, py: Float): String? {
        val d = designer
        val w = d.width
        val h = d.height
        val padL = 40f * dens
        val padT = 22f * dens
        val padR = 34f * dens
        val padB = 46f * dens
        val availW = width - padL - padR
        val availH = height - padT - padB
        if (availW <= 0f || availH <= 0f) return null
        val sc = min(availW / w.toFloat(), availH / h.toFloat()) * zoom
        val ox = padL + (availW - w.toFloat() * sc) / 2f + panX
        val oy = padT + (availH - h.toFloat() * sc) / 2f + panY
        for (op in d.layout().openings) {
            val x0 = ox + op.x.toFloat() * sc
            val y0 = oy + op.y.toFloat() * sc
            val x1 = ox + (op.x + op.w).toFloat() * sc
            val y1 = oy + (op.y + op.h).toFloat() * sc
            if (px >= x0 && px <= x1 && py >= y0 && py <= y1) return op.id
        }
        return null
    }

    private fun one(v: Double): String {
        val r = Math.round(v * 10.0) / 10.0
        return if (r == Math.floor(r) && Math.abs(r) < 1e15) r.toLong().toString() else r.toString()
    }
}
