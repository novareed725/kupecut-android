package com.nova.kupecut.engine

import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec

/**
 * عائلة الوحدات الأرضية الجديدة (§٩): قاطع ٣ ضلف · ٣ تربو · الأدراج المركّبة.
 * كل صف مأخوذ حرفيًا من جدول النوع في الوثيقة.
 */
object GroundFamily {

    /** قاطوع: D − ٢٫٥ (§٩). */
    private const val PARTITION_DEPTH = 2.5
    private const val DIVIDER_SHELF_W = 2.7
    /** ارتفاع جانب الدرج الصغير (ثابت مقاس في الوثيقة). */
    private const val SMALL_DRAWER_SIDE_H = 12.0
    /** ارتفاع وش الدرج الصغير: ١٦٫١. */
    private const val SMALL_DRAWER_FRONT_H = 16.1
    /** ارتفاع جانب الدرج الكبير الواحد: H − ٤٦. */
    private const val LARGE_SIDE_H_SINGLE = 46.0
    /** ارتفاع جانب درجين كبار: H − ٥٣. */
    private const val LARGE_SIDE_H_DOUBLE = 53.0
    /** وش الدرج الكبير الواحد: H − ٤٤. */
    private const val LARGE_FRONT_SINGLE = 44.0
    /** وش الدرج الكبير لما يكون اتنين: H/2 − ١٤. */
    private const val LARGE_FRONT_DOUBLE = 14.0
    /** طول جانب الدرج «م جانبية»: W − ٩٫٨. */
    private const val SIDE_LENGTH_CLEARANCE = 9.8
    /** طول جانب الدرج «م سفلية»: W − ٨٫٤. */
    private const val BOX_LENGTH_CLEARANCE = 8.4
    /** عمق الدرج: D − ٨ (نفس ثابت §٨.٥). */
    private const val DRAWER_DEPTH_CLEARANCE = 8.0
    /** عرض قاع الدرج «م جانبية»: W − ٨٫٢ = W − ٢×ct − ٢٫٦ − ظـ. */
    private const val BOTTOM_SIDE = 8.2
    /** عرض قاع الدرج «م سفلية»: W − ٦٫٤ = W − ٤٫٤ − ظـ. */
    private const val BOTTOM_BOX = 6.4
    /** عمق قاع الدرج: D − ١٠ = D − ٨ − ظـ. */
    private const val BOTTOM_DEPTH = 10.0
    /** §٢٢.٣: طول التاندوم ناقص ٧٫١، وظهره ووشه ٢٠ ثابتين، والضلفة H/dc − ٤. */
    private const val TANDEM_LEN_CLEARANCE = 7.1
    private const val TANDEM_BACK_H = 20.0
    private const val TANDEM_FACE_H = 20.0
    private const val TANDEM_FACE_W = 0.4
    private const val TANDEM_DOOR_DROP = 4.0
    /** §٢٢.٤: جانب الدرج fh − ٤، والوش fh − ٣٫٧، والقاع (W + ١٫٦ − خصم المجرى). */
    private const val CUSTOM_SIDE_DROP = 4.0
    private const val CUSTOM_FACE_DROP = 3.7
    /** §١٧.٤: عارضة عمق الدرج ٤٠ وقاعه ٣٨ ووشه H − الفرن − ٦. */
    private const val OVEN_STRIP_DEPTH = 40.0
    private const val OVEN_BOTTOM_DEPTH = 38.0
    private const val OVEN_FACE_DROP = 6.0
    /** §١٦: ارتفاع جانب الدرج = dh − ٥، وارتفاع وشه = dh − ٣٫٧، وضلفته = H − dh − ٤٫٣. */
    private const val DRAWER_SIDE_DROP = 5.0
    private const val DRAWER_FACE_DROP = 3.7
    private const val GROUND_DOOR_DROP = 4.3

