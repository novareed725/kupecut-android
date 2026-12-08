package com.nova.kupecut.engine

import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec

/** دواليب المطبخ الجديدة (§٩): دولاب ضلف طويلة · بلاكار قاعدة خشبية. */
object TallFamily {

    /** ضلفة الدولاب/الدريسنج: H − ٠٫٥ (ثابت مقاس في §٩). */
    const val TALL_DOOR_GAP = 0.5
    /** قاطوع: D − ٢٫٥. */
    private const val PARTITION_DEPTH = 2.5
    /** §١٦.٤: رف وسط بعمق D − ٢٫٤، درج بطول W − ٩٫٨ وعمق D − ٨، قاع (W − ٨٫٢) × (D − ١٠)، وضلفة علوية H − ٣٫٨. */
    private const val INTERMEDIATE_SHELF_DEPTH = 2.4
    private const val DRAWER_LEN_CLEARANCE = 9.8
    private const val DRAWER_DEPTH_CLEARANCE = 8.0
    private const val DRAWER_BOTTOM_W = 8.2
    private const val DRAWER_BOTTOM_D = 10.0
    /** مخرج الموقع: طول وش الدرج سالب ٤ دايمًا (§١٦.٨). */
    private const val DRAWER_FACE_H = -4.0
    private const val TOP_DOOR_DROP = 3.8

    fun parts(u: UnitSpec, c: ExtendedCtx): List<Part> = when (u.type) {
        "tall_drawers_side_doors_top" -> drawersSideDoorsTop(u, c)
        "tall_simple_doors" -> simpleDoors(u, c)
        "tall_wooden_base" -> woodenBase(u, c)
        else -> emptyList()
    }

    /**
     * دولاب ادراج م جانبية + ضلف علوية (§١٦.٤).
     * ⚠ الموقع بيرجّع وش الدرج بطول −٤ ثابت مهما كان ارتفاع الدرج — مسجّل زي ما هو
     * وبيطلع عليه تحذير المقاس غير المنطقي (عرض بس، مفيش أي تغيير في الحساب).
     */
    private fun drawersSideDoorsTop(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val dc = u.drawerCount.coerceAtLeast(1)
        val n = u.doorCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("سقف", d, w - c.t2, 1, c.baseCode)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("رف", d - c.sdd, w - c.t2, 2, c.shelfCode)
        out += c.p("رف وسط", d - INTERMEDIATE_SHELF_DEPTH, w - c.t2, 1, c.shelfCode)
        out += c.p("عرض الدرج", dh, w - DRAWER_LEN_CLEARANCE, 2 * dc, c.drawerWidthCode)
        out += c.p("عمق الدرج", dh, d - DRAWER_DEPTH_CLEARANCE, 2 * dc, c.drawerDepthCode)
        out += c.p("قاع درج", w - DRAWER_BOTTOM_W, d - DRAWER_BOTTOM_D, dc, "", c.thin)
        out += c.p("وش الدرج", w - c.dwd, DRAWER_FACE_H, dc, c.doorCode)
        if (n > 0) out += c.p("ضلفة علوية", w / n - c.dwd, h - TOP_DOOR_DROP, n, c.doorCode)
        return out
    }

    /** دولاب ضلف طويلة: قاعدة وبرنيطة وجانبين ورفوف وظهر وضلفتين. */
    private fun simpleDoors(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.baseCode)
        out += c.p("برنيطة", d, w - c.t2, 1, c.baseCode)
        out += c.p("جانب أيمن", d, h, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.sidesCode)
        if (r > 0) out += c.p("رف", d - c.sdd, w - c.t2, r, c.shelfCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - TALL_DOOR_GAP, n, c.doorCode)
        return out
    }

    /** بلاكار قاعدة خشبية: القاعدة بعرض الوحدة كامل والجنبين بيقصروا بسماكة اللوح. */
    private fun woodenBase(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w, 1, c.baseCode)
        out += c.p("سقف", d, w - c.t2, 1, c.baseCode)
        out += c.p("جانب أيمن", d, h - c.ct, 1, c.sidesCode)
        out += c.p("جانب أيسر", d, h - c.ct, 1, c.sidesCode)
        out += c.p("قاطوع", d - PARTITION_DEPTH, h - c.t2, 2, c.partitionCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.lowerHandle - c.gdd, n, c.doorCode)
        return out
    }
}

/** الوحدات العلوية الجديدة (§٩): بلاكار ثابت · صفاية · علوي قاطع ٣ ضلف · وحدة صواني. */
object WallFamily {

