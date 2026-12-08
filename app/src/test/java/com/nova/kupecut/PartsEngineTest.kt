package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * الحالات الخمس اللي اتطلبت للمطابقة مع الموقع (وثيقة المواصفات §٨).
 * كل الأرقام المتوقعة متحققة من POST /units/calculate على حساب إبراهيم.
 */
class PartsEngineTest {

    private val defaults = AppSettings()

    private fun fmt(v: Double): String {
        val r = Math.round(v * 100.0) / 100.0
        return if (r == Math.floor(r)) r.toLong().toString() else String.format(Locale.US, "%.2f", r)
    }

    private fun dump(title: String, parts: List<Part>) {
        println("=== $title")
        parts.forEach { p ->
            println("  ${p.name} | ${fmt(p.width)} × ${fmt(p.height)} | كمية ${p.qty} | شريط ${p.edge}")
        }
    }

    private fun find(parts: List<Part>, name: String): Part =
        parts.firstOrNull { it.name == name } ?: throw AssertionError("مفيش جزء اسمه $name")

    private fun assertPart(parts: List<Part>, name: String, width: Double, height: Double, qty: Int) {
        val p = find(parts, name)
        assertEquals("عرض $name", width, p.width, 0.0001)
        assertEquals("ارتفاع $name", height, p.height, 0.0001)
        assertEquals("كمية $name", qty, p.qty)
    }

    @Test
    fun case1_ground_100_80_60() {
        val u = UnitSpec(type = "ground", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2)
        val parts = PartsEngine(defaults).parts(u)
        dump("١) خزانة سفلية ١٠٠×٨٠×٦٠ — رفان، ضلفتين", parts)
        assertPart(parts, "قاعدة", 60.0, 96.4, 1)
        assertPart(parts, "مراية أمامية", 8.0, 96.4, 1)
        assertPart(parts, "مراية خلفية", 8.0, 96.4, 1)
        assertPart(parts, "جانب أيمن", 60.0, 80.0, 1)
        assertPart(parts, "جانب أيسر", 60.0, 80.0, 1)
        assertPart(parts, "رف", 55.0, 96.4, 2)
        assertPart(parts, "ظهر", 98.0, 78.0, 1)
        assertPart(parts, "ضلفة", 49.5, 76.0, 2)
    }

    @Test
    fun case2_ground_90_90_60_full_base() {
        val s = defaults.copyWith()
        s.assemblyMethod = AppSettings.ASSEMBLY_BASE_FULL
        val u = UnitSpec(type = "ground", width = 90.0, height = 90.0, depth = 60.0, shelfCount = 2, doorCount = 2)
        val parts = PartsEngine(s).parts(u)
        dump("٢) سفلية ٩٠×٩٠×٦٠ — قاعدة كاملة", parts)
        assertPart(parts, "قاعدة", 60.0, 90.0, 1)
        assertPart(parts, "جانب أيمن", 60.0, 88.2, 1)
        assertPart(parts, "مراية أمامية", 8.0, 86.4, 1)
        assertPart(parts, "رف", 55.0, 86.4, 2)
        assertPart(parts, "ظهر", 88.0, 88.0, 1)
        assertPart(parts, "ضلفة", 44.5, 86.0, 2)
    }

    @Test
    fun case3_wall_70_70_35() {
        val u = UnitSpec(type = "wall", width = 70.0, height = 70.0, depth = 35.0, shelfCount = 2, doorCount = 2)
        val parts = PartsEngine(defaults).parts(u)
        dump("٣) علوي ٧٠×٧٠×٣٥ — ضلفتين", parts)
        assertPart(parts, "قاعدة", 35.0, 66.4, 1)
        assertPart(parts, "برنيطة", 35.0, 66.4, 1)
        assertPart(parts, "جانب أيمن", 35.0, 70.0, 1)
        assertPart(parts, "رف", 30.0, 66.4, 2)
        assertPart(parts, "ظهر", 68.0, 68.0, 1)
        assertPart(parts, "ضلفة", 34.5, 66.5, 2)
    }