    fun parts(u: UnitSpec, c: ExtendedCtx): List<Part> = when (u.type) {
        "drawers_bottom_rail" -> drawersBottomRail(u, c)
        "ground_drawer_side_doors" -> drawerWithDoors(u, c, side = true)
        "ground_drawer_bottom_doors" -> drawerWithDoors(u, c, side = false)
        "tandem_drawers" -> tandemDrawers(u, c)
        "custom_drawers" -> customDrawers(u, c)
        "drawer_built_in_oven" -> builtInOven(u, c, side = true)
        "drawer_bottom_rail_built_in_oven" -> builtInOven(u, c, side = false)
        "ground_three_door_divider" -> threeDoorDivider(u, c)
        "three_turbo" -> threeTurbo(u, c)
        "one_small_16_two_large_side" -> smallLarge(u, c, side = true, twoLarge = true)
        "one_small_16_two_large_bottom" -> smallLarge(u, c, side = false, twoLarge = true)
        "two_small_20_one_large_side" -> smallLarge(u, c, side = true, twoLarge = false)
        "two_small_20_one_large_bottom" -> smallLarge(u, c, side = false, twoLarge = false)
        else -> emptyList()
    }

    /** ادراج م سفلية — معادلاتها البارامترية كاملة في §٨.٥. */
    private fun drawersBottomRail(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.drawerCount
        val dh = u.drawerHeight
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("مراية أمامية", c.mw, w - c.t2, 1, c.frontMirrorCode)
        out += c.p("مراية خلفية", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) {
            // §٨.٥: م سفلية = dh × (W − ٨٫٤) من غير ct، والقاع (W − ٤٫٤) × (D − ٨ − ظـ)
            out += c.p("عرض الدرج", dh, w - BOX_LENGTH_CLEARANCE, 2 * n, c.drawerWidthCode)
            out += c.p("عمق الدرج", dh, d - DRAWER_DEPTH_CLEARANCE, 2 * n, c.drawerDepthCode)
            out += c.p("قاع درج", w - 6.4, d - DRAWER_DEPTH_CLEARANCE - c.bd, n, "", c.thin)
            out += c.p("وش الدرج", w - c.dwd, h / n - c.lowerHandle - 0.5, n, c.doorCode)
        }
        return out
    }

