package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

/**
 * تصدير PDF بسيط من غير مكتبات: A4، عنوان وبيانات فوق، وجدول بعناوين بتتكرر في كل صفحة.
 */
object PdfExport {

    data class Column(val title: String, val weight: Float)

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 32f

    fun build(
        ctx: Context,
        title: String,
        metaLines: List<String>,
        columns: List<Column>,
        rows: List<List<String>>,
        fileName: String,
        image: Bitmap? = null
    ): File {
        val doc = PdfDocument()
        val titlePaint = Paint().apply { isAntiAlias = true; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; color = 0xFF12232A.toInt() }
        val metaPaint = Paint().apply { isAntiAlias = true; textSize = 11f; color = 0xFF6B7C82.toInt() }
        val headPaint = Paint().apply { isAntiAlias = true; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; color = 0xFF0E4C55.toInt() }
        val cellPaint = Paint().apply { isAntiAlias = true; textSize = 11f; color = 0xFF12232A.toInt() }
        val headFill = Paint().apply { color = 0xFFE6F2F1.toInt() }
        val linePaint = Paint().apply { isAntiAlias = true; strokeWidth = 0.6f; color = 0xFFDDE5E4.toInt() }

        val totalW = PAGE_W - 2 * MARGIN
        val sumW = columns.sumOf { it.weight.toDouble() }.toFloat().let { if (it <= 0f) 1f else it }
        val widths = columns.map { totalW * it.weight / sumW }
        val rowH = 18f
        val headH = 20f
        val bottom = PAGE_H - MARGIN - 18f

        var pageNo = 1
        var i = 0
        do {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            val c: Canvas = page.canvas
            var y = MARGIN + 14f
            if (pageNo == 1) {
                c.drawText(title, PAGE_W - MARGIN - titlePaint.measureText(title), y, titlePaint)
                y += 17f
                metaLines.forEach { l ->
                    c.drawText(l, PAGE_W - MARGIN - metaPaint.measureText(l), y, metaPaint)
                    y += 13f
                }
                if (image != null) {
                    val maxW = totalW * 0.55f
                    val sc = minOf(maxW / image.width, 150f / image.height)
                    val iw = image.width * sc
                    val ih = image.height * sc
                    c.drawBitmap(image, null, RectF(PAGE_W - MARGIN - iw, y, PAGE_W - MARGIN, y + ih), null)
                    y += ih + 8f
                }
                y += 8f
            } else {
                c.drawText(title, PAGE_W - MARGIN - metaPaint.measureText(title), y, metaPaint)
                y += 16f
            }

            drawRow(c, columns.map { it.title }, widths, y, headH, headPaint, true, linePaint, headFill)
            y += headH
            while (i < rows.size && y + rowH < bottom) {
                drawRow(c, rows[i], widths, y, rowH, cellPaint, false, linePaint, headFill)
                y += rowH
                i++
            }

            val foot = "صفحة $pageNo"
            c.drawText(foot, PAGE_W - MARGIN - metaPaint.measureText(foot), PAGE_H - MARGIN, metaPaint)
            doc.finishPage(page)
            pageNo++
            if (rows.isEmpty()) break
        } while (i < rows.size)

        val f = File(ctx.cacheDir, fileName)
        FileOutputStream(f).use { doc.writeTo(it) }
        doc.close()
        return f
    }

    private fun drawRow(
        c: Canvas,
        cells: List<String>,
        widths: List<Float>,
        top: Float,
        h: Float,
        p: Paint,
        header: Boolean,
        line: Paint,
        fill: Paint
    ) {
        if (header) c.drawRect(MARGIN, top, PAGE_W - MARGIN, top + h, fill)
        var xRight = PAGE_W - MARGIN
        cells.forEachIndexed { idx, cell ->
            val w = widths.getOrElse(idx) { 40f }
            val text = if (cell.length > 30) cell.substring(0, 30) else cell
            val tw = p.measureText(text)
            val tx = xRight - w + (w - tw) / 2f
            c.drawText(text, tx, top + h - 6f, p)
            xRight -= w
        }
        c.drawLine(MARGIN, top + h, PAGE_W - MARGIN, top + h, line)
    }

