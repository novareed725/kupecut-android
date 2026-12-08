package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * السمك المحفوظ في الوحدة هو اللي بيحكم حسابها (§٨ بريف التقطيع):
 * تغيير الإعدادات مابيغيّرش الوحدات الموجودة.
 */
class UnitThicknessTest {

    private fun ground(mm: Double?): UnitSpec = UnitSpec(
        type = UnitTypes.GROUND, width = 100.0, height = 80.0, depth = 60.0,
        shelfCount = 2, doorCount = 2, boardThicknessMm = mm
    )

    private fun baseHeight(u: UnitSpec, s: AppSettings): Double {
        val p = PartsEngine(s).parts(u).first { it.name.contains("قاعدة") }
        return maxOf(p.width, p.height)
    }

    @Test
    fun savedThicknessDrivesTheEquations() {
        val s = AppSettings(counterThickness = 1.8)
        assertEquals(96.8, baseHeight(ground(16.0), s), 1e-9)
        assertEquals(96.4, baseHeight(ground(18.0), s), 1e-9)
    }

    @Test
    fun settingsChangeDoesNotTouchSavedUnits() {
        val before = AppSettings(counterThickness = 1.8)
        val after = AppSettings(counterThickness = 1.6)
        val unit = ground(18.0)
        assertEquals(96.4, baseHeight(unit, before), 1e-9)
        assertEquals(96.4, baseHeight(unit, after), 1e-9)
    }

    @Test
    fun unitWithoutSavedThicknessFollowsSettings() {
        assertEquals(96.8, baseHeight(ground(null), AppSettings(counterThickness = 1.6)), 1e-9)
        assertEquals(96.4, baseHeight(ground(null), AppSettings(counterThickness = 1.8)), 1e-9)
    }

    @Test
    fun updatedUnitUsesTheNewSettings() {
        val s = AppSettings(counterThickness = 1.6)
        val unit = ground(18.0)
        assertEquals(96.4, baseHeight(unit, s), 1e-9)
        unit.boardThicknessMm = s.counterThickness * 10.0   // زرار «تحديث الإعدادات»
        assertEquals(96.8, baseHeight(unit, s), 1e-9)
    }
}
