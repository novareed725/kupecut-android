package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * عدد صفوف القطع لكل نوع لازم يساوي عمود «قطع» في §١٣ (جدول الجاهزية)،
 * على وحدة ١٠٠×٨٠×٦٠ برفين وضلفتين و٣ أدراج وجزء ثابت ٣٠.
 */
class ExtendedTypesTest {

    private val engine = PartsEngine(AppSettings())

    private fun unit(type: String) = UnitSpec(
        type = type,
        copies = 1,
        width = 100.0,
        height = 80.0,
        depth = 60.0,
        shelfCount = 2,
        doorCount = 2,
        fixedPart = 30.0,
        drawerCount = 3,
        drawerHeight = 20.0,
        ovenHeight = 0.0,
        microwaveHeight = 0.0,
        ventHeight = 0.0,
        flipHeight = 0.0,
        width2 = 85.0,
        depth2 = 45.0,
        shelfCount2 = 2,
        verticalCutDepth = 55.0,
        horizontalCutDepth = 52.0,
        drawerUnitCount = 1,
        fillerWidth = 8.0,
        verticalPartitionDepth = 50.0,
        verticalPartitionHeight = 100.0,
        horizontalPartitionDepth = 48.0,
        smallShelfWidth = 30.0,
        smallShelfCount = 2,
        largeShelfCount = 2,
        upperDoorHeight = 45.0
    )

    private val expectedRows = mapOf(
        "ground" to 8, "ground_fixed" to 11, "sink" to 6, "sink_fixed" to 9,
        "wall" to 7, "wall_fixed" to 10, "drawers" to 10, "drawers_bottom_rail" to 10,
        "ground_three_door_divider" to 8, "one_small_16_two_large_bottom" to 13,
        "one_small_16_two_large_side" to 13, "three_turbo" to 9,
        "two_small_20_one_large_bottom" to 13, "two_small_20_one_large_side" to 13,
        "tall_simple_doors" to 7, "tall_wooden_base" to 7,
        "wall_fixed_blakar" to 10, "wall_strainer" to 8, "wall_three_door_divider" to 9,
        "wall_tray" to 7, "glass_side" to 5, "shoe_cabinet_doors" to 8, "side_flush" to 1,
        "tv_screen_3_drawers" to 9, "tv_screen_doors" to 7,
        "dressing_drawers_vanity" to 10, "dressing_horizontal_2_drawers" to 10,
        "dressing_horizontal_drawer" to 9, "dressing_wardrobe_shelves" to 7,
        "dressing_wooden_plinth" to 3,
        // العائلة ١: ارتفاع الدرج (§١٦)
        "ground_drawer_side_doors" to 12, "ground_drawer_bottom_doors" to 12,
        "shoe_cabinet_drawer_doors" to 12, "tall_drawers_side_doors_top" to 12,
        "dressing_wardrobe_shelves_drawers" to 14, "dressing_drawer_vanity_doors" to 12,
        "dressing_wardrobe_drawers_inside" to 5,
        // العائلة ٢ (الأجهزة §١٧) والعائلة ٣ (القلاب §١٨)
        "tall_doors_appliances" to 10, "tall_drawers_side_appliances_doors" to 13,
        "tall_drawers_bottom_appliances_doors_top" to 13, "drawer_built_in_oven" to 9,
        "drawer_bottom_rail_built_in_oven" to 9, "wall_microwave" to 8,
        "wall_flip_top_doors_bottom" to 9, "wall_flip_glass_door" to 8,
        // العائلة ٤ (تقسيم الدولاب §١٩) والعائلة ٥ (الأركان §٢٠)
        "dressing_wardrobe_four_equal_sections" to 16, "dressing_wardrobe_side_shelves" to 10,
        "dressing_wardrobe_shelves_drawers_pants" to 16,
        "corner_l_ground" to 13, "corner_l_wall" to 10,
        "dressing_corner_l_shelves" to 11, "dressing_corner_straight_shelves" to 12,
        "dressing_corner_l_side_shelves" to 13,
        // آخر أربعة (§٢٢)
        "tall_doors" to 9, "tall_drawers_bottom_rail_top_doors" to 12,
        "tandem_drawers" to 15, "custom_drawers" to 16
    )

    /** مخرجات الموقع نفسها غير المنطقية والمسجّلة في §١٦.٨ — بتفضل زي ما هي بالتحذير بس. */
    private val siteQuirks = setOf(
        "tall_drawers_side_doors_top" to "وش الدرج",
        // §١٧.٧: الشفاط الافتراضي صفر، فالشريحة والضلفة السفلية ووش الدرج بيطلعوا سالبين
        "tall_doors_appliances" to "شفاط",
        "tall_doors_appliances" to "ضلفة سفلية",
        "tall_drawers_side_appliances_doors" to "وش الدرج",
        "tall_drawers_side_appliances_doors" to "لوح الشفاط",
        "tall_drawers_bottom_appliances_doors_top" to "وش الدرج",
        "tall_drawers_bottom_appliances_doors_top" to "لوح الشفاط",
        // §١٨: ارتفاع القلاب الافتراضي صفر فالقلاّب بيطلع −٣٫٥
        "wall_flip_top_doors_bottom" to "ضلفة قلاب",
        // §٢٢.١: الضلفة السفلية في tall_doors سالبة دايمًا (ب = ٠ على الموقع)
        "tall_doors" to "ضلفة سفلية",
        // §٢٢.٢: وش الدرج في النوع ده −٤ زي §١٦.٤
        "tall_drawers_bottom_rail_top_doors" to "وش الدرج"
    )