    /**
     * وحدة درج + ضلف (§١٦.١ و§١٦.٢): درج واحد تحت وضلفة فوق.
     * [side] = الدرج م جانبية (طول الدرج W − ٩٫٨، القاع W − ٨٫٢)،
     * وإلا م سفلية (الطول W − ٨٫٤، القاع W − ٦٫٤). الباقي حرف بحرف في الاتنين.
     */
    private fun drawerWithDoors(u: UnitSpec, c: ExtendedCtx, side: Boolean): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val n = u.doorCount
        val len = if (side) w - SIDE_LENGTH_CLEARANCE - 4 * c.dCt else w - BOX_LENGTH_CLEARANCE
        val bottomW = if (side) w - BOTTOM_SIDE - 2 * c.dCt else w - BOTTOM_BOX
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("مراية أمامية", c.mw, w - c.t2, 2, c.frontMirrorCode)
        out += c.p("مراية خلفية", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (u.shelfCount > 0) out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount, c.shelfCode)
        // عدد الأدراج مالوش أثر في الأرضي: العارضتين ٢ دايمًا مهما كان dc (تأكيد ٧:٤٨)
        out += c.p("عرض الدرج", dh - DRAWER_SIDE_DROP, len, 2, c.drawerWidthCode)
        out += c.p("عمق الدرج", dh - DRAWER_SIDE_DROP, d - DRAWER_DEPTH_CLEARANCE, 2, c.drawerDepthCode)
        // §١٦.٨: عدد قاع الدرج ١ دايمًا في النوعين دول مهما زاد عدد الأدراج — سلوك الموقع زي ما هو
        out += c.p("قاع درج", bottomW, d - BOTTOM_DEPTH, 1, "", c.thin)
        out += c.p("وش الدرج", w - c.dwd, dh - DRAWER_FACE_DROP - c.dLow, 1, c.doorCode)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - dh - GROUND_DOOR_DROP - c.dLow - c.dGdd, n, c.doorCode)
        return out
    }

    /**
     * وحدة فرن + درج (§١٧.٤ و§١٧.٥): عارضتين جانبية ووش واحد بارتفاع H − الفرن − ٦.
     * عمق عارضة الدرج ٤٠ وقاعه ٣٨ ثوابت مش من العمق (§١٧.٧).
     */
    private fun builtInOven(u: UnitSpec, c: ExtendedCtx, side: Boolean): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val len = if (side) w - SIDE_LENGTH_CLEARANCE - 4 * c.dCt else w - BOX_LENGTH_CLEARANCE
        val bottomW = if (side) w - BOTTOM_SIDE - 2 * c.dCt else w - BOTTOM_BOX
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "II")
        out += c.p("جانب أيسر", d, h, 1, "O")
        out += c.p("جانب أيمن", d, h, 1, "O")
        out += c.p("مراية أمامية", c.mw, w - c.t2, 1, "II")
        out += c.p("مراية خلفية", c.mw, w - c.t2, 1, "II", c.thin)
        out += c.p("عارضة عرض الدرج", c.mw, len, 2, "IM")
        out += c.p("عارضة عمق الدرج", c.mw, OVEN_STRIP_DEPTH, 2, "IM")
        out += c.p("قاع درج", bottomW, OVEN_BOTTOM_DEPTH, 1, "", c.thin)
        out += c.p("وش الدرج", w - c.dwd, h - u.ovenHeight - OVEN_FACE_DROP - c.dLow, 1, "")
        return out
    }

    /** ادراج تاندوم (§٢٢.٣): ٢٠ في ظهر التاندوم ووش الدرج ثابتين مش من ارتفاع الدرج. */
    private fun tandemDrawers(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dc = u.drawerCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("مراية أمامية", c.mw, w - c.t2, 1, c.frontMirrorCode)
        out += c.p("مراية خلفية", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب", d, h, 2, c.sidesCode)
        // §٢٢.٣: ظهر التاندوم ثابت (W−٢)×(H−٢) مهما كان back_deduction.
        out += c.p("ظهر", w - 2.0, h - 2.0, 1, "", c.thin)
        if (dc > 0) {
            // §٢٢.٣.١: الموقع بيرجّع صف لكل درج لظهر التاندوم وللضلفة (اسم مكرر وعدد ١)
            out += c.p("قاع درج تاندوم", u.tandemLength - 1, w - TANDEM_LEN_CLEARANCE, dc, "O")
            repeat(dc) {
                out += c.p("ظهر درج تاندوم", TANDEM_BACK_H, w - TANDEM_LEN_CLEARANCE, 1, "O")
            }
            repeat(dc) {
                out += c.p("ضلفة", w - c.dwd, h / dc - c.dLow - 4.0, 1, c.doorCode)
            }
            repeat(dc) { i ->
                out += c.p("وش درج ${i + 1}", w - TANDEM_FACE_W, TANDEM_FACE_H, 1, c.doorCode)
            }
        }
        return out
    }

    /** ادراج مخصصة (§٢٢.٤): ٣ أدراج دايمًا، كل واحد بارتفاع وشّه وطول المجرى. */
    private fun customDrawers(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val swd = u.slideWidthDeduction
        val faces = listOf(u.faceHeight1, u.faceHeight2, u.faceHeight3)
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("مراية أمامية", c.mw, w - c.t2, 1, c.frontMirrorCode)
        out += c.p("مراية خلفية", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        faces.forEachIndexed { i, fh ->
            out += c.p("عرض درج ${i + 1}", fh - CUSTOM_SIDE_DROP, w - swd, 2, c.drawerWidthCode)
        }
        faces.forEachIndexed { i, fh ->
            out += c.p("عمق درج ${i + 1}", fh - CUSTOM_SIDE_DROP, u.slideLength, 2, c.drawerDepthCode)
        }
        faces.forEachIndexed { i, fh ->
            out += c.p("وش درج ${i + 1}", w - c.dwd, fh - CUSTOM_FACE_DROP - c.dLow, 1, c.doorCode)
        }
        out += c.p("قاع درج", w + 1.6 - swd + 2 * c.dCt, u.slideLength - 2, 3, "", c.thin)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        return out
    }

    /** ارضي بها قاطع ٣ ضلف: الضلف ٣ دايمًا (§٩.١). */
    private fun threeDoorDivider(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, if (c.baseFull) w else w - c.t2, 1, c.baseCode)
        out += c.p("مراية أمامية", c.mw, w - c.t2, 1, c.frontMirrorCode)
        out += c.p("مراية خلفية", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        out += c.p("قاطوع", d - PARTITION_DEPTH, h - c.t2, 1, c.partitionCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ضلفة", w / 3 - c.dwd, h - c.lowerHandle, 3, c.doorCode)
        if (u.smallShelfCount > 0) out += c.p("رف صغير", d - c.sdd, w / 3 - 1.5 * c.ct, u.smallShelfCount, "I")
        if (u.largeShelfCount > 0) out += c.p("رف كبير", d - c.sdd, 2 * w / 3 - 1.5 * c.ct, u.largeShelfCount, "I")
        return out
    }

    /** وحدة ٣ تربو: ٣ أدراج، كل درج عارضتين عرض وعارضتين عمق + وش (§٩ و§٩.١). */
    private fun threeTurbo(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, if (c.baseFull) w else w - c.t2, 1, c.baseCode)
        out += c.p("مرايا أمامية (عارضة)", c.mw, w - c.t2, 1, c.frontMirrorCode)
        out += c.p("مرايا خلفية (عارضة)", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        out += c.p("عارضة عرض الدرج", c.mw, w - SIDE_LENGTH_CLEARANCE - 4 * c.dCt, 6, c.drawerWidthCode)
        out += c.p("عارضة عمق الدرج", c.mw, d - DRAWER_DEPTH_CLEARANCE, 6, c.drawerDepthCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("وش درج", w - c.dwd, h / 3 - c.lowerHandle - 0.8, 3, c.doorCode)
        return out
    }

    /**
     * الأربعة أنواع المركّبة: درج صغير (١٦ أو ٢٠ سم) + درج كبير.
     * [side] = الدرج م جانبية (الطول W − ٩٫٨، القاع W − ٨٫٢)،
     * وإلا م سفلية (الطول W − ٨٫٤، القاع W − ٦٫٤). [twoLarge] = درجين كبار.
     */
    private fun smallLarge(u: UnitSpec, c: ExtendedCtx, side: Boolean, twoLarge: Boolean): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val out = mutableListOf<Part>()
        val len = if (side) w - SIDE_LENGTH_CLEARANCE - 4 * c.dCt else w - BOX_LENGTH_CLEARANCE
        val bottomW = if (side) w - BOTTOM_SIDE - 2 * c.dCt else w - BOTTOM_BOX
        val largeSideH = if (twoLarge) h - LARGE_SIDE_H_DOUBLE else h - LARGE_SIDE_H_SINGLE
        val largeFrontH = if (twoLarge) h / 2 - LARGE_FRONT_DOUBLE else h - LARGE_FRONT_SINGLE

        out += c.p("قاعدة", d, if (c.baseFull) w else w - c.t2, 1, c.baseCode)
        out += c.p("مرايا أمامية (عارضة)", c.mw, w - c.t2, 1, c.frontMirrorCode)
        // «م جانبية» بتاخد مراية أمامية تانية، و«م سفلية» بتاخد مراية خلفية (جدول §٩)
        if (side) out += c.p("مراية أمامية", c.mw, w - c.t2, 1, if (u.type == "one_small_16_two_large_side") "IIM" else "II")
        else out += c.p("مرايا خلفية (عارضة)", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        out += c.p(if (side) "عرض جانب درج صغير" else "عرض صندوق درج صغير",
            SMALL_DRAWER_SIDE_H, len, if (twoLarge) 2 else 4, c.drawerWidthCode)
        out += c.p("عمق درج صغير", SMALL_DRAWER_SIDE_H, d - DRAWER_DEPTH_CLEARANCE,
            if (twoLarge) 2 else 4, c.drawerDepthCode)
        out += c.p(if (side) "عرض جانب درج كبير" else "عرض صندوق درج كبير",
            largeSideH, len, if (twoLarge) 4 else 2, c.drawerWidthCode)
        out += c.p("عمق درج كبير", largeSideH, d - DRAWER_DEPTH_CLEARANCE,
            if (twoLarge) 4 else 2, c.drawerDepthCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("قاع درج", bottomW, d - BOTTOM_DEPTH, 3, "", c.thin)
        out += c.p("وش درج صغير", w - c.dwd, SMALL_DRAWER_FRONT_H - c.dLow, if (twoLarge) 1 else 2, c.doorCode)
        out += c.p("وش درج كبير", w - c.dwd, largeFrontH - c.dLow, if (twoLarge) 2 else 1, c.doorCode)
        return out
    }
}
