package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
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
}