    @Test
    fun supportedTypesAreExactlyTheReadyOnes() {
        assertEquals(expectedRows.keys, UnitTypes.supported)
    }

    @Test
    fun rowCountsMatchTheSpec() {
        val bad = expectedRows.mapNotNull { (type, rows) ->
            val got = engine.parts(unit(type)).size
            if (got == rows) null else "$type: متوقع $rows وطلع $got"
        }
        assertTrue("صفوف مش مطابقة:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test
    fun everyPartHasPositiveSizeAndQty() {
        UnitTypes.supported.forEach { type ->
            engine.parts(unit(type)).forEach { p ->
                assertTrue("$type / ${p.name}: العرض", p.width > 0)
                if ((type to p.name) !in siteQuirks) assertTrue("$type / ${p.name}: الارتفاع", p.height > 0)
                assertTrue("$type / ${p.name}: الكمية", p.qty > 0)
            }
        }
    }

    /** §١٦.٩: نقطة التحقق المستقلة — W=110 · H=90 · D=65 · dh=18 · dc=4 · ٣ ضلف. */
    @Test
    fun familyOneCheckpointMatchesTheSite() {
        val u = UnitSpec(
            type = "ground_drawer_side_doors", copies = 1,
            width = 110.0, height = 90.0, depth = 65.0,
            shelfCount = 2, doorCount = 3, fixedPart = 0.0,
            drawerCount = 4, drawerHeight = 18.0
        )
        val parts = engine.parts(u).groupBy { it.name }
        fun check(name: String, w: Double, h: Double, qty: Int? = null) {
            val p = parts[name]?.firstOrNull() ?: throw AssertionError("مفيش قطعة اسمها $name")
            assertEquals("$name العرض", w, p.width, 0.01)
            assertEquals("$name الطول", h, p.height, 0.01)
            if (qty != null) assertEquals("$name العدد", qty, p.qty)
        }
        check("قاعدة", 65.0, 106.4, 1)
        check("مراية أمامية", 8.0, 106.4, 2)
        check("مراية خلفية", 8.0, 106.4, 1)
        check("جانب أيمن", 65.0, 90.0, 1)
        check("ظهر", 108.0, 88.0, 1)
        check("رف", 60.0, 106.4, 2)
        check("عرض الدرج", 13.0, 100.2)
        check("عمق الدرج", 13.0, 57.0)
        check("قاع درج", 101.8, 55.0, 1)
        check("وش الدرج", 109.5, 14.3, 1)
        check("ضلفة", 36.167, 67.7, 3)
    }

    /** عدد الأدراج مالوش أثر في الأرضي: نفس القطع بنفس الأعداد عند dc = ٢ و dc = ٤. */
    @Test
    fun groundDrawerTypesIgnoreDrawerCount() {
        listOf("ground_drawer_side_doors", "ground_drawer_bottom_doors", "shoe_cabinet_drawer_doors")
            .forEach { type ->
                val two = engine.parts(unit(type).copy(drawerCount = 2))
                val four = engine.parts(unit(type).copy(drawerCount = 4))
                assertEquals("$type: عدد الصفوف", two.size, four.size)
                assertEquals("$type: نفس القطع", two.toString(), four.toString())
                assertEquals("$type: عدد العارضتين", 2, two.first { p -> p.name == "عرض الدرج" || p.name == "عرض درج" }.qty)
            }
    }

    /** §١٧.٨: نقطة تحقق مستقلة — W=110 · H=210 · D=65 · فرن ٥٥ · ميكرو ٣٥ · شفاط ٧٥ · dc=4. */
    @Test
    fun appliancesCheckpointMatchesTheSite() {
        val u = UnitSpec(
            type = "tall_doors_appliances", copies = 1,
            width = 110.0, height = 210.0, depth = 65.0,
            shelfCount = 2, doorCount = 2, fixedPart = 0.0,
            drawerCount = 4, drawerHeight = 20.0,
            ovenHeight = 55.0, microwaveHeight = 35.0, ventHeight = 75.0
        )
        val parts = engine.parts(u).groupBy { it.name }
        fun check(name: String, w: Double, h: Double, qty: Int? = null) {
            val p = parts[name]?.firstOrNull() ?: throw AssertionError("مفيش قطعة اسمها $name")
            assertEquals("$name العرض", w, p.width, 0.01)
            assertEquals("$name الطول", h, p.height, 0.01)
            if (qty != null) assertEquals("$name العدد", qty, p.qty)
        }
        check("قاعدة", 65.0, 106.4, 1)
        check("رف جهاز", 62.6, 106.4, 3)
        check("شفاط", 109.5, 74.8, 1)
        check("ضلفة علوية", 54.5, 114.0, 2)
        check("ضلفة سفلية", 54.5, -79.5, 2)
    }

    @Test
    fun pickerSectionsCoverSupportedTypesOnce() {
        val keys = UnitTypes.pickerSections.flatMap { it.second }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(UnitTypes.supported, keys.toSet())
        UnitTypes.pickerSections.forEach { (title, list) ->
            assertTrue("قسم فاضي: $title", list.isNotEmpty())
        }
    }
}
