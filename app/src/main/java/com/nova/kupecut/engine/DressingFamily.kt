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
    /** §١٦.٥: فاصل برج الأدراج = ٠٫٥، وجانبه D − ٧، والفيلر عرضه ٤. */
    private const val TOWER_GAP = 0.5
    private const val TOWER_SIDE_DEPTH = 7.0
    private const val TOWER_FILLER_W = 4.0
    private const val WARDROBE_DRAWER_DROP = 4.0
    private const val WARDROBE_DRAWER_LEN = 21.4
    private const val WARDROBE_DRAWER_DEPTH = 9.0
    private const val WARDROBE_BOTTOM_W = 19.8
    private const val WARDROBE_BOTTOM_D = 11.0
    private const val WARDROBE_FACE_W = 10.4
    /** §١٦.٦: جانبي التسريحة H − ١٫٨، وظهرها H − ١٠، ودرجها dh − ٤ بطول W − ٩٫٨، وضلفتها H − dh − ١٢٫١. */
    private const val VANITY_SIDE_DROP = 1.8
    private const val VANITY_BACK_DROP = 10.0
    private const val VANITY_DRAWER_DROP = 4.0
    private const val VANITY_DRAWER_LEN = 9.8
    private const val VANITY_DRAWER_DEPTH = 5.0
    private const val VANITY_FACE_DROP = 0.5
    private const val VANITY_DOOR_DROP = 12.1
    /** §١٦.٧: درج داخلي بطول W − ٦٫٢ وعمق D − ٤، وقاع (D − ٦) × (W − ٤٫٦)، ووش (H − ١٫٨) ÷ dc − ٠٫٥. */
    private const val INSIDE_DRAWER_LEN = 6.2
    private const val INSIDE_DRAWER_DEPTH = 4.0
    private const val INSIDE_BOTTOM_W = 6.0
    private const val INSIDE_BOTTOM_LEN = 4.6
    private const val INSIDE_FACE_W = 0.6
    private const val INSIDE_STACK_DROP = 1.8
    private const val INSIDE_FACE_GAP = 0.5

    /** الأدراج الأفقية: جانب الدرج = H − ٦، وطول جانبه = W − ٩٫٨ (أو نصف العرض − ٥٫٨). */
    private const val HORIZONTAL_SIDE = 6.0
    private const val HORIZONTAL_SIDE_LEN = 9.8
    private const val HORIZONTAL_HALF_LEN = 5.8
    private const val HORIZONTAL_BOTTOM_HALF = 5.0
    private const val HORIZONTAL_FACE_DROP = 2.5

    fun parts(u: UnitSpec, c: ExtendedCtx): List<Part> = when (u.type) {
        "dressing_wardrobe_shelves" -> wardrobeShelves(u, c)
        "dressing_wardrobe_shelves_drawers" -> wardrobeShelvesDrawers(u, c)
        "dressing_wardrobe_drawers_inside" -> wardrobeDrawersInside(u, c)
        "dressing_drawer_vanity_doors" -> drawerVanityDoors(u, c)
        "dressing_wardrobe_four_equal_sections" -> fourEqualSections(u, c)
        "dressing_wardrobe_side_shelves" -> sideShelves(u, c)
        "dressing_wardrobe_shelves_drawers_pants" -> shelvesDrawersPants(u, c)
        "dressing_drawers_vanity" -> drawersVanity(u, c)
        "dressing_horizontal_drawer" -> horizontal(u, c, two = false)
        "dressing_horizontal_2_drawers" -> horizontal(u, c, two = true)
        "dressing_wooden_plinth" -> woodenPlinth(u, c)
        else -> emptyList()
    }

    /**
     * دولاب ارفف + ادراج (§١٦.٥): برج أدراج فوقه رفوف.
     * ⚠ جانب الدرج والفيلر طولهم = ارتفاع البرج كله dc × (dh + ٠٫٥) وعددهم ٢ بس (§١٦.٨) — زي الموقع.
     */
    private fun wardrobeShelvesDrawers(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val dc = u.drawerCount.coerceAtLeast(1)
        val n = u.doorCount
        val tower = dc * (dh + TOWER_GAP)
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("سقف", d, w - c.t2, 1, c.baseCode)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount, c.shelfCode)
        out += c.p("رف الدرج", d - c.sdd, w - c.t2, 1, c.shelfCode)
        out += c.p("جانب الدرج", d - TOWER_SIDE_DEPTH, tower, 2, "I")
        out += c.p("فيلر", TOWER_FILLER_W, tower, 2, c.fillerCode)
        out += c.p("عرض الدرج", dh - WARDROBE_DRAWER_DROP, w - WARDROBE_DRAWER_LEN - 6 * c.dCt, 2 * dc, c.drawerWidthCode)
        out += c.p("عمق الدرج", dh - WARDROBE_DRAWER_DROP, d - WARDROBE_DRAWER_DEPTH, 2 * dc, c.drawerDepthCode)
        out += c.p("قاع درج", w - WARDROBE_BOTTOM_W - 4 * c.dCt, d - WARDROBE_BOTTOM_D, dc, "", c.thin)
        out += c.p("وش الدرج", w - WARDROBE_FACE_W - c.dCt, dh, dc, c.doorCode)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.gdd, n, c.doorCode)
        return out
    }

    /** أدراج داخل دولاب (§١٦.٧): سقف + برج أدراج بوشوش مقسومة على عددها. */
    private fun wardrobeDrawersInside(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val dc = u.drawerCount.coerceAtLeast(1)
        val out = mutableListOf<Part>()
        out += c.p("سقف", d, w, 1, c.baseCode)
        out += c.p("عرض الدرج", dh, w - INSIDE_DRAWER_LEN - 2 * c.dCt, 2 * dc, c.drawerWidthCode)
        out += c.p("عمق الدرج", dh, d - INSIDE_DRAWER_DEPTH, 2 * dc, c.drawerDepthCode)
        out += c.p("قاع درج", d - INSIDE_BOTTOM_W, w - INSIDE_BOTTOM_LEN, dc, "", c.thin)
        out += c.p("وش الدرج", w - INSIDE_FACE_W, (h - INSIDE_STACK_DROP) / dc - INSIDE_FACE_GAP, dc, c.doorCode)
        return out
    }

    /** درج + تسريحة/كمود ضلف (§١٦.٦): درج واحد تحت التسريحة والضلفة فوقه. */
    private fun drawerVanityDoors(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val n = u.doorCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة سفلية", d, w - c.t2, 1, c.baseCode)
        out += c.p("قاعدة علوية", d, w, 1, c.baseCode)
        out += c.p("جانب أيمن", d - c.bd, h - c.ct, 1, c.sideRightCode)
        out += c.p("جانب أيسر", d - c.bd, h - c.ct, 1, c.sideLeftCode)
        out += c.p("جالة", 8.0, w - c.t2, 1, c.vanityRailCode)
        if (u.shelfCount > 0) out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount, c.shelfCode)
        out += c.p("ظهر", w - c.bd, h - VANITY_BACK_DROP, 1, "", c.thin)
        out += c.p("عرض الدرج", dh - VANITY_DRAWER_DROP, w - VANITY_DRAWER_LEN - 4 * c.dCt, 2, c.drawerWidthCode)
        out += c.p("عمق الدرج", dh - VANITY_DRAWER_DROP, d - VANITY_DRAWER_DEPTH, 2, c.drawerDepthCode)
        out += c.p("قاع درج", w - VANITY_BOTTOM_W - 2 * c.dCt, d - VANITY_BOTTOM_D, 1, "", c.thin)
        out += c.p("وش الدرج", w - c.dwd, dh - VANITY_FACE_DROP - c.dGdd, 1, c.doorCode)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - dh - c.t2 - c.gdd - 8.0, n, c.doorCode)
        return out
    }

    /** دولاب ٤ أجزاء متساوية (§١٩.١): ٣ قواطع رأسية و٤ أفقية، والفيلر بيقص من عرض قطع الدرج (§٢١.١). */
    private fun fourEqualSections(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val dc = u.drawerCount.coerceAtLeast(1)
        val dh = u.drawerHeight
        val fw = u.fillerWidth
        val quarter = w / 4
        val tower = dc * (dh + TOWER_GAP)
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w, 1, "IIM")
        out += c.p("سقف", d, w, 1, "IIM")
        out += c.p("جانب أيمن", d, h - c.t2, 1, "OM")
        out += c.p("جانب أيسر", d, h - c.t2, 1, "OM")
        out += c.p("قاطع رأسي", u.verticalCutDepth, h - c.t2, 3, "I")
        out += c.p("قاطع أفقي", u.horizontalCutDepth, quarter - 1.25 * c.ct, 4, "I")
        if (r > 0) out += c.p("رف", d - c.sdd, quarter - 1.25 * c.ct, r, "I")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.gdd, n, "O")
        if (dc > 0) {
            if (u.drawerUnitCount > 0) {
                out += c.p("رف الدرج", d - c.sdd, quarter - 1.25 * c.ct, 1, "I")
                out += c.p("جانب الدرج", d - TOWER_SIDE_DEPTH, tower, u.drawerUnitCount, "I")
                out += c.p("فيلر", fw, tower, u.drawerUnitCount, c.fillerCode)
            }
            // §٢٤.١٢ v2.32: الصيغ بالقصّ عند الصفر — القطع الخمسة الوحيدة اللي بتتقصّ.
            val drawerW = (quarter - 3.25 * c.ct - 2.8 - fw).coerceAtLeast(0.0)
            out += c.p("عرض الدرج", dh - 3, drawerW, 2 * dc, "IM")
            out += c.p("عمق الدرج", dh - 3, d - WARDROBE_DRAWER_DEPTH, 2 * dc, "IM")
            out += c.p("قاع درج", d - WARDROBE_BOTTOM_D, drawerW + 2 * c.ct - 2.0, dc, "", c.thin)
            out += c.p("وش الدرج", (quarter - 1.25 * c.ct - 0.6 - fw).coerceAtLeast(0.0), dh, dc, "O")
        }
        return out
    }

    /** دولاب أرفف جانبية (§١٩.٢): القاطع الرأسي والأفقي وأرفف صغيرة وكبيرة، والكبير بيقص منه عرض الصغير. */
    private fun sideShelves(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w, 1, "IIM")
        out += c.p("سقف", d, w, 1, "IIM")
        out += c.p("جانب أيمن", d, h - c.t2, 1, "OM")
        out += c.p("جانب أيسر", d, h - c.t2, 1, "OM")
        out += c.p("قاطع رأسي", u.verticalPartitionDepth, u.verticalPartitionHeight, 1, "I")
        out += c.p("قاطع أفقي", u.horizontalPartitionDepth, w - c.t2, 1, "I")
        if (u.smallShelfCount > 0) out += c.p("رف صغير", d - c.sdd, u.smallShelfWidth, u.smallShelfCount, "I")
        if (u.largeShelfCount > 0) {
            out += c.p("رف كبير", d - c.sdd, (w - u.smallShelfWidth - 3 * c.ct).coerceAtLeast(0.0), u.largeShelfCount, "I")
        }
        out += c.p("ضلفة علوية", w - c.dwd, u.upperDoorHeight, 1, "O")
        out += c.p("ضلفة سفلية", w / 2 - c.dwd, (h - u.upperDoorHeight - c.gdd).coerceAtLeast(0.0), u.doorCount, "O")
        return out
    }

    /** دولاب ارفف + ادراج + درج بناطيل (§١٩.٣): زي §١٦.٥ بدرج بناطيل، وقاع الدرج عدد درج أقل واحد. */
    private fun shelvesDrawersPants(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val dc = u.drawerCount.coerceAtLeast(1)
        val n = u.doorCount
        val tower = dc * (dh + TOWER_GAP)
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("سقف", d, w - c.t2, 1, c.baseCode)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount, c.shelfCode)
        out += c.p("رف الدرج", d - c.sdd, w - c.t2, 1, c.shelfCode)
        out += c.p("جانب الدرج", d - TOWER_SIDE_DEPTH, tower, 2, "I")
        out += c.p("فيلر", TOWER_FILLER_W, tower, 2, c.fillerCode)
        // §٢٤.٢٠: أول (n−١) درج عادي بنفس مقاسات درج البناطيل، والدرج الأخير شماعتين بس.
        val plain = (dc - 1).coerceAtLeast(0)
        val boxLen = w - WARDROBE_DRAWER_LEN - 6 * c.dCt
        if (plain > 0) {
            out += c.p("عرض الدرج", dh - WARDROBE_DRAWER_DROP, boxLen, 2 * plain, c.drawerWidthCode)
            out += c.p("عمق الدرج", dh - WARDROBE_DRAWER_DROP, d - WARDROBE_DRAWER_DEPTH, 2 * plain, c.drawerDepthCode)
            out += c.p("قاع درج", w - WARDROBE_BOTTOM_W - 4 * c.dCt, d - WARDROBE_BOTTOM_D, plain, "", c.thin)
        }
        out += c.p("وش الدرج", w - 10.4 - c.dCt, dh, dc, c.doorCode)
        out += c.p("عرض شماعة بناطيل", dh - WARDROBE_DRAWER_DROP, boxLen, 2, "II")
        out += c.p("عمق شماعة بناطيل", dh - WARDROBE_DRAWER_DROP, d - 9.0, 2, "II")
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.gdd, n, c.doorCode)
        return out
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
        out += c.p("جالة", 8.0, w - c.t2, 1, c.vanityRailCode)
        // §٢٤.١٩ (متحقق على ٤٠ حالة في الحزمة): عرض الدرج = H/n − ٤٫٥ − خصم أرضي − (ct+٨)/n
        // §٢٤.٢٠ (متحقق ٤٠ حالة): (H−٩٫٨−٤٫٥n)/n − dCt/n − dGdd — نفس صيغة الموقع العامة
        out += c.p("عرض الدرج", (h - 9.8 - 4.5 * n) / n - c.dCt / n - c.dGdd, w - 9.8 - 4 * c.dCt, 2 * n, c.drawerWidthCode)
        out += c.p("عمق الدرج", (h - 9.8 - 4.5 * n) / n - c.dCt / n - c.dGdd, d - c.sdd, 2 * n, c.drawerDepthCode)
        out += c.p("قاع درج", w - VANITY_BOTTOM_W - 2 * c.dCt, d - VANITY_BOTTOM_D, n, "", c.thin)
        out += c.p("وش الدرج", w - 2 * c.overlap, (h - 10.3 - 0.5 * (n - 1)) / n - c.dCt / n - c.dGdd, n, c.doorCode)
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
        out += c.p("قاعدة سفلية", if (two) d else d - c.bd, w - 0.2, 1, "OM")
        // جوانب الأدراج الافقية (متحقق ٧:١٣): (D − ٢) × (H − ٣٫٦)
        out += c.p("جانب أيمن", d - c.bd, h - c.t2, 1, c.sideRightCode)
        out += c.p("جانب أيسر", d - c.bd, h - c.t2, 1, c.sideLeftCode)
        if (two) out += c.p("فاصل", d - c.bd, h - c.t2, 1, c.dividerCode)
        out += c.p("قاعدة / برنيطة علوية", d, w - 0.2, 1, "OM")
        // §٢٤.١٩: ثابت الطول بيعتمد على السماكة — (0.5W − 2.5ct − 1.3) للدرجين و(W − 4ct − 2.6) للدرج الواحد.
        out += c.p("عرض الدرج", h - HORIZONTAL_SIDE,
            if (two) w / 2 - 2.5 * c.ct - 1.3 else w - 4 * c.ct - 2.6,
            if (two) 4 else 2, c.drawerWidthCode)
        out += c.p("عمق الدرج", h - HORIZONTAL_SIDE, d - c.sdd, if (two) 4 else 2, c.drawerDepthCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("قاع درج", half - if (two) HORIZONTAL_BOTTOM_HALF else VANITY_BOTTOM_W + 2 * c.dCt,
            d - VANITY_BOTTOM_D, if (two) 2 else 1, "", c.thin)
        out += c.p("وش الدرج", half - c.dwd, h - HORIZONTAL_FACE_DROP - c.dGdd, if (two) 2 else 1, c.doorCode)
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
        out += c.p("شرائح", d - c.t2, h - c.overlap, u.shelfCount, c.slatsCode)
        return out
    }
}
