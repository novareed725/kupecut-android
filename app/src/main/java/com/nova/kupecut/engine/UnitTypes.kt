package com.nova.kupecut.engine

/**
 * قايمة أنواع الوحدات الـ٥٧ زي ما هي في الموقع (المفتاح، الاسم العربي، المجموعة).
 * المصدر: kupecut-add-unit-fields.json المرفق بوثيقة المواصفات.
 * النسخة الأولى بتحسب خمس أنواع بس؛ الباقي بيتعرض في القايمة كـ«قريبًا».
 */
data class UnitType(
    val key: String,
    val label: String,
    val group: String
)

object UnitTypes {

    const val GROUND = "ground"
    const val GROUND_FIXED = "ground_fixed"
    const val SINK = "sink"
    const val SINK_FIXED = "sink_fixed"
    const val WALL = "wall"
    const val WALL_FIXED = "wall_fixed"
    const val DRAWERS = "drawers"

    /** الأنواع الجديدة اللي اتضافت في v2.10 (§١٣) — معادلاتها في §٩ و§٩.١. */
    val extended: Set<String> = setOf(
        "ground_three_door_divider", "three_turbo", "one_small_16_two_large_side",
        "one_small_16_two_large_bottom", "two_small_20_one_large_side", "two_small_20_one_large_bottom",
        "tall_simple_doors", "tall_wooden_base",
        "wall_fixed_blakar", "wall_strainer", "wall_three_door_divider", "wall_tray",
        "side_flush", "glass_side", "shoe_cabinet_doors", "tv_screen_doors", "tv_screen_3_drawers",
        "dressing_wardrobe_shelves", "dressing_drawers_vanity", "dressing_horizontal_drawer",
        "dressing_horizontal_2_drawers", "dressing_wooden_plinth",
        // العائلة ١: ارتفاع الدرج (§١٦)
        "ground_drawer_side_doors", "ground_drawer_bottom_doors", "shoe_cabinet_drawer_doors",
        "tall_drawers_side_doors_top", "dressing_wardrobe_shelves_drawers",
        "dressing_drawer_vanity_doors", "dressing_wardrobe_drawers_inside",
        // العائلة ٢ (الأجهزة §١٧) والعائلة ٣ (القلاب §١٨)
        "tall_doors_appliances", "tall_drawers_side_appliances_doors",
        "tall_drawers_bottom_appliances_doors_top", "drawer_built_in_oven",
        "drawer_bottom_rail_built_in_oven", "wall_microwave",
        "wall_flip_top_doors_bottom", "wall_flip_glass_door",
        // العائلة ٤ (تقسيم الدولاب §١٩) والعائلة ٥ (الأركان §٢٠)
        "dressing_wardrobe_four_equal_sections", "dressing_wardrobe_side_shelves",
        "dressing_wardrobe_shelves_drawers_pants",
        "corner_l_ground", "corner_l_wall", "dressing_corner_l_shelves",
        "dressing_corner_straight_shelves", "dressing_corner_l_side_shelves"
    )

    /**
     * أقسام القايمة المنسدلة الستة زي الموقع بالظبط (§١٣.٣)، وكل قسم فيه الأنواع
     * المتاحة فيه بس. القسم الفاضي بيتشال — «دواليب ملابس» لسه مفيهاش نوع جاهز.
     */
    val pickerSections: List<Pair<String, List<String>>> = listOf(
        "وحدات أرضية" to listOf(
            GROUND, GROUND_FIXED, SINK, SINK_FIXED, DRAWERS, "drawers_bottom_rail",
            "ground_drawer_side_doors", "ground_drawer_bottom_doors",
            "drawer_built_in_oven", "drawer_bottom_rail_built_in_oven", "corner_l_ground",
            "tandem_drawers", "custom_drawers",
            "ground_three_door_divider", "three_turbo", "one_small_16_two_large_side",
            "one_small_16_two_large_bottom", "two_small_20_one_large_side", "two_small_20_one_large_bottom"
        ),
        "دواليب مطبخ" to listOf(
            "tall_simple_doors", "tall_wooden_base", "tall_drawers_side_doors_top",
            "tall_doors_appliances", "tall_drawers_side_appliances_doors",
            "tall_drawers_bottom_appliances_doors_top", "tall_doors",
            "tall_drawers_bottom_rail_top_doors", "wall_fixed_blakar"
        ),
        "وحدات علوية" to listOf(
            WALL, WALL_FIXED, "wall_strainer", "wall_three_door_divider", "wall_tray",
            "wall_microwave", "wall_flip_top_doors_bottom", "wall_flip_glass_door", "corner_l_wall"
        ),
        "وحدات خاصة" to listOf(
            "side_flush", "glass_side", "shoe_cabinet_doors", "shoe_cabinet_drawer_doors",
            "tv_screen_doors", "tv_screen_3_drawers"
        ),
        "وحدات الدريسينج" to listOf(
            "dressing_wardrobe_shelves", "dressing_wardrobe_shelves_drawers",
            "dressing_drawer_vanity_doors", "dressing_drawers_vanity", "dressing_horizontal_drawer",
            "dressing_horizontal_2_drawers", "dressing_wooden_plinth",
            "dressing_corner_l_shelves", "dressing_corner_straight_shelves",
            "dressing_corner_l_side_shelves"
        ),
        "دواليب ملابس" to listOf(
            "dressing_wardrobe_drawers_inside", "dressing_wardrobe_four_equal_sections",
            "dressing_wardrobe_side_shelves", "dressing_wardrobe_shelves_drawers_pants"
        )
    ).filter { it.second.isNotEmpty() }

