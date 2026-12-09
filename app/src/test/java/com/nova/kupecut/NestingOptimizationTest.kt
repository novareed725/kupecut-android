package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.Nesting
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قياس حلقة التحسين: تمريرة واحدة (budgetMs = 0) مقابل الحلقة الكاملة (٢ ثانية)،
 * على ٣ وحدات مختلفة. الأرقام بتتطبع في لوج الاختبار للمقارنة.
 */
class NestingOptimizationTest {

    private fun pieces(u: UnitSpec): List<Nesting.Piece> {
        val s = AppSettings()
        return PartsEngine(s).parts(u).mapIndexed { i, p ->
            Nesting.Piece(
                id = "u0:$i:${p.name}",
                label = p.name,
                unitNo = 1,
                wMm = Math.round(p.width * 10.0).toInt(),
                hMm = Math.round(p.height * 10.0).toInt(),
                qty = p.qty,
                edge = p.edge
            )
        }.filter { it.wMm > 0 && it.hMm > 0 }
    }

    private fun board() = Nesting.Board("basic", 1220, 2440, 4, 0, 150)

    @Test
    fun optimizationLoopNeverLosesAgainstASinglePass() {
        val units = listOf(
            UnitSpec(type = UnitTypes.GROUND, width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2),
            UnitSpec(type = UnitTypes.WALL, width = 70.0, height = 70.0, depth = 35.0, shelfCount = 1, doorCount = 2),
            UnitSpec(type = UnitTypes.DRAWERS, width = 100.0, height = 80.0, depth = 60.0, drawerCount = 3, drawerHeight = 20.0)
        )
        println("unit | single: sheets/waste | loop: sheets/waste | attempts | ms")
        units.forEach { u ->
            val ps = pieces(u)
            val one = Nesting.nest(ps, board(), budgetMs = 0)
            val opt = Nesting.nest(ps, board(), budgetMs = 2000)
            println(
                u.type + " | " + one.sheetCount + "/" + String.format("%.1f", one.wastePct) +
                    " | " + opt.sheetCount + "/" + String.format("%.1f", opt.wastePct) +
                    " | " + opt.attempts + " | " + opt.elapsedMs
            )
            assertTrue(opt.sheetCount <= one.sheetCount)
            assertTrue(opt.wastePct <= one.wastePct + 1e-6)
        }
    }
}
