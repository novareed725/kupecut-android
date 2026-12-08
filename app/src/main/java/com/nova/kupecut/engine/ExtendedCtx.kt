package com.nova.kupecut.engine

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.model.Part

/**
 * الرموز المشتركة لكل معادلات §٩ و§٩.١: نفس رموز §٨ بالحرف.
 * W العرض · H الارتفاع · D العمق · n عدد الضلف · r عدد الرفوف.
 * كل رقم هنا إما إعداد من شاشة «إعدادات التقطيع» أو ثابت مقاس مسجّل في الوثيقة.
 */
class ExtendedCtx(val s: AppSettings) {

    val ct: Double get() = s.counterThickness
    /** فروق الإعدادات عن القيم الافتراضية اللي الأرقام الثابتة في الوثيقة متحسوبة عليها (تحقق المقارنة مع الموقع). */
    val dCt: Double get() = ct - 1.8
    val dGdd: Double get() = s.groundDoorHeightDeduction - 0.5
    val dLow: Double get() = lowerHandle - 3.5
    val dUp: Double get() = upperHandle - 3.5
    val t2: Double get() = 2 * s.counterThickness
    val mw: Double get() = s.mirrorWidth
    val bd: Double get() = s.backDeduction
    val sdd: Double get() = s.shelfDepthDeduction
    val dwd: Double get() = s.doorWidthDeduction
    val gdd: Double get() = s.groundDoorHeightDeduction
    val udd: Double get() = s.upperDoorHeightDeduction
    val hph: Double get() = s.handleProfileHeight
    val drop: Double get() = s.chassisHandleDrop
    val thin: Double get() = s.routerThickness
    /** §١٨: القاطع الأفقي بعمق D − ٢٫٤ (نفس رف الأجهزة). */
    val INTERMEDIATE_DEPTH: Double get() = rr
    /** router_distance + router_thickness: بيقصّوا من كل رف وقاطع (دفعة ٣). */
    val rr: Double get() = s.routerDistance + s.routerThickness
    val overlap: Double get() = s.edgeOverlap
    val baseFull: Boolean get() = s.assemblyMethod == AppSettings.ASSEMBLY_BASE_FULL

    /** خصم المقبض من ارتفاع ضلفة الأرضي (§٦.٥): العادي مفيش خصم. */
    val lowerHandle: Double
        get() = if (s.handleType == AppSettings.HANDLE_REGULAR) 0.0 else hph

    /** خصم/زيادة المقبض في ضلفة العلوي (§٦.٥ و§٦.١٤). */
    val upperHandle: Double
        get() = when (s.handleType) {
            AppSettings.HANDLE_BUILT_IN -> hph
            AppSettings.HANDLE_HIDDEN_DROP -> -drop
            else -> 0.0
        }

    /** §٢٢.١: هـ في ضلف الدولاب = ٣٫٥ لو المقبض بيلت إن أو C/L، و٠ لو عادي. */
    val doorHandleDrop: Double
        get() = if (s.handleType == AppSettings.HANDLE_REGULAR) 0.0 else hph

    val ceilingDrop: Double
        get() = if (s.handleType == AppSettings.HANDLE_HIDDEN_CHASSIS) drop else 0.0

    // أكواد الشريط — نفس خريطة §٢.٧
    val baseCode: String get() = s.edgeMapGroundBase
    val wallBaseCode: String get() = s.edgeMapWallBase
    val sidesCode: String get() = s.edgeMapGroundSides
    val wallSidesCode: String get() = s.edgeMapWallSides
    val shelfCode: String get() = s.edgeMapShelf
    val doorCode: String get() = s.edgeMapDoor
    val frontMirrorCode: String get() = s.edgeMapFrontMirror
    val backMirrorCode: String get() = s.edgeMapBackMirror
    val drawerWidthCode: String get() = s.edgeMapDrawerWidth
    val drawerDepthCode: String get() = s.edgeMapDrawerDepth
    val fixedPartCode: String get() = s.edgeMapFixedPart
    val fillerCode: String get() = s.edgeMapFiller
    val installMirrorCode: String get() = s.edgeMapInstallationMirror
    val sideFlushCode: String get() = s.edgeMapDummySide