    /** الأنواع المحسوبة فعليًا — من القايمة نفسها عشان مفيش نوع يظهر من غير حساب. */
    val supported: Set<String> = pickerSections.flatMap { it.second }.toSet()

    /** وحدة حوض / حوض ثابت: أرضي من غير ظهر ولا مرايا خلفية، بمرايا أمامية ٣ (§١٢.٣). */
    fun isSink(key: String): Boolean = key == SINK || key == SINK_FIXED

    /** الأنواع الجديدة اللي بتاخد عدد رفوف من المستخدم. */
    private val extendedShelfTypes = setOf(
        "tall_simple_doors", "wall_fixed_blakar", "wall_strainer", "wall_tray", "dressing_wardrobe_shelves",
        "wall_flip_top_doors_bottom", "dressing_wardrobe_four_equal_sections",
        "dressing_corner_l_shelves", "dressing_corner_straight_shelves",
        "dressing_corner_l_side_shelves", "corner_l_ground", "corner_l_wall"
    )

    /** الأنواع الجديدة اللي بتاخد عدد ضلف من المستخدم. */
    private val extendedDoorTypes = setOf(
        "tall_simple_doors", "tall_wooden_base", "wall_fixed_blakar", "wall_strainer", "wall_tray",
        "glass_side", "shoe_cabinet_doors", "tv_screen_doors", "tv_screen_3_drawers",
        "dressing_wardrobe_shelves", "ground_drawer_side_doors", "ground_drawer_bottom_doors",
        "shoe_cabinet_drawer_doors", "tall_drawers_side_doors_top",
        "dressing_wardrobe_shelves_drawers", "dressing_drawer_vanity_doors",
        "tall_doors_appliances", "tall_drawers_side_appliances_doors",
        "tall_drawers_bottom_appliances_doors_top", "wall_microwave", "wall_flip_top_doors_bottom"
    )

    /** الأنواع الجديدة اللي بتاخد عدد أدراج من المستخدم (الباقي عدده ثابت في الوثيقة). */
    private val extendedDrawerCountTypes = setOf(
        "dressing_drawers_vanity",
        // العائلة ١ (§١٦): عدد الأدراج بيأثر في التلاتة دول بس — في الأرضي مالوش أثر (تأكيد ٧:٤٨)
        "tall_drawers_side_doors_top", "dressing_wardrobe_shelves_drawers",
        "dressing_wardrobe_drawers_inside",
        "tall_drawers_side_appliances_doors", "tall_drawers_bottom_appliances_doors_top",
        "dressing_wardrobe_four_equal_sections", "dressing_wardrobe_shelves_drawers_pants",
        "tandem_drawers"
    )

    /** أركان (§٢٠): العرض ٢ والعمق ٢. */
    private val cornerTypes = setOf(
        "corner_l_ground", "corner_l_wall", "dressing_corner_l_shelves",
        "dressing_corner_straight_shelves", "dressing_corner_l_side_shelves"
    )

    private val divisionTypes = setOf("dressing_wardrobe_four_equal_sections")
    private val sideShelfTypes = setOf("dressing_wardrobe_side_shelves")
    private val shelfCount2Types = setOf("dressing_corner_straight_shelves")

