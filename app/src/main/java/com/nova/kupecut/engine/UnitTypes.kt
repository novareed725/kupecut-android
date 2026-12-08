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
        "dressing_horizontal_2_drawers", "dressing_wooden_plinth"
    )

    /**
     * أقسام القايمة المنسدلة الستة زي الموقع بالظبط (§١٣.٣)، وكل قسم فيه الأنواع
     * المتاحة فيه بس. القسم الفاضي بيتشال — «دواليب ملابس» لسه مفيهاش نوع جاهز.
     */
    val pickerSections: List<Pair<String, List<String>>> = listOf(
        "وحدات أرضية" to listOf(
            GROUND, GROUND_FIXED, SINK, SINK_FIXED, DRAWERS,
            "ground_three_door_divider", "three_turbo", "one_small_16_two_large_side",
            "one_small_16_two_large_bottom", "two_small_20_one_large_side", "two_small_20_one_large_bottom"
        ),
        "دواليب مطبخ" to listOf("tall_simple_doors", "tall_wooden_base", "wall_fixed_blakar"),
        "وحدات علوية" to listOf(WALL, WALL_FIXED, "wall_strainer", "wall_three_door_divider", "wall_tray"),
        "وحدات خاصة" to listOf(
            "side_flush", "glass_side", "shoe_cabinet_doors", "tv_screen_doors", "tv_screen_3_drawers"
        ),
        "وحدات الدريسينج" to listOf(
            "dressing_wardrobe_shelves", "dressing_drawers_vanity", "dressing_horizontal_drawer",
            "dressing_horizontal_2_drawers", "dressing_wooden_plinth"
        ),
        "دواليب ملابس" to emptyList()
    ).filter { it.second.isNotEmpty() }

    /** الأنواع المحسوبة فعليًا — من القايمة نفسها عشان مفيش نوع يظهر من غير حساب. */
    val supported: Set<String> = pickerSections.flatMap { it.second }.toSet()

    /** وحدة حوض / حوض ثابت: أرضي من غير ظهر ولا مرايا خلفية، بمرايا أمامية ٣ (§١٢.٣). */
    fun isSink(key: String): Boolean = key == SINK || key == SINK_FIXED

    /** الأنواع الجديدة اللي بتاخد عدد رفوف من المستخدم. */
    private val extendedShelfTypes = setOf(
        "tall_simple_doors", "wall_fixed_blakar", "wall_strainer", "wall_tray", "dressing_wardrobe_shelves"
    )

    /** الأنواع الجديدة اللي بتاخد عدد ضلف من المستخدم. */
    private val extendedDoorTypes = setOf(
        "tall_simple_doors", "tall_wooden_base", "wall_fixed_blakar", "wall_strainer", "wall_tray",
        "glass_side", "shoe_cabinet_doors", "tv_screen_doors", "tv_screen_3_drawers",
        "dressing_wardrobe_shelves"
    )

    /** الأنواع الجديدة اللي بتاخد عدد أدراج من المستخدم (الباقي عدده ثابت في الوثيقة). */
    private val extendedDrawerCountTypes = setOf("dressing_drawers_vanity")

    /** ارتفاع الدرج إعداد للأنواع القديمة بس؛ الجديدة ارتفاعاتها ثابتة في §٩. */
    fun usesDrawerHeight(key: String): Boolean = !extended.contains(key)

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
