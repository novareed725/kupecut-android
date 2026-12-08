package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.UnitShortDims
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * الشارة على كارت الوحدة لازم تسمّي المقاس الناقص، مش تقول «مقاس ناقص» وخلاص.
 * المقاس اللي بيطلع تحذيراته لما يتحسب لوحده بمقاس منطقي هو اللي بيتسمّى.
 */
class UnitShortDimsTest {

    private val settings = AppSettings()

    private fun ground(width: Double, height: Double, depth: Double) = UnitSpec(
        type = UnitTypes.GROUND,
        width = width,
        height = height,
        depth = depth,
        shelfCount = 2,
        doorCount = 2
    )

    @Test
    fun unitWithTinyWidthNamesTheWidth() {
        // نفس الوحدة اللي ظهرت في اللقطات: 1 × 80 × 60
        val dims = UnitShortDims.of(ground(1.0, 80.0, 60.0), settings)
        assertEquals(listOf("العرض"), dims)
        assertEquals("العرض ناقص", UnitShortDims.chip(dims))
    }

    @Test
    fun healthyUnitHasNoShortDimension() {
        assertTrue(UnitShortDims.of(ground(100.0, 80.0, 60.0), settings).isEmpty())
    }

    @Test
    fun chipFormatsOneTwoAndUnknown() {
        assertEquals("العمق ناقص", UnitShortDims.chip(listOf("العمق")))
        assertEquals("العرض والعمق ناقص", UnitShortDims.chip(listOf("العرض", "العمق")))
        assertEquals("العرض والارتفاع والعمق ناقص", UnitShortDims.chip(listOf("العرض", "الارتفاع", "العمق")))
        assertEquals("مقاس ناقص", UnitShortDims.chip(emptyList()))
        assertEquals("المقاسات ناقص", UnitShortDims.chip(listOf("المقاسات")))
    }
}
