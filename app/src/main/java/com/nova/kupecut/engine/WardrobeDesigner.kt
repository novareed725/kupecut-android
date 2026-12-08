package com.nova.kupecut.engine

import com.nova.kupecut.model.Part

/**
 * مصمم الدولاب المخصص — نفس منطق البروتوتايب (designer v3):
 * مقاسات ← قواطع ← فتحات ← محتوى كل فتحة، والقواطع بتقسم الفتحات بقص كامل.
 *
 * سماكة اللوح بتتاخد من الإعدادات (سمك اللوح العام) ومفيش رقم سماكة مكتوب جوه أي معادلة.
 * كل المقاسات بالسنتيمتر، والحساب زي البروتوتايب بالظبط.
 */
class WardrobeDesigner(
    /** سماكة اللوح بالسنتيمتر — من إعدادات التقطيع. */
    var thicknessCm: Double = 1.8
) {

    var width: Double = 120.0
    var height: Double = 200.0
    var depth: Double = 60.0
    /** «الجنبان كاملان» = true · «القاعدة والبرنيطة كاملتان» = false. */
    var sidesFull: Boolean = true
    var hasBack: Boolean = true
    var hasPlinth: Boolean = false
    var plinthHeight: Double = 10.0
    /** per_opening (ضلفة لكل فتحة) أو whole_facade (ضلفة واحدة على الواجهة كلها). */
    var doorMode: String = "per_opening"
    /** مجموعات ضلف على الواجهة كلها: (معرّف، عدد). */
    val doorGroups = mutableListOf<Pair<String, Int>>()
    /** قطع يدوية بتتضاف زي ما هي. */
    val manualParts = mutableListOf<Part>()

    /**
     * خامة ضلفة كل فتحة: wood / glass / mirror. عرض فقط — القطع مابتتغيّرش،
     * زي القضيب بالظبط (قرار: لحد ما يتأكد إن الموقع بيقبل الحقل).
     */
    val doorMaterials = mutableMapOf<String, String>()

    /** عدد ضلف الفتحة لو النموذج بيحددها (عرض فقط — الضلف مش عناصر ومابتطلّعش قطع). */
    val doorCounts = mutableMapOf<String, Int>()

    fun doorCountOf(openingId: String): Int = doorCounts[openingId] ?: 0

    fun doorMaterialOf(openingId: String): String = doorMaterials[openingId] ?: "wood"

    fun setDoorMaterial(openingId: String, material: String) {
        if (material == "wood") doorMaterials.remove(openingId) else doorMaterials[openingId] = material
    }

    val dividers = mutableListOf<Divider>()
    val contents = mutableListOf<Content>()

    /** القاطع: بيقسم فتحة لاتنين بقص كامل الطول. */
    data class Divider(
        val id: String,
        val openingId: String,
        val vertical: Boolean,
        val offsetCm: Double,
        /** للمحور الرأسي: right/left · للأفقي: bottom/top */
        val origin: String = if (vertical) "right" else "bottom",
        /** shelf = نفس عمق الرف · full = كامل − ٢٫٤ · cabinet = كامل + تخانة ظهر */
        val depthMode: String = "shelf"
    )

    sealed class Content {
        abstract val id: String
        abstract val openingId: String

        data class Shelves(
            override val id: String,
            override val openingId: String,
            /** equal · ratio (نسب من ارتفاع الفتحة) · custom (ارتفاعات بالسم) */
            val mode: String = "equal",
            val count: Int = 3,
            val heights: List<Double> = emptyList(),
            val ratios: List<Double> = emptyList(),
            val vertical: Boolean = false
        ) : Content()

        data class Drawers(
            override val id: String,
            override val openingId: String,
            val count: Int = 3,
            val drawerHeight: Double = 18.0,
            /** center · top · bottom · fromTop · fromBottom */
            val position: String = "center",
            val positionCm: Double = 0.0,
            val fillers: Int = 0,
            val fillerWidth: Double = 4.0
        ) : Content()

        data class Doors(
            override val id: String,
            override val openingId: String,
            val count: Int = 2
        ) : Content()

        /** سكة (rail) — بتترسم وبس، ومابتطلّعش قطع في البروتوتايب. */
        data class Rail(
            override val id: String,
            override val openingId: String,
            val count: Int = 1,
            /** مكان السكة كنسبة من ارتفاع الفتحة (من فوق)، والمسافة بين السكتين. */
            val at: Double = 0.34,
            val gap: Double = 0.44
        ) : Content()
    }

    data class Opening(val id: String, val x: Double, val y: Double, val w: Double, val h: Double)

    data class Layout(
        /** الفتحات بترتيب العرض من اليمين للشمال. */
        val openings: List<Opening>,
        /** القواطع بمكانها ومقاسها على الرسم. */
        val dividerRects: Map<String, Opening>
    )

    private val t: Double get() = thicknessCm

    /** الفتحة الجذر = داخل الجنبان والقاعدة والبرنيطة. */
    private fun rootOpening(): Opening =
        Opening("root", t, t, (width - 2 * t).coerceAtLeast(0.0), (height - 2 * t).coerceAtLeast(0.0))

    /** تقسيم فتحة بقاطع. بيرجع (قاطع، جزء أ، جزء ب) أو null لو القاطع مش جوه. */
    private fun split(p: Opening, dv: Divider): Triple<Opening, Opening, Opening>? {
        val off = dv.offsetCm
        val eps = 1e-9
        if (dv.vertical) {
            if (off < t - eps || off > p.w - 2 * t + eps) return null
            return if (dv.origin == "right") {
                val dx = p.x + p.w - off - t
                Triple(
                    Opening("div:" + dv.id, dx, p.y, t, p.h),
                    Opening(dv.id + ":a", p.x + p.w - off, p.y, off, p.h),
                    Opening(dv.id + ":b", p.x, p.y, p.w - off - t, p.h)
                )
            } else {
                val dx = p.x + off
                Triple(
                    Opening("div:" + dv.id, dx, p.y, t, p.h),
                    Opening(dv.id + ":a", p.x, p.y, off, p.h),
                    Opening(dv.id + ":b", dx + t, p.y, p.w - off - t, p.h)
                )
            }
        }
        if (off < t - eps || off > p.h - 2 * t + eps) return null
        return if (dv.origin == "bottom") {
            val dy = p.y + p.h - off - t
            Triple(
                Opening("div:" + dv.id, p.x, dy, p.w, t),
                Opening(dv.id + ":a", p.x, p.y + p.h - off, p.w, off),
                Opening(dv.id + ":b", p.x, p.y, p.w, p.h - off - t)
            )
        } else {
            val dy = p.y + off
            Triple(
                Opening("div:" + dv.id, p.x, dy, p.w, t),
                Opening(dv.id + ":a", p.x, p.y, p.w, off),
                Opening(dv.id + ":b", p.x, dy + t, p.w, p.h - off - t)
            )
        }
    }

    fun layout(): Layout {
        val order = mutableListOf<String>()
        val openings = linkedMapOf("root" to rootOpening())
        order.add("root")
        val divs = linkedMapOf<String, Opening>()
        for (dv in dividers) {
            val p = openings[dv.openingId] ?: continue
            val sp = split(p, dv) ?: continue
            divs[dv.id] = sp.first
            val at = order.indexOf(p.id)
            if (at >= 0) {
                order.removeAt(at)
                order.add(at, sp.second.id)
                order.add(at + 1, sp.third.id)
            }
            openings.remove(p.id)
            openings[sp.second.id] = sp.second
            openings[sp.third.id] = sp.third
        }
        val list = order.mapNotNull { openings[it] }
        return Layout(list, divs)
    }

    fun opening(id: String): Opening? = layout().openings.firstOrNull { it.id == id }

    /** القاطع بيقعد في أي فتحة (قبل التقسيم) — بنستخدمه للتحقق من المسافة. */
    fun parentOf(dv: Divider): Opening? {
        val openings = linkedMapOf("root" to rootOpening())
        for (d in dividers) {
            val p = openings[d.openingId] ?: continue
            if (d.id == dv.id) return p
            val sp = split(p, d) ?: continue
            openings.remove(p.id)
            openings[sp.second.id] = sp.second
            openings[sp.third.id] = sp.third
        }
        return null
    }

    /**
     * أعمدة بنسب: avail = W − 2T − (n−1)T، وكل عمود = avail × f_i،
     * وإزاحة القاطع = مجموع عرض الأعمدة اللي قبله + T لكل قاطع.
     */
    fun setColumns(fracs: List<Double>) {
        dividers.clear()
        contents.clear()
        if (fracs.size < 2) return
        val avail = width - 2 * t - (fracs.size - 1) * t
        var parent = "root"
        for (i in 0 until fracs.size - 1) {
            val id = "d" + (i + 1)
            dividers.add(
                Divider(
                    id, parent, vertical = true,
                    offsetCm = round2(avail * fracs[i]),
                    origin = "left", depthMode = "shelf"
                )
            )
            parent = "$id:b"
        }
    }

    /** نموذج جاهز من معرض النماذج الستة. */
    data class Template(
        val id: String,
        val name: String,
        val w: Double,
        val h: Double,
        val d: Double,
        val cols: List<Double>,
        /** محتوى كل عمود بالترتيب من اليمين للشمال. */
        val zones: List<List<Content>>,
        /** خامة ضلفة كل عمود (wood/glass/mirror) — عرض فقط، مش بتغيّر أي قطعة. */
        val doorMats: List<String>? = null,
        /** عدد ضلف كل عمود — معلومة على النموذج، مش عناصر في التصميم ومابتطلّعش قطع. */
        val doors: List<Int>? = null,
        /** خطوة إضافية للنموذج (قواطع داخلية مش من طبقة الأعمدة). */
        val post: ((WardrobeDesigner) -> Unit)? = null
    )

    fun applyTemplate(tpl: Template) {
        doorMaterials.clear()
        doorCounts.clear()
        width = tpl.w
        height = tpl.h
        depth = tpl.d
        setColumns(tpl.cols)
        val ids = layout().openings.map { it.id }
        val rtl = ids.reversed()
        tpl.zones.forEachIndexed { ci, zs ->
            val target = rtl.getOrNull(ci) ?: return@forEachIndexed
            zs.forEachIndexed { k, c ->
                val id = "z${ci}_$k"
                val placed = when (c) {
                    is Content.Shelves -> c.copy(id = id, openingId = target)
                    is Content.Drawers -> c.copy(id = id, openingId = target)
                    is Content.Doors -> c.copy(id = id, openingId = target)
                    is Content.Rail -> c.copy(id = id, openingId = target)
                }
                contents.add(placed)
            }
            doorMaterials[target] = tpl.doorMats?.getOrNull(ci) ?: "wood"
            tpl.doors?.getOrNull(ci)?.let { if (it > 0) doorCounts[target] = it }
        }
        tpl.post?.invoke(this)
    }

    /** فتحات متساوية: عدد القواطع المطلوب على أبعاد متساوية بالظبط. */
    fun equalSplit(n: Int) {
        dividers.clear()
        contents.clear()
        val count = n.coerceIn(2, 8)
        val off = round2((width - 2 * t - (count - 1) * t) / count)
        var parent = "root"
        for (i in 1 until count) {
            val id = "d$i"
            dividers.add(Divider(id, parent, vertical = true, offsetCm = off, origin = "left", depthMode = "shelf"))
            parent = "$id:b"
        }
    }

    /** مكان أول درج في الفتحة (نفس منطق البروتوتايب: فوق/تحت/وسط/بمسافة). */
    fun drawerTopY(op: Opening, c: Content.Drawers): Double {
        val stack = c.count * c.drawerHeight + c.fillers * c.fillerWidth
        val pc = c.positionCm
        val y0 = when (c.position) {
            "top" -> op.y
            "bottom" -> op.y + op.h - stack
            "fromTop" -> op.y + pc
            "fromBottom" -> op.y + op.h - stack - pc
            else -> op.y + (op.h - stack) / 2
        }
        return y0.coerceIn(op.y, (op.y + op.h - stack).coerceAtLeast(op.y))
    }

    /** مواضع الرفوف من أعلى الفتحة بالسنتيمتر. */
    fun shelfPositions(op: Opening, c: Content.Shelves): List<Double> {
        if (!c.vertical && c.mode == "ratio" && c.ratios.isNotEmpty()) return c.ratios.map { op.h * it }
        if (!c.vertical && c.mode == "custom" && c.heights.isNotEmpty()) return c.heights.sorted()
        val n = c.count.coerceAtLeast(1)
        val span = if (c.vertical) op.w else op.h
        val step = span / (n + 1)
        return (1..n).map { step * it }
    }

    /** أعمدة الحشوات (فيلر) في الفتحة — بتيجي من اليمين. */
    fun fillerRects(op: Opening, c: Content.Drawers): List<Opening> {
        if (c.fillers <= 0 || c.fillerWidth <= 0) return emptyList()
        val top = drawerTopY(op, c)
        return (0 until c.fillers).map { i ->
            Opening("filler-${c.id}-$i", op.x + op.w - (i + 1) * c.fillerWidth, top, c.fillerWidth, c.count * c.drawerHeight)
        }
    }

    /** قائمة القطع — نفس معادلات البروتوتايب، والسماكة من الإعدادات. */
    fun parts(): List<Part> {
        val lay = layout()
        val out = mutableListOf<Part>()
        val baseTopFull = !sidesFull
        out.add(Part("قاعدة", depth, if (baseTopFull) width else width - 2 * t, 1, "IIM"))
        out.add(Part("برنيطة", depth, if (baseTopFull) width else width - 2 * t, 1, "IIM"))
        out.add(Part("جانب أيمن", depth, if (baseTopFull) height - 2 * t else height, 1, "OM"))
        out.add(Part("جانب أيسر", depth, if (baseTopFull) height - 2 * t else height, 1, "OM"))
        val cabinetMode = dividers.any { it.depthMode == "cabinet" }
        if (hasBack) {
            if (cabinetMode) {
                // قاطع بعمق «كامل + تخانة ظهر» بيقسّم الظهر: ظهر لكل فتحة، والفتحة الأخيرة بتزيد ١٫٨
                val ops = lay.openings
                ops.forEachIndexed { i, op ->
                    val w = op.w - 0.2 + (if (i == ops.size - 1) 1.8 else 0.0)
                    out.add(Part("ظهر", w, height - 2.0, 1, "—"))
                }
            } else {
                out.add(Part("ظهر", width - 2.0, height - 2.0, 1, "—"))
            }
        }

        for (dv in dividers) {
            val p = parentOf(dv) ?: continue
            val w = when (dv.depthMode) {
                "full" -> depth - 2.4
                "cabinet" -> depth
                else -> depth - 5.0
            }
            val h = if (dv.vertical) p.h else p.w
            out.add(
                Part(
                    if (dv.vertical) "قاطع رأسي" else "قاطع أفقي",
                    w, h, 1,
                    if (dv.depthMode == "cabinet") "OM" else "I"
                )
            )
            if (dv.depthMode == "cabinet") out.add(Part("تخانة ظهر", 8.0, h, 1, "OM"))
        }

        for (c in contents) {
            val op = lay.openings.firstOrNull { it.id == c.openingId } ?: continue
            when (c) {
                is Content.Rail -> Unit
                is Content.Shelves -> {
                    val h = if (c.vertical) op.h else op.w
                    val qty = when {
                        c.mode == "ratio" -> c.ratios.size.coerceAtLeast(1)
                        c.mode == "custom" && !c.vertical -> c.heights.size.coerceAtLeast(1)
                        else -> c.count
                    }
                    out.add(Part("رف", depth - 5.0, h, qty, "I"))
                }
                is Content.Doors -> {
                    // في وضع «ضلفة واحدة على الواجهة» الموقع بيهمل عدد الضلف جوه المحتوى
                    // وبيطلع ضلفة واحدة على الفتحة الجذر بس (تحت).
                    if (doorMode != "whole_facade") {
                        val w = if (c.count == 1) op.w + 2.2 else (op.w + 1.8) / c.count - 0.5
                        out.add(Part("ضلفة", w, op.h + 2.2, c.count, "O"))
                    }
                }
                is Content.Drawers -> {
                    val fc = c.fillers
                    val fw = c.fillerWidth
                    val dh = c.drawerHeight
                    out.add(Part("عرض درج", dh - 5.0, op.w - 6.2 - fc * fw, 2 * c.count, "IM"))
                    out.add(Part("عمق درج", dh - 5.0, depth - 9.0, 2 * c.count, "IM"))
                    out.add(Part("قاع درج", depth - 11.0, op.w - 4.6 - fc * fw, c.count, "—"))
                    out.add(Part("وش درج", op.w - 0.6 - fc * fw, dh - 0.2, c.count, "O"))
                    if (fc > 0) {
                        out.add(Part("جانب درج", depth - 5.0, 2 * dh + 0.1, fc, "—"))
                        out.add(Part("حشوة", fw - 0.2, 2 * dh + 0.1, fc, "O"))
                    }
                }
            }
        }

        val root = lay.openings.firstOrNull { it.id == "root" }
        if (doorMode == "whole_facade" && root != null) {
            out.add(Part("ضلفة", root.w + 2.2, root.h + 2.2, 1, "O"))
        }
        for (g in doorGroups) {
            val n = g.second.coerceAtLeast(1)
            if (root != null) out.add(Part("ضلفة", (root.w + 1.8) / n - 0.5, root.h + 2.2, n, "O"))
        }
        out.addAll(manualParts)

        if (hasPlinth) {
            out.add(Part("وزرة أمامية/خلفية", plinthHeight - 0.2, width - 0.2, 2, "O"))
            out.add(Part("وزرة جانبية", plinthHeight - 0.2, depth - 10.0, 3, "O"))
        }
        return out
    }

    /** تحقق غير مانع — نفس تحذيرات البروتوتايب. */
    fun warnings(): List<String> {
        val lay = layout()
        val out = mutableListOf<String>()
        for (dv in dividers) {
            val p = parentOf(dv) ?: run {
                out.add("القاطع ${dv.id} مربوط بفتحة اتقسمت — امسحه.")
                null
            } ?: continue
            val lim = if (dv.vertical) p.w else p.h
            if (dv.offsetCm < t - 1e-9 || dv.offsetCm > lim - 2 * t + 1e-9) {
                out.add(
                    "القاطع ${dv.id}: المسافة لازم بين ${num(t)} و${num(lim - 2 * t)} سم " +
                        "(الحالية ${num(dv.offsetCm)}) — الفتحة تفضل ${num(lim - dv.offsetCm - t)} سم."
                )
            }
        }
        for (c in contents) {
            val op = lay.openings.firstOrNull { it.id == c.openingId } ?: run {
                out.add("محتوى على فتحة اتقسمت — امسحه.")
                null
            } ?: continue
            if (c is Content.Drawers) {
                if (c.count * c.drawerHeight > op.h + 1e-9) {
                    out.add(
                        "أدراج: ${c.count} × ${num(c.drawerHeight)} = ${num(c.count * c.drawerHeight)} سم " +
                            "> ارتفاع الفتحة ${num(op.h)} سم."
                    )
                }
                if ((c.position == "fromTop" || c.position == "fromBottom") &&
                    c.positionCm + c.count * c.drawerHeight > op.h + 1e-9
                ) {
                    out.add(
                        "مكان الأدراج: المسافة ${num(c.positionCm)} + ارتفاع الأدراج " +
                            "${num(c.count * c.drawerHeight)} = ${num(c.positionCm + c.count * c.drawerHeight)} سم " +
                            "> ارتفاع الفتحة ${num(op.h)} سم."
                    )
                }
                if (c.count > 20) out.add("عدد الأدراج أكبر من ٢٠.")
            }
            if (c is Content.Rail) continue
            if (c is Content.Shelves) {
                if (c.mode == "custom" && c.heights.any { it > op.h - t }) out.add("فيه رف على ارتفاع أكبر من ارتفاع الفتحة.")
                if (c.count > 30) out.add("عدد الرفوف أكبر من ٣٠.")
            }
        }
        return out
    }

    fun totalPieces(): Int = parts().sumOf { it.qty }

    companion object {
        /**
         * معرض النماذج المصرية — بيانات قابلة للتبديل، مش مثبتة في المحرك.
         * كل الأرقام من مصادر مصرية (§٢٩ في المواصفة). الارتفاع ٢٢٠ والعمق ٦٠
         * ما عدا الجرار (٦٥) والدريسنج (٢٤٠).
         */
        fun templates(): List<Template> = listOf(
            Template(
                "t1", "١٢٠ · دولاب ضيق", 120.0, 220.0, 60.0, listOf(0.55, 0.45),
                listOf(
                    listOf(Content.Shelves("a", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("b", "", 1, at = 0.34)),
                    listOf(Content.Shelves("c", "", mode = "ratio", ratios = listOf(0.31, 0.46, 0.61)), Content.Drawers("d", "", count = 2, drawerHeight = 20.0, position = "bottom"))
                )
            ),
            Template(
                "t2", "١٨٠ · ٤ ضلف مفصلي", 180.0, 220.0, 60.0, listOf(0.5, 0.25, 0.25),
                listOf(
                    listOf(Content.Shelves("a", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("b", "", 1, at = 0.34)),
                    listOf(Content.Shelves("c", "", mode = "ratio", ratios = listOf(0.31, 0.46, 0.61, 0.76)), Content.Drawers("d", "", count = 2, drawerHeight = 20.0, position = "bottom")),
                    listOf(Content.Shelves("e", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("f", "", 2, at = 0.34, gap = 0.44), Content.Drawers("g", "", count = 1, drawerHeight = 20.0, position = "bottom"))
                )
            ),
            Template(
                "t3", "٢٠٠ · ٤ ضلف", 200.0, 220.0, 60.0, listOf(0.45, 0.3, 0.25),
                listOf(
                    listOf(Content.Shelves("a", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("b", "", 2, at = 0.34, gap = 0.44)),
                    listOf(Content.Shelves("c", "", mode = "ratio", ratios = listOf(0.31, 0.46, 0.61)), Content.Drawers("d", "", count = 2, drawerHeight = 20.0, position = "bottom")),
                    listOf(Content.Shelves("e", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("f", "", 1, at = 0.34))
                )
            ),
            Template(
                "t4", "٢٤٠ · جرار ٣ ضلف", 240.0, 220.0, 65.0, listOf(0.375, 0.208, 0.417),
                listOf(
                    listOf(Content.Shelves("a", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("b", "", 1, at = 0.34), Content.Drawers("c", "", count = 2, drawerHeight = 20.0, position = "bottom")),
                    listOf(Content.Shelves("d", "", mode = "ratio", ratios = listOf(0.31, 0.46, 0.61, 0.76))),
                    listOf(Content.Shelves("e", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("f", "", 2, at = 0.34, gap = 0.44), Content.Drawers("g", "", count = 1, drawerHeight = 20.0, position = "bottom"))
                )
            ),
            Template(
                "t5", "٣٠٠ · ٣ وحدات", 300.0, 220.0, 60.0, listOf(1.0 / 3, 1.0 / 3, 1.0 / 3),
                listOf(
                    listOf(Content.Shelves("a", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("b", "", 2, at = 0.34, gap = 0.44), Content.Drawers("c", "", count = 2, drawerHeight = 22.0, position = "bottom")),
                    listOf(Content.Shelves("d", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("e", "", 1, at = 0.34)),
                    listOf(Content.Shelves("f", "", mode = "ratio", ratios = listOf(0.31, 0.46, 0.61, 0.76)), Content.Drawers("g", "", count = 2, drawerHeight = 22.0, position = "bottom"))
                )
            ),
            Template(
                "t6", "دريسنج ٢٢٠", 220.0, 240.0, 60.0, listOf(0.34, 0.33, 0.33),
                listOf(
                    listOf(Content.Shelves("a", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("b", "", 1, at = 0.34), Content.Drawers("c", "", count = 2, drawerHeight = 20.0, position = "bottom")),
                    listOf(Content.Shelves("d", "", mode = "ratio", ratios = listOf(0.31, 0.46, 0.61, 0.76))),
                    listOf(Content.Shelves("e", "", mode = "ratio", ratios = listOf(0.31)), Content.Rail("f", "", 2, at = 0.34, gap = 0.44))
                )
            ),
            Template(
                "t7", "٦ ضلف · زجاج في النص", 300.0, 220.0, 60.0,
                listOf(0.3245, 0.3511, 0.3245),
                listOf(
                    // الجناب: القواطع الداخلية بتتضاف في post (قاطع أفقي ثم رأسي)
                    emptyList(),
                    listOf(
                        Content.Shelves("a", "", mode = "ratio", ratios = listOf(0.31)),
                        Content.Rail("b", "", 1, at = 0.34),
                        Content.Drawers("c", "", count = 2, drawerHeight = 20.0, position = "bottom")
                    ),
                    emptyList()
                ),
                doorMats = listOf("wood", "glass", "wood"),
                doors = listOf(2, 2, 2),
                post = { wd ->
                    // كل جنب: صندوق تخزين فوق (قاطع أفقي عند ٠٫٣١)، وقاطع رأسي على ٣٦ سم
                    // من الطرف الخارجي بيعمل عمود رفوف ضيق (٤ رفوف) وجزء واسع للسكة.
                    val ids = wd.layout().openings.map { it.id }
                    val right = ids.firstOrNull()
                    val left = ids.lastOrNull()
                    if (right != null && left != null && right != left) {
                        wd.dividers.add(
                            Divider("h1", right, vertical = false, offsetCm = 0.31 * wd.height, origin = "top", depthMode = "shelf")
                        )
                        wd.dividers.add(
                            Divider("v1", "h1:b", vertical = true, offsetCm = 36.0, origin = "right", depthMode = "shelf")
                        )
                        wd.contents.add(Content.Shelves("s1", "v1:a", mode = "equal", count = 4))
                        wd.contents.add(Content.Rail("r1", "v1:b", 1, at = 0.34))

                        wd.dividers.add(
                            Divider("h2", left, vertical = false, offsetCm = 0.31 * wd.height, origin = "top", depthMode = "shelf")
                        )
                        wd.dividers.add(
                            Divider("v2", "h2:b", vertical = true, offsetCm = 36.0, origin = "left", depthMode = "shelf")
                        )
                        wd.contents.add(Content.Shelves("s2", "v2:a", mode = "equal", count = 4))
                        wd.contents.add(Content.Rail("r2", "v2:b", 1, at = 0.34))
                    }
                }
            )
        )
    }

    private fun round2(v: Double): Double = Math.round(v * 100.0) / 100.0

    private fun num(v: Double): String {
        val r = Math.round(v * 10.0) / 10.0
        return if (r == Math.floor(r) && Math.abs(r) < 1e15) r.toLong().toString() else r.toString()
    }
}