    // أكواد الأجزاء الجديدة — من edge_code في الـAPI (تحقق ٧:١٣). الحروف M مابتغيّرش الأمتار.
    /** قاطوع · قاطع عمودي · قاطع أفقي · قاطوع عمودي. */
    val partitionCode: String get() = "I"
    /** فاصل الأدراج الافقية (الـ٢ درج). */
    val dividerCode: String get() = "UM-يمين"
    /** جالسة الجزامة. */
    val shoeRailCode: String get() = "I"
    /** جالة التسريحة/الكومود — قطعة مختلفة عن جالسة الجزامة. */
    val vanityRailCode: String get() = "II"
    /** شرائح الجلسة/السوكلو. */
    val slatsCode: String get() = "II"
    /** جوانب التسريحة والأدراج الافقية: يمين وشمال بأكواد مختلفة. */
    val sideRightCode: String get() = "UM-يمين"
    val sideLeftCode: String get() = "UM-شمال"

    fun p(name: String, w: Double, h: Double, q: Int, edge: String = "", th: Double? = null): Part =
        Part(name, w, h, q, edge, th)

    /** عرض ضلفة الوحدة الثابتة (§٨.٧أ): ((W − fp − ٤) ÷ n) − dwd. */
    fun fixedDoorWidth(w: Double, fp: Double, n: Int): Double =
        (w - fp - PartsEngine.FIXED_DOOR_INNER) / n - dwd
}

/**
 * توجيه الأنواع الـ٢٢ اللي اتضافت في v2.10 (§١٣) لكل عائلة.
 * الأنواع القديمة باقية في [PartsEngine] زي ما هي.
 */
object Extended {

    fun parts(u: com.nova.kupecut.model.UnitSpec, s: AppSettings): List<Part> {
        val c = ExtendedCtx(s)
        return when (u.type) {
            "custom_drawers", "drawer_bottom_rail_built_in_oven", "drawer_built_in_oven",
            "drawers_bottom_rail", "ground_drawer_bottom_doors", "ground_drawer_side_doors",
            "tandem_drawers",
            "ground_three_door_divider", "one_small_16_two_large_bottom",
            "one_small_16_two_large_side",
            "three_turbo", "two_small_20_one_large_bottom", "two_small_20_one_large_side" ->
                GroundFamily.parts(u, c)

            "tall_drawers_bottom_appliances_doors_top", "tall_drawers_bottom_rail_top_doors",
            "tall_drawers_side_appliances_doors",
            "tall_drawers_side_doors_top", "tall_doors", "tall_doors_appliances", "tall_simple_doors",
            "tall_wooden_base" -> TallFamily.parts(u, c)

            "corner_l_ground", "corner_l_wall", "dressing_corner_l_shelves",
            "dressing_corner_l_side_shelves", "dressing_corner_straight_shelves" ->
                CornerFamily.parts(u, c)

            "wall_fixed_blakar", "wall_flip_glass_door", "wall_flip_top_doors_bottom",
            "wall_microwave", "wall_strainer", "wall_three_door_divider", "wall_tray" ->
                WallFamily.parts(u, c)

            "glass_side", "shoe_cabinet_doors", "shoe_cabinet_drawer_doors", "side_flush", "tv_screen_3_drawers", "tv_screen_doors" ->
                SpecialFamily.parts(u, c)

            "dressing_drawer_vanity_doors", "dressing_drawers_vanity", "dressing_horizontal_drawer",
            "dressing_horizontal_2_drawers", "dressing_wardrobe_drawers_inside",
            "dressing_wardrobe_four_equal_sections", "dressing_wardrobe_shelves",
            "dressing_wardrobe_shelves_drawers", "dressing_wardrobe_shelves_drawers_pants",
            "dressing_wardrobe_side_shelves", "dressing_wooden_plinth" -> DressingFamily.parts(u, c)

            else -> emptyList()
        }
    }
}