    @Test
    fun case4_wall_flip_70_70_35() {
        val u = UnitSpec(type = "wall", width = 70.0, height = 70.0, depth = 35.0, shelfCount = 2, doorCount = 2, doorType = "flip")
        val parts = PartsEngine(defaults).parts(u)
        dump("٤) علوي ٧٠×٧٠×٣٥ — ضلفة قلاب", parts)
        assertPart(parts, "ضلفة قلاب", 34.5, 66.5, 2)
        assertTrue("القلاب مالوش ضلفة مفصلي", parts.none { it.name == "ضلفة" })
    }

    @Test
    fun case5_drawers_100_80_60() {
        val u = UnitSpec(type = "drawers", width = 100.0, height = 80.0, depth = 60.0, drawerCount = 3, drawerHeight = 20.0)
        val parts = PartsEngine(defaults).parts(u)
        dump("٥) وحدة أدراج ١٠٠×٨٠×٦٠ — ٣ أدراج", parts)
        assertPart(parts, "قاعدة", 60.0, 96.4, 1)
        assertPart(parts, "عرض الدرج", 20.0, 90.2, 6)
        assertPart(parts, "عمق الدرج", 20.0, 52.0, 6)
        assertPart(parts, "قاع درج", 91.8, 50.0, 3)
        assertPart(parts, "وش الدرج", 99.5, 22.6667, 3)
    }

    @Test
    fun case6_ground_fixed_100_80_60() {
        val u = UnitSpec(type = "ground_fixed", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2, fixedPart = 30.0)
        val parts = PartsEngine(defaults).parts(u)
        dump("٦) أرضي ثابت ١٠٠×٨٠×٦٠ — الجزء الثابت ٣٠", parts)
        assertPart(parts, "مراية تركيب", 8.0, 76.4, 1)
        assertPart(parts, "الجزء الثابت", 25.5, 80.0, 1)
        assertPart(parts, "حشوة", 8.0, 76.5, 2)
        assertPart(parts, "ضلفة", 32.5, 76.0, 2)
    }

    @Test
    fun case7_wall_fixed_100_70_35() {
        val u = UnitSpec(type = "wall_fixed", width = 100.0, height = 70.0, depth = 35.0, shelfCount = 2, doorCount = 2, fixedPart = 30.0)
        val parts = PartsEngine(defaults).parts(u)
        dump("٧) علوي ثابت ١٠٠×٧٠×٣٥ — الجزء الثابت ٣٠", parts)
        assertPart(parts, "مراية تركيب", 8.0, 66.4, 1)
        assertPart(parts, "الجزء الثابت", 25.5, 70.0, 1)
        assertPart(parts, "حشوة", 8.0, 66.5, 2)
        assertPart(parts, "ضلفة", 32.5, 66.5, 2)
    }

    @Test
    fun case8_fixed_door_single_and_other_deduction() {
        val one = UnitSpec(type = "ground_fixed", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 1, fixedPart = 30.0)
        val p1 = PartsEngine(defaults).parts(one)
        dump("٨أ) أرضي ثابت — ضلفة واحدة، خصم ٠٫٥", p1)
        assertPart(p1, "ضلفة", 65.5, 76.0, 1)

        val s = defaults.copyWith()
        s.doorWidthDeduction = 1.0
        val two = UnitSpec(type = "ground_fixed", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2, fixedPart = 30.0)
        val p2 = PartsEngine(s).parts(two)
        dump("٨ب) أرضي ثابت — ضلفتين، خصم ١٫٠", p2)
        assertPart(p2, "ضلفة", 32.0, 76.0, 2)
    }

    @Test
    fun case9_regular_handle() {
        val s = defaults.copyWith()
        s.handleType = AppSettings.HANDLE_REGULAR
        val g = PartsEngine(s).parts(UnitSpec(type = "ground", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2))
        dump("٩أ) أرضي — مقبض عادي", g)
        assertPart(g, "ضلفة", 49.5, 79.5, 2)

        val d = PartsEngine(s).parts(UnitSpec(type = "drawers", width = 100.0, height = 80.0, depth = 60.0, drawerCount = 3, drawerHeight = 20.0))
        dump("٩ب) أدراج — مقبض عادي", d)
        assertPart(d, "وش الدرج", 99.5, 26.1667, 3)

        val gf = PartsEngine(s).parts(UnitSpec(type = "ground_fixed", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2, fixedPart = 30.0))
        dump("٩ج) أرضي ثابت — مقبض عادي", gf)
        assertPart(gf, "حشوة", 8.0, 80.0, 2)
        assertPart(gf, "ضلفة", 32.5, 79.5, 2)
        assertPart(gf, "الجزء الثابت", 25.5, 80.0, 1)
    }