    fun isCorner(key: String): Boolean = cornerTypes.contains(key)

    fun hasDivisionFields(key: String): Boolean = divisionTypes.contains(key)

    fun hasSideShelfFields(key: String): Boolean = sideShelfTypes.contains(key)

    fun hasShelfCount2(key: String): Boolean = shelfCount2Types.contains(key)

    /** §٢٢.٣ و§٢٢.٤: طول التاندوم، وحقول الأدراج المخصصة الخمسة. */
    fun hasTandemLength(key: String): Boolean = key == "tandem_drawers"

    fun hasCustomDrawerFields(key: String): Boolean = key == "custom_drawers"

    /** حقول الأجهزة والقلاب (§١٧ و§١٨): الفرن للفرن المدمج، الميكروويف للعلوي ميكرويف، والشفاط للدواليب. */
    private val ovenTypes = setOf("drawer_built_in_oven", "drawer_bottom_rail_built_in_oven")
    private val microwaveTypes = setOf("wall_microwave")
    private val ventTypes = setOf(
        "tall_doors_appliances", "tall_drawers_side_appliances_doors",
        "tall_drawers_bottom_appliances_doors_top"
    )
    private val flipHeightTypes = setOf("wall_flip_top_doors_bottom")

    fun hasOven(key: String): Boolean = ovenTypes.contains(key)

    fun hasMicrowave(key: String): Boolean = microwaveTypes.contains(key)

    fun hasVent(key: String): Boolean = ventTypes.contains(key)

    fun hasFlipHeight(key: String): Boolean = flipHeightTypes.contains(key)

    /** العائلة ١ (§١٦): معادلاتها بارامترية في ارتفاع الدرج، فالحقل بيظهر لها. */
    private val drawerHeightTypes = setOf(
        "ground_drawer_side_doors", "ground_drawer_bottom_doors", "shoe_cabinet_drawer_doors",
        "tall_drawers_side_doors_top", "dressing_wardrobe_shelves_drawers",
        "dressing_drawer_vanity_doors", "dressing_wardrobe_drawers_inside",
        // العائلة ٢ (الأجهزة §١٧) والعائلة ٣ (القلاب §١٨)
        "tall_doors_appliances", "tall_drawers_side_appliances_doors",
        "tall_drawers_bottom_appliances_doors_top", "drawer_built_in_oven",
        "drawer_bottom_rail_built_in_oven", "wall_microwave",
        "wall_flip_top_doors_bottom", "wall_flip_glass_door",
        // العائلة ٤ (تقسيم الدولاب §١٩) والعائلة ٥ (الأركان §٢٠)
        "dressing_wardrobe_four_equal_sections", "dressing_wardrobe_side_shelves",
        "dressing_wardrobe_shelves_drawers_pants",
        "corner_l_ground", "corner_l_wall", "dressing_corner_l_shelves",
        "dressing_corner_straight_shelves", "dressing_corner_l_side_shelves"
    )

    /**
     * ارتفاع الدرج إعداد للأنواع القديمة، وبارامتر للعائلة ١؛ باقي الأنواع الجديدة
     * ارتفاعاتها ثابتة في §٩.
     */
    fun usesDrawerHeight(key: String): Boolean =
        if (drawerHeightTypes.contains(key)) true
        else !extended.contains(key)

    /**
     * حقل «ارتفاع الدرج» يظهر بس للأنواع اللي فيها أدراج فعلًا، أو اللي معادلاتها
     * بارامترية في ارتفاع الدرج (العائلة ١). الوحدة اللي مالهاش أدراج مالهاش الحقل.
     */
    fun showsDrawerHeight(key: String): Boolean =
        hasDrawers(key) || drawerHeightTypes.contains(key)

    /**
     * أعداد ثابتة للأنواع اللي تركيبتها معروفة (ضلف/أدراج) عشان الرسمة والملخص
     * يبانوا صح من غير ما المستخدم يدخلها: (رفوف، ضلف، أدراج).
     */
    fun fixedCounts(key: String): Triple<Int, Int, Int>? = when (key) {
        "ground_three_door_divider" -> Triple(0, 3, 0)
        "wall_three_door_divider" -> Triple(0, 3, 0)
        "tv_screen_doors" -> Triple(0, 2, 0)
        "tv_screen_3_drawers" -> Triple(0, 2, 3)
        "dressing_horizontal_drawer" -> Triple(0, 0, 1)
        "dressing_horizontal_2_drawers" -> Triple(0, 0, 2)
        else -> null
    }

