package com.nova.kupecut

import com.nova.kupecut.engine.PartWarnings
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * شرط التحذير لما الضلفة تبقى أطول من الوحدة بسبب المقبض الساقط.
 * الزيادة بمقدار السقوط بالظبط مسموحة، وأي زيادة أكبر تفضل تحذير، والأرقام ما بتتغيرش.
 */
class PartWarningsTest {

    private val unit = UnitSpec(type = UnitTypes.WALL, width = 70.0, height = 70.0, depth = 35.0)
    private fun door(height: Double) = Part(name = "ضلفة", width = 34.0, height = height, qty = 2, edge = "C")

    @Test
    fun doorTallerByExactlyTheDropIsNotAWarning() {
        assertNull(PartWarnings.of(unit, door(71.0), 1.0))
        assertNull(PartWarnings.of(unit, door(72.0), 2.0))
    }

    @Test
    fun doorTallerByMoreThanTheDropIsAWarning() {
        assertNotNull(PartWarnings.of(unit, door(72.0), 1.0))
        assertNotNull(PartWarnings.of(unit, door(71.0), 0.5))
    }

    @Test
    fun theAllowanceAppliesToDoorsOnly() {
        val shelf = Part(name = "رف", width = 64.0, height = 71.0, qty = 2, edge = "II")
        assertNotNull(PartWarnings.of(unit, shelf, 1.0))
    }

    @Test
    fun theNumbersAreUntouched() {
        val d = door(71.0)
        PartWarnings.of(unit, d, 1.0)
        assertEquals(71.0, d.height, 1e-9)
        assertEquals(34.0, d.width, 1e-9)
    }
}