    @Test
    fun case10_counter_thickness_175() {
        val s = defaults.copyWith()
        s.counterThickness = 1.75
        val d = PartsEngine(s).parts(UnitSpec(type = "drawers", width = 100.0, height = 80.0, depth = 60.0, drawerCount = 3, drawerHeight = 20.0))
        dump("١٠) أدراج — سمك ١٫٧٥", d)
        assertPart(d, "قاع درج", 91.9, 50.0, 3)
        assertPart(d, "عرض الدرج", 20.0, 90.4, 6)
        assertPart(d, "قاعدة", 60.0, 96.5, 1)
    }

    @Test
    fun case11_handle_profile_height_does_not_move_fixed_part() {
        val s = defaults.copyWith()
        s.handleProfileHeight = 5.0
        val gf = PartsEngine(s).parts(UnitSpec(type = "ground_fixed", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2, fixedPart = 30.0))
        dump("١١) أرضي ثابت - قطاع المقبض ٥", gf)
        assertPart(gf, "الجزء الثابت", 25.5, 80.0, 1)
        assertPart(gf, "ضلفة", 32.5, 74.5, 2)
        assertPart(gf, "حشوة", 8.0, 75.0, 2)
    }

    @Test
    fun case12_wall_handle_variants() {
        val u = UnitSpec(type = "wall", width = 70.0, height = 70.0, depth = 35.0, shelfCount = 2, doorCount = 2)
        val chassis = defaults.copyWith().apply { handleType = AppSettings.HANDLE_HIDDEN_CHASSIS }
        val p1 = PartsEngine(chassis).parts(u)
        dump("١٢أ) علوي - C/L شاسيه", p1)
        assertPart(p1, "ضلفة", 34.5, 70.0, 2)
        assertPart(p1, "برنيطة", 34.0, 66.4, 1)

        val drop = defaults.copyWith().apply { handleType = AppSettings.HANDLE_HIDDEN_DROP }
        val p2 = PartsEngine(drop).parts(u)
        dump("١٢ب) علوي - C/L ساقط", p2)
        assertPart(p2, "ضلفة", 34.5, 71.0, 2)
        assertPart(p2, "برنيطة", 35.0, 66.4, 1)
    }

    @Test
    fun case10_ground_fixed_filler_ignores_gdd() {
        val s = defaults.copyWith()
        s.groundDoorHeightDeduction = 1.5
        val p = PartsEngine(s).parts(UnitSpec(type = "ground_fixed", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2, fixedPart = 30.0))
        dump("١٠) أرضي ثابت — gdd = ١٫٥", p)
        assertPart(p, "حشوة", 8.0, 76.5, 2)
        assertPart(p, "ضلفة", 32.5, 75.0, 2)
    }

    @Test
    fun case11_wall_fixed_filler_follows_udd() {
        val s = defaults.copyWith()
        s.upperDoorHeightDeduction = 1.0
        val p = PartsEngine(s).parts(UnitSpec(type = "wall_fixed", width = 100.0, height = 70.0, depth = 35.0, shelfCount = 1, doorCount = 2, fixedPart = 30.0))
        dump("١١) علوي ثابت — udd = ١٫٠", p)
        assertPart(p, "حشوة", 8.0, 65.5, 2)
        assertPart(p, "ضلفة", 32.5, 65.5, 2)
    }

