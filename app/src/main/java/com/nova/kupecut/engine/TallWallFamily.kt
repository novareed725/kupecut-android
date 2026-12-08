package com.nova.kupecut.engine

import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec

/** دواليب المطبخ الجديدة (§٩): دولاب ضلف طويلة · بلاكار قاعدة خشبية. */
object TallFamily {

    /** ضلفة الدولاب/الدريسنج: H − ٠٫٥ (ثابت مقاس في §٩). */
    const val TALL_DOOR_GAP = 0.5
    /** قاطوع: D − ٢٫٥. */
    private const val PARTITION_DEPTH = 2.5
    private const val DIVIDER_SHELF_W = 2.7
    /** §١٧.٦: رف الميكروويف D − ٢٫٥ والضلفة H − الميكرو − ٥٫٣. */
    private const val MICROWAVE_SHELF_DEPTH = 2.5
    private const val MICROWAVE_DOOR_DROP = 5.3
    /** §١٨: القلاب ناقص ٣٫٥، الضلفة السفلية H − قلاب − ٤، والقاطع الأفقي بعمق D − ٢٫٤، والزجاج H/2 − ٠٫٥. */
    private const val FLIP_DOOR_DROP = 3.5
    private const val FLIP_BOTTOM_DROP = 4.0
    private const val FLIP_GLASS_DROP = 0.5
    /** §٢٢.١: رف إضافي بعمق D − ٢٫٦، وخصم أرضية بدون شريط ٠٫٥. */
    private const val EXTRA_SHELF_DEPTH = 2.6
    private const val GROUND_NO_EDGE_DROP = 0.5
    /** §٢٢.٢: الضلفة العلوية H − ٣٫٥. */
    private const val BOTTOM_RAIL_TOP_DOOR_DROP = 3.5
    /** §١٧: رف جهاز بعمق D − ٢٫٤، الشفاط ناقص ٠٫٢، والضلفة العلوية H − ٦ − فرن − ميكرو، والسفلية −٤٫٥ − شفاط. */
    private const val APPLIANCE_SHELF_DEPTH = 2.4
    private const val APPLIANCE_VENT_DROP = 0.2
    private const val APPLIANCE_TOP_DROP = 6.0
    private const val APPLIANCE_BOTTOM_DROP = 4.5
    private const val APPLIANCE_FACE_DROP = 4.0
    private const val DRAWER_BOX_LEN_CLEARANCE = 8.4
    private const val DRAWER_BOX_BOTTOM_W = 6.4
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
        "tall_doors" -> tallDoors(u, c)
        "tall_drawers_bottom_rail_top_doors" -> drawersBottomRailTopDoors(u, c)
        "tall_doors_appliances" -> appliances(u, c)
        "tall_drawers_side_appliances_doors" -> appliancesDrawers(u, c, side = true)
        "tall_drawers_bottom_appliances_doors_top" -> appliancesDrawers(u, c, side = false)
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
        if (u.shelfCount > 0) out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount, c.shelfCode)
        out += c.p("رف وسط", d - c.rr, w - c.t2, 1, c.shelfCode)
        out += c.p("عرض الدرج", dh, w - DRAWER_LEN_CLEARANCE - 4 * c.dCt, 2 * dc, c.drawerWidthCode)
        out += c.p("عمق الدرج", dh, d - DRAWER_DEPTH_CLEARANCE, 2 * dc, c.drawerDepthCode)
        out += c.p("قاع درج", w - DRAWER_BOTTOM_W - 2 * c.dCt, d - DRAWER_BOTTOM_D, dc, "", c.thin)
        out += c.p("وش الدرج", w - c.dwd, DRAWER_FACE_H - c.dLow, dc, c.doorCode)
        if (n > 0) out += c.p("ضلفة علوية", w / n - c.dwd, h - TOP_DOOR_DROP - c.dUp, n, c.doorCode)
        return out
    }

    /**
     * دولاب ضلف + أجهزة (§١٧.١): رفوف الأجهزة ٣ دايمًا، والشفاط قطعة بعرضه،
     * والضلفة السفلية = −٤٫٥ − الشفاط (سالب دايمًا — سلوك الموقع §١٧.٧).
     */
    private fun appliances(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "IIM")
        out += c.p("سقف", d, w - c.t2, 1, "IIM")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d, h, 1, "OM")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (u.shelfCount > 0) out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount, "I")
        val applianceShelves = listOf(u.ovenHeight, u.microwaveHeight, u.ventHeight).count { it > 0 }
        // §٢٤.٢٠: في نسخة الأجهزة السفلية «رف اضافي» بيظهر دايمًا قطعة واحدة (D−٢٫٤)×(W−٢ct).
        if (!side) out += c.p("رف اضافي", d - 2.4, w - c.t2, 1, "I")
        else if (applianceShelves > 0) out += c.p("رف جهاز", d - c.rr, w - c.t2, applianceShelves, "I")
        out += c.p("شفاط", w - c.dwd, u.ventHeight - APPLIANCE_VENT_DROP, 1, "O")
        if (n > 0) {
            out += c.p("ضلفة علوية", w / n - c.dwd, h - APPLIANCE_TOP_DROP - u.ovenHeight - u.microwaveHeight - c.dUp, n, "O")
            out += c.p("ضلفة سفلية", w / n - c.dwd, -APPLIANCE_BOTTOM_DROP - u.ventHeight - c.dLow - c.dGdd, n, "O")
        }
        return out
    }

    /** دولاب ادراج + أجهزة (§١٧.٢ و§١٧.٣): درج م جانبية أو م سفلية. */
    private fun appliancesDrawers(u: UnitSpec, c: ExtendedCtx, side: Boolean): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val dc = u.drawerCount.coerceAtLeast(1)
        val n = u.doorCount
        val len = if (side) w - DRAWER_LEN_CLEARANCE - 4 * c.dCt else w - DRAWER_BOX_LEN_CLEARANCE
        val bottomW = if (side) w - DRAWER_BOTTOM_W - 2 * c.dCt else w - DRAWER_BOX_BOTTOM_W
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "IIM")
        out += c.p("سقف", d, w - c.t2, 1, "IIM")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d, h, 1, "OM")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (u.shelfCount > 0) out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount, "I")
        val applianceShelves = listOf(u.ovenHeight, u.microwaveHeight, u.ventHeight).count { it > 0 }
        // §٢٤.٢٠: في نسخة الأجهزة السفلية «رف اضافي» بيظهر دايمًا قطعة واحدة (D−٢٫٤)×(W−٢ct).
        if (!side) out += c.p("رف اضافي", d - 2.4, w - c.t2, 1, "I")
        else if (applianceShelves > 0) out += c.p("رف جهاز", d - c.rr, w - c.t2, applianceShelves, "I")
        out += c.p("عرض الدرج", dh, len, 2 * dc, "IM")
        out += c.p("عمق الدرج", dh, d - DRAWER_DEPTH_CLEARANCE, 2 * dc, "IM")
        out += c.p("قاع درج", bottomW, d - DRAWER_BOTTOM_D, dc, "", c.thin)
        // §١٧.٧: وش الدرج سالب دايمًا — −الشفاط ÷ عدد الأدراج − ٤
        out += c.p("وش الدرج", w - c.dwd, -u.ventHeight / dc - APPLIANCE_FACE_DROP - c.dLow, dc, "O")
        out += c.p("لوح الشفاط", w - c.dwd, u.ventHeight - APPLIANCE_VENT_DROP, 1, "O")
        if (n > 0) {
            out += c.p("ضلفة علوية", w / n - c.dwd, h - APPLIANCE_TOP_DROP - u.ovenHeight - u.microwaveHeight - c.dUp, n, "O")
        }
        return out
    }

    /**
     * دولاب ضلف (§٢٢.١): رفوف + رف إضافي، والضلفة السفلية سالبة دايمًا لأن
     * `bottom_door_height` مالوش أثر على الموقع (ب = ٠) — سلوك مسجّل زي ما هو.
     */
    private fun tallDoors(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "IIM")
        out += c.p("سقف", d, w - c.t2, 1, "IIM")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d, h, 1, "OM")
        if (r > 0) out += c.p("رف", d - c.sdd, w - c.t2, r, "I")
        out += c.p("رف إضافي", d - 0.2 - c.rr, w - c.t2, 1, "I")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) {
            out += c.p("ضلفة سفلية", w / n - c.dwd, -c.doorHandleDrop - c.gdd, n, "O")
            out += c.p("ضلفة علوية", w / n - c.dwd, h - c.doorHandleDrop - TALL_DOOR_GAP, n, "")
        }
        return out
    }

    /** دولاب ادراج م سفلية + ضلف علوية (§٢٢.٢): §١٦.٤ بأربع فروق. */
    private fun drawersBottomRailTopDoors(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val dc = u.drawerCount.coerceAtLeast(1)
        val n = u.doorCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "IIM")
        out += c.p("سقف", d, w - c.t2, 1, "IIM")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d, h, 1, "OM")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (u.shelfCount > 0) out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount, "I")
        out += c.p("رف وسط", d - c.rr, w - c.t2, 1, "I")
        out += c.p("عرض الدرج", dh, w - DRAWER_BOX_LEN_CLEARANCE, 2 * dc, "IM")
        out += c.p("عمق الدرج", dh, d - DRAWER_DEPTH_CLEARANCE, 2 * dc, "IM")
        out += c.p("قاع درج", w - DRAWER_BOX_BOTTOM_W, d - DRAWER_BOTTOM_D, dc, "", c.thin)
        out += c.p("وش الدرج", w - c.dwd, DRAWER_FACE_H - c.dLow, dc, "O")
        if (n > 0) out += c.p("ضلفة علوية", w / n - c.dwd, h - BOTTOM_RAIL_TOP_DOOR_DROP - c.dUp, n, "O")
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
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.gdd, n, c.doorCode)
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
        out += c.p("قاطوع", d - PARTITION_DEPTH, h - c.t2, u.shelfCount, c.partitionCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.lowerHandle - 0.5, n, c.doorCode)
        return out
    }
}

