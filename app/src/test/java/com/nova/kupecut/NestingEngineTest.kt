package com.nova.kupecut

import com.nova.kupecut.engine.Nesting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات محرك التوزيع: القيود اللي مينفعش تتكسر —
 * القطع جوه اللوح، مفيش تراكب، السلاح محترم، والقرارات (أقل ألواح) صح.
 */
class NestingEngineTest {

    private val board = Nesting.Board("basic", 1220, 2440, kerfMm = 4, trimMm = 0, minRemnantMm = 150)

    private fun piece(
        label: String,
        w: Int,
        h: Int,
        qty: Int = 1,
        locked: Boolean = false,
        unit: Int = 1
    ) = Nesting.Piece(id = "$label-$w-$h-$unit", label = label, unitNo = unit, wMm = w, hMm = h, qty = qty, grainLocked = locked)

    private fun assertInsideAndNoOverlap(r: Nesting.Result) {
        for (s in r.sheets) {
            for (p in s.placements) {
                assertTrue("خارج اللوح: ${p.label}", p.x >= 0 && p.y >= 0)
                assertTrue("خارج اللوح: ${p.label}", p.x + p.w <= s.boardW)
                assertTrue("خارج اللوح: ${p.label}", p.y + p.h <= s.boardH)
            }
            for (i in s.placements.indices) {
                for (j in i + 1 until s.placements.size) {
                    val a = s.placements[i]
                    val b = s.placements[j]
                    val overlap = a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h
                    assertFalse("تراكب بين ${a.label} و${b.label} على لوح ${s.index}", overlap)
                }
            }
        }
    }

    @Test
    fun fourPiecesShareOneSheet() {
        val r = Nesting.nest(listOf(piece("ضلفة", 600, 1200, qty = 4)), board, budgetMs = 0)
        assertTrue(r.ok)
        assertEquals(1, r.sheetCount)
        assertEquals(4, r.sheets[0].placements.size)
        assertInsideAndNoOverlap(r)
    }

    @Test
    fun kerfIsRespected() {
        // ٦٠٠ + سلاح ٤ + ٦٠٠ = ١٢٠٤ ≤ ١٢٢٠ → الاتنين على لوح واحد
        val fits = Nesting.nest(listOf(piece("جنب", 600, 2440, qty = 2)), board, budgetMs = 0)
        assertEquals(1, fits.sheetCount)

        // ٦١٠ + ٤ + ٦١٠ = ١٢٢٤ > ١٢٢٠ → كل واحد على لوح
        val tight = Nesting.nest(listOf(piece("جنب", 610, 2440, qty = 2)), board, budgetMs = 0)
        assertEquals(2, tight.sheetCount)
    }

    @Test
    fun pieceBiggerThanBoardIsReportedNotDropped() {
        val r = Nesting.nest(listOf(piece("ضخم", 1300, 2600)), board, budgetMs = 0)
        assertEquals(0, r.sheetCount)
        assertEquals(1, r.unplaced.size)
        assertEquals("أكبر من اللوح", r.unplaced[0].reason)
    }

    @Test
    fun grainLockedPieceThatOnlyFitsRotatedIsUnplaced() {
        val r = Nesting.nest(listOf(piece("عرق", 1300, 600, locked = true)), board, budgetMs = 0)
        assertEquals(0, r.sheetCount)
        assertEquals(1, r.unplaced.size)
    }

    @Test
    fun unlockedPieceMayRotate() {
        val r = Nesting.nest(listOf(piece("دوار", 1300, 600)), board, budgetMs = 0)
        assertEquals(1, r.sheetCount)
        assertTrue(r.sheets[0].placements[0].rotated)
    }

    @Test
    fun wasteIsBoardMinusPieces() {
        val r = Nesting.nest(listOf(piece("رف", 1000, 1000)), board, budgetMs = 0)
        val expected = 1220L * 2440L - 1000L * 1000L
        assertEquals(expected, r.wasteMm2)
        assertEquals(expected * 100.0 / (1220.0 * 2440.0), r.wastePct, 1e-9)
    }

    @Test
    fun quantityExpandsToPlacements() {
        val r = Nesting.nest(listOf(piece("رف", 500, 400, qty = 7)), board, budgetMs = 0)
        assertEquals(7, r.sheets.sumOf { it.placements.size })
        assertInsideAndNoOverlap(r)
    }

