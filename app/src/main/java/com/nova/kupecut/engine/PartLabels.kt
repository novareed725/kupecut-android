package com.nova.kupecut.engine

/**
 * أسماء القطع زي ما الموقع بيرجّعها بالحرف (خريطة `api_name → arabic_label`
 * من `kupecut-part-names-*.csv` + الأسماء الخام في الركنات).
 * المحرّك بيسمّي القطع بأسماء مفهومة، والواجهة والمقارنة لازم تشوف اسم الموقع.
 */
object PartLabels {

    /** أسماء مشتركة بين كل الأنواع. */
    private val common = mapOf(
        "مراية تركيب" to "مرايا تجميع",
        "الجزء الثابت" to "جزء ثابت",
        "حشوة" to "فيلر",
    )

    /** وش الدرج: الموقع بيسميه «وجه الدرج» في معظم الأنواع و«وش درج» في أنواع الأدراج الطويلة. */
    private val face = listOf(
        "drawers", "drawers_bottom_rail", "ground_drawer_bottom_doors", "ground_drawer_side_doors",
        "dressing_wardrobe_drawers_inside", "dressing_drawers_vanity", "dressing_horizontal_drawer",
        "dressing_horizontal_2_drawers", "dressing_wardrobe_shelves_drawers",
        "dressing_wardrobe_four_equal_sections", "dressing_drawer_vanity_doors",
    ).associateWith { mapOf("وش الدرج" to "وجه الدرج") }

    private val rawFace = listOf(
        "drawer_built_in_oven", "drawer_bottom_rail_built_in_oven",
        "tall_drawers_bottom_rail_top_doors", "tall_drawers_side_appliances_doors",
    ).associateWith { mapOf("وش الدرج" to "وش درج") }

    /** النوعين دول الموقع بيسمي الوش فيهم «وجه الدرج» زي باقي الأنواع. */
    private val faceTall = listOf(
        "tall_drawers_bottom_appliances_doors_top", "tall_drawers_side_doors_top",
    ).associateWith { mapOf("وش الدرج" to "وجه الدرج") }

    /** البرنيطة بدل السقف في الدولاب الطويل والقلاب، وجوانب بأسماء الموقع. */
    private val tallish = listOf(
        "tall_doors", "tall_doors_appliances", "tall_drawers_bottom_appliances_doors_top",
        "tall_drawers_bottom_rail_top_doors", "tall_drawers_side_appliances_doors", "tall_drawers_side_doors_top",
        "wall_flip_top_doors_bottom", "wall_flip_glass_door",
    ).associateWith { mapOf("سقف" to "برنيطة") }