/** الوحدات العلوية الجديدة (§٩): بلاكار ثابت · صفاية · علوي قاطع ٣ ضلف · وحدة صواني. */
object WallFamily {

    /** قاطوع: D − ٢٫٥. */
    private const val PARTITION_DEPTH = 2.5
    private const val DIVIDER_SHELF_W = 2.7
    /** §١٧.٦: رف الميكروويف D − ٢٫٥ والضلفة H − الميكرو − ٥٫٣. */
    private const val MICROWAVE_SHELF_DEPTH = 2.5
    private const val MICROWAVE_DOOR_DROP = 5.3
    /** §١٨: القلاب ناقص ٣٫٥، الضلفة السفلية H − قلاب − ٤، والقاطع الأفقي بعمق D − ٢٫٤، والزجاج H/2 − ٠٫٥. */
    private const val FLIP_DOOR_DROP = 3.5
    private const val FLIP_BOTTOM_DROP = 4.0
    private const val FLIP_GLASS_DROP = 0.5
    /** §٢٢.١: رف إضافي بعمق D − ٢٫٦، وخصم أرضية بدون شريط ٠٫٥. */
    private const val EXTRA_SHELF_DEPTH = 2.6
    private const val GROUND_NO_EDGE_DROP = 0.5
    /** §٢٢.٢: الضلفة العلوية H − ٣٫٥. */
    private const val BOTTOM_RAIL_TOP_DOOR_DROP = 3.5
    /** §١٧: رف جهاز بعمق D − ٢٫٤، الشفاط ناقص ٠٫٢، والضلفة العلوية H − ٦ − فرن − ميكرو، والسفلية −٤٫٥ − شفاط. */
    private const val APPLIANCE_SHELF_DEPTH = 2.4
    private const val APPLIANCE_VENT_DROP = 0.2
    private const val APPLIANCE_TOP_DROP = 6.0
    private const val APPLIANCE_BOTTOM_DROP = 4.5
    private const val APPLIANCE_FACE_DROP = 4.0
    private const val DRAWER_BOX_LEN_CLEARANCE = 8.4
    private const val DRAWER_BOX_BOTTOM_W = 6.4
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
        "wall_microwave" -> microwave(u, c)
        "wall_flip_top_doors_bottom" -> flipTopDoorsBottom(u, c)
        "wall_flip_glass_door" -> flipGlassDoor(u, c)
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
        out += c.p("الجزء الثابت", u.fixedPart + PartsEngine.FIXED_PART_OFFSET - 8.0, h, 1, c.fixedPartCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) {
            out += c.p("ضلفة", c.fixedDoorWidth(w, u.fixedPart, n), h - c.upperHandle - c.udd - 0.5, n, c.doorCode)
        }
        out += c.p("حشوة", c.mw, h - c.udd, 2, c.fillerCode)
        return out
    }

    /** علوي ميكرويف (§١٧.٦): رف عادي + رف الميكروويف بعمق D − ٢٫٥، والضلفة H − الميكرو − ٥٫٣. */
    private fun microwave(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "IIM")
        out += c.p("سقف", d, w - c.t2, 1, "IIM")
        out += c.p("جانب أيسر", d, h, 1, "OM")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (u.shelfCount > 1) out += c.p("رف", d - c.sdd, w - c.t2, u.shelfCount - 1, "I")
        out += c.p("رف الميكروويف", d - MICROWAVE_SHELF_DEPTH, w - c.t2, 1, "I")
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - u.microwaveHeight - MICROWAVE_DOOR_DROP - c.dUp - c.dCt - c.udd, n, "O")
        return out
    }

    /** علوي قلاب + ضلف (§١٨.١): القلاب W − ٠٫٥ × قلاب − ٣٫٥، والضلفة السفلية H − قلاب − ٤. */
    private fun flipTopDoorsBottom(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "IIM")
        out += c.p("سقف", d, w - c.t2, 1, "IIM")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d, h, 1, "OM")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ضلفة قلاب", w - c.dwd, u.flipHeight - FLIP_DOOR_DROP - c.dUp, 1, "O")
        if (n > 0) out += c.p("ضلفة سفلية", w / n - c.dwd, h - u.flipHeight - FLIP_BOTTOM_DROP - c.dUp - c.udd, n, "O")
        if (r > 0) out += c.p("قاطع أفقي", d - c.INTERMEDIATE_DEPTH, w - c.t2, r, "I")
        out += c.p("قاطع أفقي", d - c.INTERMEDIATE_DEPTH, w - c.t2, 1, "I")
        return out
    }

    /** علوي قلاب زجاج + ضلفة (§١٨.٢): القلاب والضلفة بيقاسموا الارتفاع نصين — ارتفاع القلاب مالوش أثر. */
    private fun flipGlassDoor(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val half = h / 2 - FLIP_GLASS_DROP
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d, w - c.t2, 1, "IIM")
        out += c.p("سقف", d, w - c.t2, 1, "IIM")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d, h, 1, "OM")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ضلفة قلاب زجاج", w - c.dwd, half, 1, "O")
        out += c.p("ضلفة سفلية", w - c.dwd, half, 1, "O")
        out += c.p("قاطع أفقي", d - c.INTERMEDIATE_DEPTH, w - c.t2, 2, "I")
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
        out += c.p("ضلفة", w / 3 - c.dwd, h - c.upperHandle, 3, c.doorCode)
        if (u.smallShelfCount > 0) out += c.p("رف صغير", d - c.sdd, w / 3 - 1.5 * c.ct, u.smallShelfCount, "I")
        if (u.largeShelfCount > 0) out += c.p("رف كبير", d - c.sdd, 2 * w / 3 - 1.5 * c.ct, u.largeShelfCount, "I")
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
