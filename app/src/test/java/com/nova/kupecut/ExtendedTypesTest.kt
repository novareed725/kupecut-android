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
        drawerHeight = 20.0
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
        "dressing_wooden_plinth" to 3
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
                assertTrue("$type / ${p.name}: الارتفاع", p.height > 0)
                assertTrue("$type / ${p.name}: الكمية", p.qty > 0)
            }
        }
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