    /** قاطوع: D − ٢٫٥. */
    private const val PARTITION_DEPTH = 2.5
    /** §١٦.٤: رف وسط بعمق D − ٢٫٤، درج بطول W − ٩٫٨ وعمق D − ٨، قاع (W − ٨٫٢) × (D − ١٠)، وضلفة علوية H − ٣٫٨. */
    private const val INTERMEDIATE_SHELF_DEPTH = 2.4
    private const val DRAWER_LEN_CLEARANCE = 9.8
    private const val DRAWER_DEPTH_CLEARANCE = 8.0
    private const val DRAWER_BOTTOM_W = 8.2
    private const val DRAWER_BOTTOM_D = 10.0
    /** مخرج الموقع: طول وش الدرج سالب ٤ دايمًا (§١٦.٨). */
    private const val DRAWER_FACE_H = -4.0
    private const val TOP_DOOR_DROP = 3.8
    /** برنيطة علوي القاطع: D − ١ (ثابت مقاس في §٩). */
    private const val DIVIDER_TOP_DEPTH = 1.0

    fun parts(u: UnitSpec, c: ExtendedCtx): List<Part> = when (u.type) {
        "wall_fixed_blakar" -> fixedBlakar(u, c)
        "wall_strainer" -> strainer(u, c)
        "wall_three_door_divider" -> threeDoorDivider(u, c)
        "wall_tray" -> tray(u, c)
        else -> emptyList()
    }

    /** بلاكار ثابت: نفس منطق العلوي الثابت بمراية تجميع وظهر وجزء ثابت وحشوتين. */
    private fun fixedBlakar(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.wallBaseCode)
        out += c.p("برنيطة", d, w - c.t2, 1, c.wallBaseCode)
        out += c.p("جانب أيمن", d, h - c.ct, 1, c.wallSidesCode)
        out += c.p("جانب أيسر", d, h - c.ct, 1, c.wallSidesCode)
        if (r > 0) out += c.p("رف", d - c.sdd, w - c.t2, r, c.shelfCode)
        out += c.p("مراية تركيب", c.mw, h, 1, c.installMirrorCode)
        out += c.p("الجزء الثابت", u.fixedPart + PartsEngine.FIXED_PART_OFFSET - c.mw, h, 1, c.fixedPartCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) {
            out += c.p("ضلفة", c.fixedDoorWidth(w, u.fixedPart, n), h - c.upperHandle - c.udd, n, c.doorCode)
        }
        out += c.p("حشوة", c.mw, h, 2, c.fillerCode)
        return out
    }

    /** صفاية / مطبقية: من غير قاعدة، بمراية أمامية وخلفية وضلفتين. */
    private fun strainer(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("برنيطة", d, w - c.t2, 1, c.wallBaseCode)
        out += c.p("مراية أمامية", c.mw, w - c.t2, 1, c.frontMirrorCode)
        out += c.p("مراية خلفية", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب أيمن", d, h, 1, c.wallSidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.wallSidesCode)
        if (r > 0) out += c.p("رف", d - c.sdd, w - c.t2, r, c.shelfCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.upperHandle - c.udd, n, c.doorCode)
        return out
    }

    /** علوي بها قاطع ٣ ضلف: الضلف ٣ دايمًا. */
    private fun threeDoorDivider(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, c.wallBaseCode)
        out += c.p("برنيطة", d - DIVIDER_TOP_DEPTH, w - c.t2, 1, c.wallBaseCode)
        out += c.p("مراية أمامية", c.mw, w - c.t2, 1, c.frontMirrorCode)
        out += c.p("مراية خلفية", c.mw, w - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("جانب أيمن", d, h, 1, c.wallSidesCode)
        out += c.p("جانب أيسر", d, h, 1, c.wallSidesCode)
        out += c.p("قاطوع", d - PARTITION_DEPTH, h - c.t2, 1, c.partitionCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ضلفة", w / 3 - c.dwd, h - c.upperHandle - c.udd, 3, c.doorCode)
        return out
    }

    /** وحدة صواني علوية — كل قطعها بأسماء عربي وبدون شريط حافة (§١٤). */
    private fun tray(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "")
        out += c.p("برنيطة", d, w - c.t2, 1, "")
        out += c.p("جانب أيمن", d, h, 1, "")
        out += c.p("جانب أيسر", d, h, 1, "")
        // رف الصواني طوله بيتبع الارتفاع مش العرض (متحقق ٧:١٣: ٥٥ × ٧٦٫٤ عند ١٠٠×٨٠×٦٠)
        if (r > 0) out += c.p("رف", d - c.sdd, h - c.t2, r, "")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.upperHandle - c.udd, n, "")
        return out
    }
}
