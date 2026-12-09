package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.data.CutRows
import com.nova.kupecut.data.DemoData
import com.nova.kupecut.engine.Nesting
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قياس حلقة التحسين (البند ١٠): تمريرة واحدة (budgetMs = 0) مقابل الحلقة الكاملة (٢ ثانية).
 * الأرقام بتتطبع في لوج الاختبار للمقارنة: على ٣ وحدات مفردة، وعلى المشاريع التجريبية
 * كاملة (كل قطع المشروع مع بعض زي شاشة التقطيع)، وعلى جدول الدخل الجاهز.
 */
class NestingOptimizationTest {

    private fun piecesOf(u: UnitSpec, unitNo: Int = 1): List<Nesting.Piece> {
        val s = AppSettings()
        return PartsEngine(s).parts(u).mapIndexed { i, p ->
            Nesting.Piece(
                id = "$unitNo:$i:${p.name}",
                label = p.name,
                unitNo = unitNo,
                wMm = Math.round(p.width * 10.0).toInt(),
                hMm = Math.round(p.height * 10.0).toInt(),
                qty = p.qty,
                edge = p.edge
            )
        }.filter { it.wMm > 0 && it.hMm > 0 }
    }

    private fun board() = Nesting.Board("basic", 1220, 2440, 4, 0, 150)

    private fun line(tag: String, one: Nesting.Result, opt: Nesting.Result) {
        println(
            tag + " | " + one.sheetCount + "/" + String.format("%.1f", one.wastePct) +
                " | " + opt.sheetCount + "/" + String.format("%.1f", opt.wastePct) +
                " | " + opt.attempts + " | " + opt.elapsedMs
        )
    }

    @Test
    fun optimizationLoopNeverLosesAgainstASinglePass() {
        val units = listOf(
            UnitSpec(type = UnitTypes.GROUND, width = 100.0, height = 80.0, depth = 60.0, shelfCount = 2, doorCount = 2),
            UnitSpec(type = UnitTypes.WALL, width = 70.0, height = 70.0, depth = 35.0, shelfCount = 1, doorCount = 2),
            UnitSpec(type = UnitTypes.DRAWERS, width = 100.0, height = 80.0, depth = 60.0, drawerCount = 3, drawerHeight = 20.0)
        )
        println("=== وحدة واحدة | تمريرة/هدر | حلقة/هدر | محاولات | مللي")
        units.forEach { u ->
            val ps = piecesOf(u)
            val one = Nesting.nest(ps, board(), budgetMs = 0)
            val opt = Nesting.nest(ps, board(), budgetMs = 2000)
            line(u.type, one, opt)
            assertTrue(opt.sheetCount <= one.sheetCount)
            assertTrue(opt.wastePct <= one.wastePct + 1e-6)
        }
    }

    @Test
    fun demoProjectsComputeAndAreMeasured() {
        val projects = DemoData.build()
        println("=== مشروع كامل | تمريرة/هدر | حلقة/هدر | محاولات | مللي")
        projects.forEach { p ->
            // كل وحدات المشروع مع بعض = نفس اللي شاشة التقطيع بتعمله
            val ps = mutableListOf<Nesting.Piece>()
            p.units.forEachIndexed { i, u ->
                val parts = piecesOf(u, i + 1)
                assertTrue("وحدة من غير قطع: " + u.type, parts.isNotEmpty())
                ps.addAll(parts)
            }
            val one = Nesting.nest(ps, board(), budgetMs = 0)
            val opt = Nesting.nest(ps, board(), budgetMs = 2000)
            line(p.name + " (" + p.units.size + " وحدة)", one, opt)
            assertTrue(opt.sheetCount <= one.sheetCount)
            assertTrue(opt.wastePct <= one.wastePct + 1e-6)
        }
    }

    @Test
    fun seededCutTableIsMeasured() {
        val ps = CutRows.SEED_CM.mapIndexed { i, t ->
            Nesting.Piece(
                id = "row:$i",
                label = "سطر " + (i + 1),
                unitNo = 0,
                wMm = Math.round(t.first * 10.0).toInt(),
                hMm = Math.round(t.second * 10.0).toInt(),
                qty = t.third
            )
        }
        val one = Nesting.nest(ps, board(), budgetMs = 0)
        val opt = Nesting.nest(ps, board(), budgetMs = 2000)
        println("=== جدول الدخل الجاهز | تمريرة/هدر | حلقة/هدر | محاولات | مللي")
        line("20 سطر", one, opt)
        assertTrue(opt.sheetCount <= one.sheetCount)
    }
}
