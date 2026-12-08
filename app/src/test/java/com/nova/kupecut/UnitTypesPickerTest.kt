package com.nova.kupecut

import com.nova.kupecut.engine.UnitTypes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قايمة اختيار النوع المنسدلة: كل نوع محسوب لازم يظهر مرة واحدة تحت قسمه،
 * ومفيش نوع غير محسوب يدخل القايمة من غير تأكيد.
 */
class UnitTypesPickerTest {

    @Test
    fun pickerListsEverySupportedTypeExactlyOnce() {
        val keys = UnitTypes.pickerSections.flatMap { it.second }
        assertEquals("مفتاح متكرر في القايمة", keys.size, keys.toSet().size)
        assertEquals("القايمة مش مغطية الأنواع المحسوبة", UnitTypes.supported, keys.toSet())
    }

    @Test
    fun pickerSectionsHaveTitlesAndSupportedKeys() {
        assertTrue(UnitTypes.pickerSections.isNotEmpty())
        UnitTypes.pickerSections.forEach { (title, keys) ->
            assertTrue("قسم من غير عنوان", title.isNotBlank())
            assertTrue("قسم فاضي: $title", keys.isNotEmpty())
            keys.forEach { assertTrue("مفتاح مش محسوب: $it", UnitTypes.isSupported(it)) }
        }
    }

    @Test
    fun sectionsKeepTheFourGroupsApart() {
        val byTitle = UnitTypes.pickerSections.toMap()
        assertEquals(listOf("wall", "wall_fixed"), byTitle["وحدات علوية"])
        assertEquals(listOf("ground", "ground_fixed"), byTitle["وحدات سفلية"])
        assertEquals(listOf("sink", "sink_fixed"), byTitle["وحدات الحوض"])
        assertEquals(listOf("drawers"), byTitle["أدراج"])
    }
}