    val all: List<UnitType> = listOf(
        UnitType("ground", "خزانة سفلية", "وحدات أرضية"),
        UnitType("sink", "وحدة حوض", "وحدات أرضية"),
        UnitType("ground_fixed", "ارضي ثابت", "وحدات أرضية"),
        UnitType("sink_fixed", "حوض ثابت", "وحدات أرضية"),
        UnitType("drawers", "ادراج", "وحدات أرضية"),
        UnitType("drawers_bottom_rail", "ادراج م سفلية", "وحدات أرضية"),
        UnitType("ground_three_door_divider", "ارضي بها قاطع 3 ضلف", "وحدات أرضية"),
        UnitType("corner_l_ground", "ركنه L ارضي", "وحدات أرضية"),
        UnitType("ground_drawer_side_doors", "وحدة درج م جانبية + ضلف", "وحدات أرضية"),
        UnitType("ground_drawer_bottom_doors", "وحدة درج م سفلية + ضلف", "وحدات أرضية"),
        UnitType("tandem_drawers", "ادراج تاندوم", "وحدات أرضية"),
        UnitType("three_turbo", "وحدة 3 تربو", "وحدات أرضية"),
        UnitType("custom_drawers", "ادراج مخصصة", "وحدات أرضية"),
        UnitType("drawer_built_in_oven", "وحدة فرن + درج م جانبية", "وحدات أرضية"),
        UnitType("drawer_bottom_rail_built_in_oven", "وحدة فرن + درج م سفلية", "وحدات أرضية"),
        UnitType("two_small_20_one_large_side", "2درج صغير20سم + درج كبير م جانبية", "وحدات أرضية"),
        UnitType("two_small_20_one_large_bottom", "2 درج صغير 60 سم + درج كبير م سفلية", "وحدات أرضية"),
        UnitType("one_small_16_two_large_side", "درج صغير 16 سم + 2 درج كبير م جانبية", "وحدات أرضية"),
        UnitType("one_small_16_two_large_bottom", "درج صغير 16 سم + 2 درج كبير م سفلية", "وحدات أرضية"),
        UnitType("tall_doors", "دولاب ضلف", "دواليب مطبخ"),
        UnitType("tall_simple_doors", "دولاب ضلف طويلة", "دواليب مطبخ"),
        UnitType("tall_doors_appliances", "دولاب ضلف + اجهزة", "دواليب مطبخ"),
        UnitType("tall_drawers_side_doors_top", "دولاب ادراج م جانبية + ضلف علوية", "دواليب مطبخ"),
        UnitType("tall_drawers_bottom_rail_top_doors", "دولاب ادراج م سفلية + ضلف علوية", "دواليب مطبخ"),
        UnitType("tall_drawers_side_appliances_doors", "دولاب ادراج جانبية + اجهزة + ضلف علوية", "دواليب مطبخ"),
        UnitType("tall_drawers_bottom_appliances_doors_top", "دولاب ادراج م سفلية + اجهزة + ضلف علوية", "دواليب مطبخ"),
        UnitType("tall_wooden_base", "بلاكار قاعدة خشبية", "دواليب مطبخ"),
        UnitType("wall_fixed_blakar", "بلاكار ثابت", "دواليب مطبخ"),
        UnitType("wall", "علوي ضلف", "وحدات علوية"),
        UnitType("wall_fixed", "علوي ثابت", "وحدات علوية"),
        UnitType("wall_flip_top_doors_bottom", "علوي قلاب + ضلف", "وحدات علوية"),
        UnitType("wall_flip_glass_door", "علوي قلاب ضلفة زجاج و ضلفة", "وحدات علوية"),
        UnitType("wall_strainer", "صفاية / مطبقية", "وحدات علوية"),
        UnitType("wall_microwave", "علوي ميكرويف", "وحدات علوية"),
        UnitType("corner_l_wall", "علوي L ركنة", "وحدات علوية"),
        UnitType("wall_tray", "وحدة صواني علوية", "وحدات علوية"),
        UnitType("wall_three_door_divider", "علوي بها قاطع 3 ضلف", "وحدات علوية"),
        UnitType("side_flush", "جنب لطش", "وحدات خاصة (Special)"),
        UnitType("glass_side", "وحدة زجاج من الجنب", "وحدات خاصة (Special)"),
        UnitType("shoe_cabinet_doors", "جزامة ضلف", "وحدات خاصة (Special)"),
        UnitType("shoe_cabinet_drawer_doors", "جزامة درج + ضلف", "وحدات خاصة (Special)"),
        UnitType("tv_screen_doors", "وحدة شاشة ضلف", "وحدات خاصة (Special)"),
        UnitType("tv_screen_3_drawers", "وحدة شاشة ٣ ادراج", "وحدات خاصة (Special)"),
        UnitType("dressing_wardrobe_shelves", "دولاب ارفف", "وحدات الدريسينج"),
        UnitType("dressing_wardrobe_shelves_drawers", "دولاب ارفف + ادراج", "وحدات الدريسينج"),
        UnitType("dressing_wardrobe_shelves_drawers_pants", "دولاب ارفف + ادراج + درج بناطيل", "وحدات الدريسينج"),
        UnitType("dressing_corner_l_shelves", "ارفف L ركنة دريسنج شكل L", "وحدات الدريسينج"),
        UnitType("dressing_corner_straight_shelves", "ركنة دريسنج ارفف عدله", "وحدات الدريسينج"),
        UnitType("dressing_corner_l_side_shelves", "رفوف L ركنة دريسنج جانبية", "وحدات الدريسينج"),
        UnitType("dressing_drawer_vanity_doors", "درج + تسريحة/كمود ضلف", "وحدات الدريسينج"),
        UnitType("dressing_drawers_vanity", "ادراج ( تسريحة / كومود )", "وحدات الدريسينج"),
        UnitType("dressing_horizontal_drawer", "ادراج افقية درج واحد", "وحدات الدريسينج"),
        UnitType("dressing_horizontal_2_drawers", "ادراج افقية 2 درج", "وحدات الدريسينج"),
        UnitType("dressing_wooden_plinth", "جلسة / سوكلو خشب", "وحدات الدريسينج"),
        UnitType("dressing_wardrobe_four_equal_sections", "دولاب 4 أجزاء متساوية", "دواليب ملابس"),
        UnitType("dressing_wardrobe_side_shelves", "دولاب أرفف جانبية", "دواليب ملابس"),
        UnitType("dressing_wardrobe_drawers_inside", "أدراج داخل دولاب", "دواليب ملابس")
    )

