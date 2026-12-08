package com.nova.kupecut

import com.nova.kupecut.engine.WardrobeDesigner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * تحقق مصمم الدولاب على معرض النماذج الستة.
 * الأرقام المرجعية طلعت من تشغيل منطق البروتوتايب نفسه (designer v3) على نفس النماذج.
 * عدد القطع مابيعتمدش على السماكة — السماكة بتغيّر المقاسات بس.
 */
class DesignerParityTest {

    private fun count(tplId: String, thickness: Double): Int {
        val d = WardrobeDesigner(thickness)
        val tpl = WardrobeDesigner.templates().first { it.id == tplId }
        d.applyTemplate(tpl)
        return d.totalPieces()
    }

    @Test
    fun galleryPieceCountsAtDefaultThickness() {
        // النماذج المصرية (§٢٩): ٣١ · ٢٤ · ٣١ · ٣٧ · ٢٨ · ٢٥
        val expected = mapOf("t1" to 22, "t2" to 31, "t3" to 24, "t4" to 31, "t5" to 37, "t6" to 25, "t7" to 32)
        var total = 0
        for ((id, n) in expected) {
            val got = count(id, 1.8)
            assertEquals("عدد قطع النموذج $id", n, got)
            total += got
        }
        assertEquals(202, total)
    }

    @Test
    fun pieceCountDoesNotDependOnThickness() {
        for (id in WardrobeDesigner.templates().map { it.id }) {
            assertEquals("النموذج $id", count(id, 1.8), count(id, 1.6))
            assertEquals("النموذج $id", count(id, 1.8), count(id, 2.5))
        }
    }

    @Test
    fun dimensionsFollowThickness() {
        // دريسنج ٢٢٠: القاعدة = العمق × (العرض − ٢×السماكة)
        val d18 = WardrobeDesigner(1.8).apply { applyTemplate(WardrobeDesigner.templates().first { it.id == "t6" }) }
        val base18 = d18.parts().first { it.name == "قاعدة" }
        assertEquals(60.0, base18.width, 1e-9)
        assertEquals(220.0 - 3.6, base18.height, 1e-9)

        val d16 = WardrobeDesigner(1.6).apply { applyTemplate(WardrobeDesigner.templates().first { it.id == "t6" }) }
        val base16 = d16.parts().first { it.name == "قاعدة" }
        assertEquals(220.0 - 3.2, base16.height, 1e-9)

        val d25 = WardrobeDesigner(2.5).apply { applyTemplate(WardrobeDesigner.templates().first { it.id == "t6" }) }
        val base25 = d25.parts().first { it.name == "قاعدة" }
        assertEquals(220.0 - 5.0, base25.height, 1e-9)
    }

    @Test
    fun columnsAreBuiltFromRatios() {
        val d = WardrobeDesigner(1.8)
        val tpl = WardrobeDesigner.templates().first { it.id == "t6" }   // 220 عرض، ٣ أعمدة 0.34/0.33/0.33
        d.applyTemplate(tpl)
        val openings = d.layout().openings
        assertEquals(3, openings.size)
        val avail = 220.0 - 2 * 1.8 - 2 * 1.8
        assertEquals(Math.round(avail * 0.34 * 100.0) / 100.0, openings.first().w, 1e-9)
        assertTrue(openings.all { it.w > 0 && it.h > 0 })
    }

    @Test
    fun dividerThicknessEqualsBoardThickness() {
        for (t in listOf(0.6, 1.6, 1.8, 2.5, 4.0)) {
            val d = WardrobeDesigner(t)
            d.applyTemplate(WardrobeDesigner.templates().first { it.id == "t1" })
            val divs = d.layout().dividerRects.values
            assertTrue(divs.isNotEmpty())
            assertTrue("عرض القاطع لازم يساوي T عند $t", divs.all { Math.abs(it.w - t) < 1e-9 })
        }
    }

    @Test
    fun doorMaterialNeverChangesParts() {
        val wd = WardrobeDesigner(1.8)
        wd.applyTemplate(WardrobeDesigner.templates().first { it.id == "t7" })
        val base = wd.parts().map { it.name + "|" + it.width + "|" + it.height + "|" + it.qty }
        for (m in listOf("wood", "glass", "mirror")) {
            wd.doorMaterials.clear()
            wd.layout().openings.forEach { wd.setDoorMaterial(it.id, m) }
            val now = wd.parts().map { it.name + "|" + it.width + "|" + it.height + "|" + it.qty }
            assertEquals("خامة الضلفة " + m + " غيّرت القطع", base, now)
        }
    }
}