    @Test
    fun case12_drawer_bottom_follows_ct_and_bd() {
        val a = defaults.copyWith()
        a.counterThickness = 1.75
        val p1 = PartsEngine(a).parts(UnitSpec(type = "drawers", width = 100.0, height = 80.0, depth = 60.0, drawerCount = 3, drawerHeight = 20.0))
        dump("١٢أ) أدراج — ct = ١٫٧٥", p1)
        assertPart(p1, "قاع درج", 91.9, 50.0, 3)

        val b = defaults.copyWith()
        b.backDeduction = 3.0
        val p2 = PartsEngine(b).parts(UnitSpec(type = "drawers", width = 100.0, height = 80.0, depth = 60.0, drawerCount = 3, drawerHeight = 20.0))
        dump("١٢ب) أدراج — bd = ٣", p2)
        assertPart(p2, "قاع درج", 90.8, 49.0, 3)
    }

    // ===== §١٢: وحدة حوض وحوض ثابت — متحققة من الـAPI ٨ ديسمبر =====
    @Test
    fun case16_sink_100_80_60() {
        val u = UnitSpec(type = "sink", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2)
        val parts = PartsEngine(defaults).parts(u)
        dump("١٦) وحدة حوض ١٠٠×٨٠×٦٠ — رفان، ضلفتين", parts)
        assertEquals("عدد سطور القطع", 6, parts.size)
        assertPart(parts, "قاعدة", 60.0, 96.4, 1)
        assertPart(parts, "مراية أمامية", 8.0, 96.4, 3)
        assertPart(parts, "جانب أيمن", 60.0, 80.0, 1)
        assertPart(parts, "جانب أيسر", 60.0, 80.0, 1)
        assertPart(parts, "رف", 55.0, 96.4, 2)
        assertPart(parts, "ضلفة", 49.5, 76.0, 2)
        assertTrue("مفيش مراية خلفية في الحوض", parts.none { it.name == "مراية خلفية" })
        assertTrue("مفيش ظهر في الحوض", parts.none { it.name == "ظهر" })
        assertEquals("كود شريط القاعدة", "II", find(parts, "قاعدة").edge)
        assertEquals("كود شريط الجانب", "O", find(parts, "جانب أيمن").edge)
        val t = com.nova.kupecut.engine.ProjectTotalsCalc.of(defaults, listOf(u))
        println("  مساحة ${fmt(t.areaM2)} م² · شريط ${fmt(t.edgeMeters)} م")
        assertEquals("عدد القطع", 10, t.pieces)
        assertEquals("مساحة الحوض", 3.58256, t.areaM2, 0.00001)
        assertEquals("شريط الحوض", 21.82, t.edgeMeters, 0.0001)
    }

    @Test
    fun case17_sink_fixed_100_80_60() {
        val u = UnitSpec(
            type = "sink_fixed", width = 100.0, height = 80.0, depth = 60.0,
            shelfCount = 2, doorCount = 2, fixedPart = 0.0
        )
        val parts = PartsEngine(defaults).parts(u)
        dump("١٧) حوض ثابت ١٠٠×٨٠×٦٠ — رفان، ضلفتين", parts)
        assertPart(parts, "قاعدة", 60.0, 96.4, 1)
        assertPart(parts, "مراية أمامية", 8.0, 96.4, 3)
        assertPart(parts, "مراية تركيب", 8.0, 76.4, 1)
        assertPart(parts, "الجزء الثابت", -4.5, 80.0, 1)
        assertPart(parts, "حشوة", 8.0, 76.5, 2)
        assertPart(parts, "ضلفة", 47.5, 76.0, 2)
        assertTrue("مفيش ظهر", parts.none { it.name == "ظهر" })
        assertEquals("شريط الجزء الثابت", 1.75, EdgeMeters.meters(find(parts, "الجزء الثابت"), 6.0), 0.0001)
        val t = com.nova.kupecut.engine.ProjectTotalsCalc.of(defaults, listOf(u))
        println("  مساحة ${fmt(t.areaM2)} م² · شريط ${fmt(t.edgeMeters)} م")
        assertEquals("مساحة الحوض الثابت", 3.69968, t.areaM2, 0.00001)
        assertEquals("شريط الحوض الثابت", 28.998, t.edgeMeters, 0.0001)
    }

    @Test
    fun case18_ground_fixed_edge_matches_api() {
        val u = UnitSpec(type = "ground_fixed", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2)
        val t = com.nova.kupecut.engine.ProjectTotalsCalc.of(defaults, listOf(u))
        println("  أرضي ثابت: مساحة ${fmt(t.areaM2)} م² · شريط ${fmt(t.edgeMeters)} م")
        assertEquals("مساحة الأرضي الثابت", 4.3869, t.areaM2, 0.0001)
        assertEquals("شريط الأرضي الثابت (٢٦٫٩٥ في الـAPI)", 26.95, t.edgeMeters, 0.0001)
    }

