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

    /** الأنواع المحسوبة فعليًا: الخمسة الأولى + نوعين الحوض (§١٢). */
    val supported: Set<String> = setOf(GROUND, GROUND_FIXED, SINK, SINK_FIXED, WALL, WALL_FIXED, DRAWERS)

    /** وحدة حوض / حوض ثابت: أرضي من غير ظهر ولا مرايا خلفية، بمرايا أمامية ٣ (§١٢.٣). */
    fun isSink(key: String): Boolean = key == SINK || key == SINK_FIXED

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

    /**
     * أقسام القايمة المنسدلة لاختيار النوع: عنوان القسم وبعده مفاتيحه بالترتيب.
     * الأنواع المحسوبة بس — الباقي بيتعرض في «باقي الأنواع» لحد ما يتأكد إضافته.
     */
    val pickerSections: List<Pair<String, List<String>>> = listOf(
        "وحدات علوية" to listOf(WALL, WALL_FIXED),
        "وحدات سفلية" to listOf(GROUND, GROUND_FIXED),
        "وحدات الحوض" to listOf(SINK, SINK_FIXED),
        "أدراج" to listOf(DRAWERS)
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

    fun hasShelves(key: String): Boolean = !noShelfTypes.contains(key)

    fun hasDoors(key: String): Boolean = !noDoorTypes.contains(key)

    /** الجزء الثابت: أي نوع فيه fixed أو dressing_drawers_vanity. */
    fun hasFixedPart(key: String): Boolean = key.contains("fixed") || key == "dressing_drawers_vanity"

    /** الأنواع اللي بتاخد عدد أدراج وارتفاع درج. */
    fun hasDrawers(key: String): Boolean = key == "drawers" || key == "drawers_bottom_rail" ||
        key == "custom_drawers" || key.contains("turbo") || key.contains("drawer")

    /** نوع الضلفة (مفصلي/قلاب) بيتعرض للعلوي في النسخة الأولى. */
    fun hasDoorTypeChoice(key: String): Boolean = key == WALL || key == WALL_FIXED
}