    private val map: Map<String, Map<String, String>> = buildMap {
        fun merge(src: Map<String, Map<String, String>>) {
            src.forEach { (type, m) -> put(type, (get(type) ?: emptyMap()) + m) }
        }
        merge(face); merge(rawFace); merge(faceTall); merge(tallish)
        fun set(type: String, vararg pairs: Pair<String, String>) {
            put(type, (get(type) ?: emptyMap()) + pairs.toMap())
        }
        set("tall_doors_appliances",
            "جانب أيمن" to "الجنب 1", "جانب أيسر" to "الجنب 2", "شفاط" to "هوايه",
            "ضلفة علوية" to "ضلفة علوية مفصلي")
        set("tall_drawers_bottom_appliances_doors_top", "لوح الشفاط" to "هوايه",
            "ضلفة علوية" to "ضلفة علوية مفصلي", "رف وسط" to "رف اضافي", "رف جهاز" to "رف اضافي")
        set("tall_drawers_side_appliances_doors", "رف جهاز" to "رف اضافي", "لوح الشفاط" to "هوايه", "ضلفة علوية" to "ضلفة علوية مفصلي")
        set("tall_drawers_bottom_rail_top_doors", "رف جهاز" to "رف اضافي", "رف وسط" to "رف اضافي", "ضلفة علوية" to "ضلفة علوية مفصلي")
        set("tall_drawers_side_doors_top", "رف جهاز" to "رف اضافي", "رف وسط" to "رف اضافي", "ضلفة علوية" to "ضلفة علوية مفصلي")
        set("wall_microwave", "رف الميكروويف" to "رف ميكرويف")
        set("wall", "ضلفة" to "ضلفة مفصلي")
        set("dressing_wooden_plinth", "وش وظهر" to "ظهر")
        set("dressing_wardrobe_side_shelves", "ضلفة سفلية" to "ضلف سفلية")
        set("dressing_wardrobe_shelves_drawers",
            "رف الدرج" to "برنيطة ادراج", "جانب الدرج" to "جانب درج")
        set("dressing_wardrobe_shelves_drawers_pants",
            "رف الدرج" to "برنيطة ادراج", "جانب الدرج" to "جانب درج",
            "عرض الدرج" to "عرض شماعة بناطيل", "عمق الدرج" to "عمق شماعة بناطيل")
        set("dressing_wardrobe_four_equal_sections", "رف الدرج" to "برنيطة ادراج", "جانب الدرج" to "جانب وحدة الأدراج")
        listOf("dressing_drawer_vanity_doors", "dressing_drawers_vanity", "dressing_horizontal_drawer",
            "dressing_horizontal_2_drawers").forEach {
            set(it, "جانب أيمن" to "جوانب أرضي", "جانب أيسر" to "جوانب أرضي")
        }
        set("dressing_drawer_vanity_doors", "قاعدة علوية" to "قاعدة / برنيطة علوية")
        set("corner_l_wall",
            "قاعدة" to "قاعده ركنه", "سقف" to "برنيطة ركنة", "جانب ١" to "الجنب 1", "جانب ٢" to "الجنب 2",
            "ظهر ١" to "ظهر 1", "ظهر ٢" to "ظهر 2", "ضلفة ١" to "باب 1", "ضلفة ٢" to "باب 2",
            "مراية تركيب" to "مراية تجميع", "رف" to "رف ركنه")
        set("corner_l_ground",
            "ظهر ١" to "back_panel_1", "ظهر ٢" to "back_panel_2",
            "مراية خلفية عارضة ١" to "مرايات الركنة 1", "مراية خلفية عارضة ٢" to "مرايات الركنة 2",
            "مراية أمامية ١" to "front_mirror_1", "مراية أمامية ٢" to "front_mirror_2",
            "ضلفة ركنة ١" to "ضلفة 1", "ضلفة ركنة ٢" to "ضلفة 2")
        listOf("dressing_corner_l_shelves", "dressing_corner_l_side_shelves",
            "dressing_corner_straight_shelves").forEach {
            set(it, "ظهر ١" to "ظهر", "ظهر ٢" to "ظهر", "مراية خلفية ١" to "مراية خلفية",
                "مراية خلفية ٢" to "مراية خلفية", "ضلفة ١" to "ضلفة", "ضلفة ٢" to "ضلفة",
                "رف ١" to "رف", "رف ٢" to "رف", "جانب داخلي" to "جنب داخلي")
        }
        set("custom_drawers", "عمق درج 1" to "طول درج 1", "عمق درج 2" to "طول درج 2", "عمق درج 3" to "طول درج 3")
        listOf("one_small_16_two_large_bottom", "two_small_20_one_large_bottom", "three_turbo").forEach {
            set(it, "مرايا خلفية (عارضة)" to "مرايات الركنة")
        }
        set("one_small_16_two_large_side", "مراية أمامية" to "مرايات الركنة")
        listOf("drawer_built_in_oven", "drawer_bottom_rail_built_in_oven").forEach {
            set(it, "مراية أمامية" to "مرايا أمامية (عارضة)", "مراية خلفية" to "مرايات الركنة")
        }
    }

    fun label(type: String, name: String): String =
        map[type]?.get(name) ?: common[name] ?: name
}
