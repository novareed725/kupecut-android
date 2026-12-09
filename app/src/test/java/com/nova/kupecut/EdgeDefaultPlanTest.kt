package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.EdgeDefaults
import com.nova.kupecut.engine.EdgeLetter
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.model.Part
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * قرار «قاعدة سفلية» المعلّق: الحرف اللي في الشاشة، والحرف اللي في الـPDF،
 * وأمتار الشريط — التلاتة لازم يمشوا مع بعض، قبل تغيير الافتراضي وبعده.
 * الاختبار ده بيفضل ناجح على F (الحالي) وعلى I (لو إبراهيم قال I).
 */
class EdgeDefaultPlanTest {

    private fun sidesFor(letter: String): Int = when (letter) {
        EdgeLetter.FOUR -> 4
        EdgeLetter.THREE -> 3
        EdgeLetter.TWO -> 2
        EdgeLetter.ONE -> 1
        else -> 0
    }

    @Test
    fun baseDefaultLetterMetersAndPdfAgree() {
        val s = AppSettings()
        val code = s.edgeMapGroundBase
        val letter = EdgeLetter.ofCode(code)
        assertEquals("حرف القاعدة لازم يطابق الافتراضي المعلن", EdgeDefaults.BASE_LETTER, letter)

        // أمتار الشريط بتتحسب من نفس الكود اللي الحرف طالع منه
        assertEquals(sidesFor(letter), EdgeMeters.sidesCount(code))

        // نفس المسار اللي الـPDF وجدول القطع بيستخدموه: قطعة حقيقية بكود القاعدة
        val part = Part(name = "قاعدة", width = 56.0, height = 96.4, qty = 1, edge = code, type = "ground")
        assertEquals(letter, EdgeLetter.ofPart(part))
        assertEquals(sidesFor(letter), EdgeMeters.sidesOf("ground", "قاعدة", code, 56.0, 96.4).size)
    }

    @Test
    fun wallBaseDefaultFollowsTheSameSwitch() {
        val s = AppSettings()
        val code = s.edgeMapWallBase
        assertEquals(EdgeDefaults.BASE_LETTER, EdgeLetter.ofCode(code))
    }
}
