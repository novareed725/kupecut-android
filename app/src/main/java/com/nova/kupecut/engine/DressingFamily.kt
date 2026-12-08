package com.nova.kupecut.engine

import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec

/**
 * وحدات الدريسينج الجديدة (§٩): دولاب ارفف · ادراج تسريحة/كومود ·
 * ادراج افقية (درج ودرجين) · جلسة/سوكلو خشب.
 */
object DressingFamily {

    /** ضلفة الدولاب: H − ٠٫٥ (ثابت مقاس في §٩). */
    private const val DOOR_GAP = 0.5
    /** التسريحة: كومة الأدراج = H − ٩٫٨، وجانب الدرج = الكومة ÷ n − ٤٫٥، ووشه ÷ n − ٠٫٥. */
    private const val VANITY_STACK = 9.8
    private const val VANITY_SIDE_DEDUCTION = 4.5
    private const val VANITY_FACE_GAP = 0.5
    /** قاع درج التسريحة: (W − ٨٫٢) × (D − ٧). */
    private const val VANITY_BOTTOM_W = 8.2
    private const val VANITY_BOTTOM_D = 7.0
    /** الأدراج الأفقية: جانب الدرج = H − ٦، وطول جانبه = W − ٩٫٨ (أو نصف العرض − ٥٫٨). */
    private const val HORIZONTAL_SIDE = 6.0
    private const val HORIZONTAL_SIDE_LEN = 9.8
    private const val HORIZONTAL_HALF_LEN = 5.8
    private const val HORIZONTAL_BOTTOM_HALF = 5.0
    private const val HORIZONTAL_FACE_DROP = 2.5

    fun parts(u: UnitSpec, c: ExtendedCtx): List<Part> = when (u.type) {
        "dressing_wardrobe_shelves" -> wardrobeShelves(u, c)
        "dressing_drawers_vanity" -> drawersVanity(u, c)
        "dressing_horizontal_drawer" -> horizontal(u, c, two = false)
        "dressing_horizontal_2_drawers" -> horizontal(u, c, two = true)
        "dressing_wooden_plinth" -> woodenPlinth(u, c)
        else -> emptyList()
    }

    /** دولاب ارفف: قاعدة وسقف وجانبين ورفوف وظهر وضلفتين. */
    private fun wardrobeShelves(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("سقف", d, w - c.t2, 1, c.baseCode)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        if (r > 0) out += c.p("رف", d - c.sdd, w - c.t2, r, c.shelfCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - DOOR_GAP, n, c.doorCode)
        return out
    }

    /**
     * ادراج (تسريحة / كومود): قاعدة سفلية + جوانب أرضي + قاعدة علوية + جالة + أدراج + ظهر.
     * جوانب الأرضي في الوثيقة أبعادها «—» (مش مقاسة) — بنستخدم D × H زي باقي الأنواع.
     */
    private fun drawersVanity(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.drawerCount.coerceAtLeast(1)
        val stack = h - VANITY_STACK
        val sideH = stack / n - VANITY_SIDE_DEDUCTION
        val out = mutableListOf<Part>()
        out += c.p("قاعدة سفلية", d, w - c.t2, 1, c.baseCode)
        // جوانب التسريحة (متحقق ٧:١٣): (D − ٢) × (H − ١٫٨) — يمين UM-يمين وشمال UM-شمال
        out += c.p("جانب أيمن", d - c.bd, h - c.ct, 1, c.sideRightCode)
        out += c.p("جانب أيسر", d - c.bd, h - c.ct, 1, c.sideLeftCode)
        out += c.p("قاعدة / برنيطة علوية", d, w, 1, c.baseCode)
        out += c.p("جالة", c.mw, w - c.t2, 1, c.vanityRailCode)
        out += c.p("عرض الدرج", sideH, d - c.sdd, 2 * n, c.drawerWidthCode)
        out += c.p("عمق الدرج", sideH, d - c.sdd, 2 * n, c.drawerDepthCode)
        out += c.p("قاع درج", w - VANITY_BOTTOM_W, d - VANITY_BOTTOM_D, n, "", c.thin)
        out += c.p("وش الدرج", w - 2 * c.overlap, stack / n - VANITY_FACE_GAP, n, c.doorCode)
        out += c.p("ظهر", w - c.bd, h - 10.0, 1, "", c.thin)
        return out
    }

    /** ادراج افقية: درج واحد أو درجين جانب بعض. */
    private fun horizontal(u: UnitSpec, c: ExtendedCtx, two: Boolean): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val out = mutableListOf<Part>()
        val half = if (two) w / 2 else w
        // §١٤: في الأدراج الافقية القاعدة السفلية والعلوية OM
        out += c.p("قاعدة سفلية", d - c.bd, w - 2 * c.overlap, 1, "OM")
        // جوانب الأدراج الافقية (متحقق ٧:١٣): (D − ٢) × (H − ٣٫٦)
        out += c.p("جانب أيمن", d - c.bd, h - c.t2, 1, c.sideRightCode)
        out += c.p("جانب أيسر", d - c.bd, h - c.t2, 1, c.sideLeftCode)
        if (two) out += c.p("فاصل", d - c.bd, h - c.t2, 1, c.dividerCode)
        out += c.p("قاعدة / برنيطة علوية", d, w - 2 * c.overlap, 1, "OM")
        out += c.p("عرض الدرج", h - HORIZONTAL_SIDE,
            if (two) w / 2 - HORIZONTAL_HALF_LEN else w - HORIZONTAL_SIDE_LEN,
            if (two) 4 else 2, c.drawerWidthCode)
        out += c.p("عمق الدرج", h - HORIZONTAL_SIDE, d - c.sdd, if (two) 4 else 2, c.drawerDepthCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("قاع درج", half - if (two) HORIZONTAL_BOTTOM_HALF else VANITY_BOTTOM_W,
            d - VANITY_BOTTOM_D, if (two) 2 else 1, "", c.thin)
        out += c.p("وش الدرج", half - c.dwd, h - HORIZONTAL_FACE_DROP, if (two) 2 else 1, c.doorCode)
        return out
    }

    /** جلسة / سوكلو خشب: وش وظهر + جوانب + شرائح. */
    private fun woodenPlinth(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val out = mutableListOf<Part>()
        // §١٤: وش وظهر OM · جوانب OM · شرائح II
        out += c.p("وش وظهر", w - c.t2, h - c.overlap, 2, "OM")
        out += c.p("جوانب", d, h - c.overlap, 2, "OM")
        out += c.p("شرائح", d - c.t2, h - c.overlap, 2, c.slatsCode)
        return out
    }
}