    fun byKey(key: String): UnitType? = all.firstOrNull { it.key == key }

    fun labelOf(key: String): String = byKey(key)?.label ?: key

    fun isSupported(key: String): Boolean = supported.contains(key)

    /** هل النوع ده فيه عدد رفوف؟ (الأنواع اللي مالهاش رفوف في الموقع) */
    val noShelfTypes: Set<String> = setOf(
        "side_flush", "drawers", "drawers_bottom_rail", "tandem_drawers", "three_turbo",
        "dressing_horizontal_drawer", "dressing_horizontal_2_drawers",
        "dressing_drawers_vanity", "dressing_wardrobe_drawers_inside"
    )

    val noDoorTypes: Set<String> = noShelfTypes + setOf("dressing_wooden_plinth")

    fun hasShelves(key: String): Boolean =
        if (extended.contains(key)) extendedShelfTypes.contains(key) else !noShelfTypes.contains(key)

    fun hasDoors(key: String): Boolean =
        if (extended.contains(key)) extendedDoorTypes.contains(key) else !noDoorTypes.contains(key)

    /** الجزء الثابت: أي نوع فيه fixed أو dressing_drawers_vanity. */
    fun hasFixedPart(key: String): Boolean =
        if (extended.contains(key)) key == "wall_fixed_blakar"
        else key.contains("fixed") || key == "dressing_drawers_vanity"

    /** الأنواع اللي بتاخد عدد أدراج وارتفاع درج. */
    fun hasDrawers(key: String): Boolean =
        if (extended.contains(key)) extendedDrawerCountTypes.contains(key)
        else key == "drawers" || key == "drawers_bottom_rail" ||
            key == "custom_drawers" || key.contains("turbo") || key.contains("drawer")

    /** نوع الضلفة (مفصلي/قلاب) بيتعرض للعلوي في النسخة الأولى. */
    fun hasDoorTypeChoice(key: String): Boolean = key == WALL || key == WALL_FIXED
}