    data class Block(val title: String, val lines: List<String>, val rows: List<List<String>>)

    /**
     * PDF بتفاصيل كل وحدة في بلوك لوحده: عنوان الوحدة ومقاسها وإجمالياتها، وتحتها قايمة أجزائها.
     * العناوين بتتكرر مع كل صفحة جديدة.
     */
    fun buildBlocks(
        ctx: Context,
        title: String,
        metaLines: List<String>,
        columns: List<Column>,
        blocks: List<Block>,
        fileName: String
    ): File {
        val doc = PdfDocument()
        val titlePaint = Paint().apply { isAntiAlias = true; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; color = 0xFF12232A.toInt() }
        val metaPaint = Paint().apply { isAntiAlias = true; textSize = 11f; color = 0xFF6B7C82.toInt() }
        val headPaint = Paint().apply { isAntiAlias = true; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; color = 0xFF0E4C55.toInt() }
        val cellPaint = Paint().apply { isAntiAlias = true; textSize = 11f; color = 0xFF12232A.toInt() }
        val blockPaint = Paint().apply { isAntiAlias = true; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; color = 0xFF0E4C55.toInt() }
        val headFill = Paint().apply { color = 0xFFE6F2F1.toInt() }
        val blockFill = Paint().apply { color = 0xFFF1F7F6.toInt() }
        val linePaint = Paint().apply { isAntiAlias = true; strokeWidth = 0.6f; color = 0xFFDDE5E4.toInt() }

        val totalW = PAGE_W - 2 * MARGIN
        val sumW = columns.sumOf { it.weight.toDouble() }.toFloat().let { if (it <= 0f) 1f else it }
        val widths = columns.map { totalW * it.weight / sumW }
        val rowH = 18f
        val headH = 20f
        val bandH = 18f
        val bottom = PAGE_H - MARGIN - 18f

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
        var c: Canvas = page.canvas
        var y = MARGIN + 14f

        c.drawText(title, PAGE_W - MARGIN - titlePaint.measureText(title), y, titlePaint)
        y += 17f
        metaLines.forEach { l ->
            c.drawText(l, PAGE_W - MARGIN - metaPaint.measureText(l), y, metaPaint)
            y += 13f
        }
        y += 8f
        drawRow(c, columns.map { it.title }, widths, y, headH, headPaint, true, linePaint, headFill)
        y += headH

        fun newPage() {
            val foot = "صفحة $pageNo"
            c.drawText(foot, PAGE_W - MARGIN - metaPaint.measureText(foot), PAGE_H - MARGIN, metaPaint)
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            c = page.canvas
            y = MARGIN + 14f
            c.drawText(title, PAGE_W - MARGIN - metaPaint.measureText(title), y, metaPaint)
            y += 16f
            drawRow(c, columns.map { it.title }, widths, y, headH, headPaint, true, linePaint, headFill)
            y += headH
        }

        blocks.forEach { block ->
            val need = bandH + block.lines.size * 12f + 6f + headH + rowH * 2
            if (y + need > bottom) newPage()
            c.drawRect(MARGIN, y, PAGE_W - MARGIN, y + bandH, blockFill)
            c.drawText(block.title, PAGE_W - MARGIN - 6f - blockPaint.measureText(block.title), y + 13f, blockPaint)
            y += bandH
            block.lines.forEach { l ->
                c.drawText(l, PAGE_W - MARGIN - 6f - metaPaint.measureText(l), y + 9f, metaPaint)
                y += 12f
            }
            y += 6f
            drawRow(c, columns.map { it.title }, widths, y, headH, headPaint, true, linePaint, headFill)
            y += headH
            block.rows.forEach { r ->
                if (y + rowH > bottom) newPage()
                drawRow(c, r, widths, y, rowH, cellPaint, false, linePaint, headFill)
                y += rowH
            }
            y += 10f
        }

        val foot = "صفحة $pageNo"
        c.drawText(foot, PAGE_W - MARGIN - metaPaint.measureText(foot), PAGE_H - MARGIN, metaPaint)
        doc.finishPage(page)

        val f = File(ctx.cacheDir, fileName)
        FileOutputStream(f).use { doc.writeTo(it) }
        doc.close()
        return f
    }
}