    // الجزء الثابت = fp + 3.5 − mirror_width في النوعين، مش (fp − 4.5) اللي بتطلع صح عند مـ=٨ بس
    @Test
    fun case19_fixed_part_follows_mirror_width() {
        listOf(6.0, 8.0, 10.0).forEach { mwv ->
            val s = defaults.copyWith()
            s.mirrorWidth = mwv
            listOf("ground_fixed", "sink_fixed").forEach { type ->
                val u = UnitSpec(type = type, width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2)
                val parts = PartsEngine(s).parts(u)
                val fp = find(parts, "الجزء الثابت")
                println("  $type · مـ=$mwv · جزء ثابت ${fmt(fp.width)} · ضلفة ${fmt(find(parts, "ضلفة").width)}")
                assertEquals("جزء ثابت $type عند مـ=$mwv", 3.5 - mwv, fp.width, 0.0001)
                assertEquals("ضلفة $type عند مـ=$mwv", 47.5, find(parts, "ضلفة").width, 0.0001)
            }
        }
    }

    private fun groundParts(baseCode: String): List<Part> {
        val s = defaults.copyWith()
        s.edgeMapGroundBase = baseCode
        return PartsEngine(s).parts(UnitSpec(type = "ground", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2))
    }

    @Test
    fun case13_edge_meters_match_site_table() {
        val waste = defaults.edgeBandingWastePerSize
        val table = listOf(
            "I" to 18.748,
            "IM" to 18.748,
            "II" to 19.772,
            "IIM" to 19.772,
            "O" to 21.088,
            "U" to 20.432,
            "C" to 20.066,
            "L" to 19.408,
            "LL" to 17.724
        )
        table.forEach { (code, expected) ->
            val parts = groundParts(code)
            val m = EdgeMeters.total(parts, waste)
            println("  كود $code -> ${fmt(m)} م (الوثيقة ${fmt(expected)}) | أجناب ${EdgeMeters.totalSides(parts)}")
            assertEquals("أمتار الشريط للكود $code", expected, m, 0.01)
        }
        assertEquals("عدد الأجناب المشرّطة", 24, EdgeMeters.totalSides(groundParts("IIM")))
    }

    @Test
    fun case14_edge_waste_per_side() {
        val parts = groundParts("II")
        val zero = EdgeMeters.total(parts, 0.0)
        val six = EdgeMeters.total(parts, 6.0)
        println("  هدر ٠ -> ${fmt(zero)} · هدر ٦ -> ${fmt(six)}")
        assertEquals(18.332, zero, 0.01)
        assertEquals(19.772, six, 0.01)
        assertEquals("الهدر = عدد الأجناب × القيمة", 24 * 6.0 / 100.0, six - zero, 0.001)
    }

    @Test
    fun case15_project_totals_standard_unit() {
        val u = UnitSpec(type = "ground", width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2)
        val parts = PartsEngine(defaults).parts(u)
        val t = com.nova.kupecut.engine.ProjectTotalsCalc.of(defaults, listOf(u))
        println("  عدد السطور ${t.lines} · عدد القطع ${t.pieces} · المساحة ${fmt(t.areaM2)} م² · الشريط ${fmt(t.edgeMeters)} م")
        assertEquals("عدد القطع", 10, t.pieces)
        assertEquals("مساحة الخام م²", 4.27, t.areaM2, 0.01)
        assertEquals("أمتار الشريط (قاعدة IIM)", 19.772, t.edgeMeters, 0.01)

        val s = defaults.copyWith()
        s.edgeMapGroundBase = "I"
        val t2 = com.nova.kupecut.engine.ProjectTotalsCalc.of(s, listOf(u))
        println("  كود القاعدة I -> ${fmt(t2.edgeMeters)} م")
        assertEquals("أمتار الشريط (قاعدة I)", 18.748, t2.edgeMeters, 0.01)
    }
}