    @Test
    fun fullSheetPieceHasNoCuts() {
        val r = Nesting.nest(listOf(piece("ظهر", 1220, 2440)), board, budgetMs = 0)
        assertEquals(1, r.sheetCount)
        assertEquals(0, r.sheets[0].cuts.size)
    }

    @Test
    fun cutsAreGeneratedForSplitSheets() {
        val r = Nesting.nest(listOf(piece("رف", 600, 1200, qty = 4)), board, budgetMs = 0)
        assertTrue(r.sheets[0].cuts.isNotEmpty())
        assertEquals(1, r.sheets[0].cuts.first().index)
    }

    @Test
    fun emptyInputGivesEmptyResult() {
        val r = Nesting.nest(emptyList(), board, budgetMs = 0)
        assertEquals(0, r.sheetCount)
        assertTrue(r.ok)
    }

    @Test
    fun zeroQuantityPiecesAreIgnored() {
        val r = Nesting.nest(listOf(piece("صفر", 500, 500, qty = 0)), board, budgetMs = 0)
        assertEquals(0, r.sheetCount)
        assertTrue(r.ok)
    }

    @Test
    fun remnantsAreReportedWhenBigEnough() {
        val r = Nesting.nest(listOf(piece("رف", 500, 500)), board, budgetMs = 0)
        assertTrue(r.sheets[0].remnants.isNotEmpty())
    }

    @Test
    fun mixedKitStaysValid() {
        val pieces = listOf(
            piece("قاعدة", 560, 964, qty = 4, unit = 1),
            piece("جانب", 600, 800, qty = 8, unit = 2),
            piece("رف", 540, 764, qty = 6, unit = 3),
            piece("ضلفة", 494, 795, qty = 6, unit = 4),
            piece("ظهر", 980, 780, qty = 4, unit = 5),
            piece("وش درج", 560, 180, qty = 9, unit = 6)
        )
        val r = Nesting.nest(pieces, board, budgetMs = 0)
        assertTrue(r.ok)
        assertEquals(37, r.sheets.sumOf { it.placements.size })
        assertInsideAndNoOverlap(r)
    }

    @Test
    fun summaryWasteMatchesWhatTheDrawingsShow() {
        // رقم «متوسط الهالك» في الملخص لازم يساوي (مساحة الألواح - مساحة القطع المرسومة) في كل لوح
        val pieces = listOf(
            piece("ظهر", 1200, 2300, qty = 3, unit = 1),
            piece("جانب", 600, 800, qty = 8, unit = 2),
            piece("رف", 540, 764, qty = 12, unit = 3),
            piece("ضلفة", 494, 795, qty = 4, unit = 4)
        )
        val r = Nesting.nest(pieces, board, budgetMs = 0)
        assertTrue(r.ok)
        assertEquals(pieces.sumOf { it.qty }, r.sheets.sumOf { s -> s.placements.size })
        val drawnWaste = r.sheets.sumOf { s ->
            s.boardW.toLong() * s.boardH - s.placements.sumOf { it.w.toLong() * it.h }
        }
        assertEquals(r.wasteMm2, drawnWaste)
        assertInsideAndNoOverlap(r)
    }

    @Test
    fun manyPiecesFinishAndStayValid() {
        val pieces = (1..40).map { piece("قطعة", 200 + it * 10, 300 + it * 5, qty = 10, unit = it) }
        val started = System.currentTimeMillis()
        val r = Nesting.nest(pieces, board, budgetMs = 0)
        val took = System.currentTimeMillis() - started
        assertEquals(400, r.sheets.sumOf { it.placements.size })
        assertInsideAndNoOverlap(r)
        assertTrue("التوزيع بطيء: $took مللي", took < 20000)
    }

    @Test
    fun fewestBoardsBeatsWaste() {
        // ٣ قطع ٨٠٠×١٢٠٠ = مساحة ٢٫٨٨ م² — لازم تروح على لوحين مش تلاتة
        val r = Nesting.nest(listOf(piece("ضلفة", 800, 1200, qty = 3)), board, budgetMs = 0)
        assertEquals(2, r.sheetCount)
        assertInsideAndNoOverlap(r)
    }

    @Test
    fun trimIsSubtractedFromUsableArea() {
        val trimmed = board.copy(trimMm = 10)
        val r = Nesting.nest(listOf(piece("لوح", 1220, 2440)), trimmed, budgetMs = 0)
        assertEquals(0, r.sheetCount)
        assertEquals(1, r.unplaced.size)
    }
}
