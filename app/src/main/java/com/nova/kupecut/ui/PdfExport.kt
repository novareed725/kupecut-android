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
 * تصدير PDF ورقة A4 بيضا: عنوان المشروع فوق، وكل وحدة في مربع كبير لوحدها
 * فيه اسمها ومقاسها ورسمتها وجدول قطعها. عناوين الجدول بتتكرر مع كل صفحة،
 * وأصغر رقم في الورقة 10.5pt عشان يتقري في الورشة.
 */
object PdfExport {

    data class Column(val title: String, val weight: Float)

    /** وحدة واحدة في الـPDF: العنوان، سطر المقاس، سطور التفاصيل، صفوف القطع، والرسمة. */
    data class Block(
        val title: String,
        val sizeLine: String,
        val lines: List<String>,
        val rows: List<List<String>>,
        val image: Bitmap? = null
    )

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 24f

    private const val INK = 0xFF0B111B.toInt()
    private const val SIZE_INK = 0xFF1F7A73.toInt()
    private const val SOFT = 0xFF475569.toInt()
    private const val BOX_FILL = 0xFFEEF2F7.toInt()
    private const val BOX_LINE = 0xFF3EB4AA.toInt()
    private const val HEAD_FILL = 0xFF161F2E.toInt()
    private const val GRID = 0xFFD5DEE8.toInt()

    fun buildBlocks(
        ctx: Context,
        title: String,
        metaLines: List<String>,
        columns: List<Column>,
        blocks: List<Block>,
        fileName: String
    ): File {
        val doc = PdfDocument()

        val titlePaint = Paint().apply {
            isAntiAlias = true; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; color = INK
        }
        val metaPaint = Paint().apply { isAntiAlias = true; textSize = 10.5f; color = SOFT }
        val blockTitle = Paint().apply {
            isAntiAlias = true; textSize = 16f; typeface = Typeface.DEFAULT_BOLD; color = INK
        }
        val blockSize = Paint().apply {
            isAntiAlias = true; textSize = 13f; typeface = Typeface.DEFAULT_BOLD; color = SIZE_INK
        }
        val blockLine = Paint().apply { isAntiAlias = true; textSize = 10.5f; color = SOFT }
        val headPaint = Paint().apply {
            isAntiAlias = true; textSize = 10.5f; typeface = Typeface.DEFAULT_BOLD; color = 0xFFFFFFFF.toInt()
        }
        val cellPaint = Paint().apply {
            isAntiAlias = true; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; color = INK
        }
        val boxFill = Paint().apply { color = BOX_FILL; style = Paint.Style.FILL }
        val boxLine = Paint().apply {
            color = BOX_LINE; style = Paint.Style.STROKE; strokeWidth = 1.5f; isAntiAlias = true
        }
        val headFill = Paint().apply { color = HEAD_FILL }
        val grid = Paint().apply {
            color = GRID; style = Paint.Style.STROKE; strokeWidth = 0.6f; isAntiAlias = true
        }

        val left = MARGIN
        val right = PAGE_W - MARGIN
        val totalW = right - left
        val sumW = columns.sumOf { it.weight.toDouble() }.toFloat().let { if (it <= 0f) 1f else it }
        val widths = columns.map { totalW * it.weight / sumW }
        val rowH = 18f
        val headH = 20f
        val bottom = PAGE_H - MARGIN - 16f

        var pageNo = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
        var c: Canvas = page.canvas
        var y = MARGIN + 14f

        fun drawTableHead(at: Float) {
            c.drawRect(left, at, right, at + headH, headFill)
            var xRight = right
            columns.forEachIndexed { idx, col ->
                val w = widths.getOrElse(idx) { 40f }
                val tw = headPaint.measureText(col.title)
                c.drawText(col.title, xRight - w + (w - tw) / 2f, at + headH - 6f, headPaint)
                xRight -= w
            }
        }

        /** خطوط رأسية بين الأعمدة — عشان العمود اللي بيتقري ما يتلخبطش. */
        fun drawColumnLines(at: Float, height: Float) {
            var xb = right
            c.drawLine(xb, at, xb, at + height, grid)
            widths.forEach { wd ->
                xb -= wd
                c.drawLine(xb, at, xb, at + height, grid)
            }
        }

        fun drawRow(cells: List<String>, at: Float) {
            var xRight = right
            cells.forEachIndexed { idx, cell ->
                val w = widths.getOrElse(idx) { 40f }
                val text = if (cell.length > 34) cell.substring(0, 34) else cell
                val tw = cellPaint.measureText(text)
                c.drawText(text, xRight - w + (w - tw) / 2f, at + rowH - 5f, cellPaint)
                xRight -= w
            }
            c.drawLine(left, at + rowH, right, at + rowH, grid)
            drawColumnLines(at, rowH)
        }

        fun footer() {
            val foot = "صفحة $pageNo"
            c.drawText(foot, right - metaPaint.measureText(foot), PAGE_H - MARGIN + 6f, metaPaint)
        }

        fun newPage() {
            footer()
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            c = page.canvas
            y = MARGIN + 14f
            c.drawText(title, right - metaPaint.measureText(title), y, metaPaint)
            y += 16f
        }

        c.drawText(title, right - titlePaint.measureText(title), y, titlePaint)
        y += 18f
        metaLines.forEach { l ->
            c.drawText(l, right - metaPaint.measureText(l), y, metaPaint)
            y += 13f
        }
        y += 10f

        blocks.forEach { block ->
            var idx = 0
            var first = true
            do {
                // كل حاجة في البلوك: عنوان + مقاس + سطور + رسمة (أول صفحة بس)
                val img = if (first) block.image else null
                // البيانات في ناحية والرسمة في الناحية المقابلة — جنب بعض مش تحت بعض
                val textH = 22f + 17f + block.lines.size * 14f
                val imgBoxH = if (img != null) 92f else 0f
                val headBlock = maxOf(textH, imgBoxH) + 12f
                val needHead = headBlock + headH + rowH
                if (y + needHead > bottom) newPage()
                // متقسّمش وحدة على صفحتين لو هي نفسها بتدخل في صفحة كاملة
                val wholeNeed = headBlock + headH + block.rows.size * rowH + 8f
                if (first && y + wholeNeed > bottom && MARGIN + 14f + 16f + wholeNeed <= bottom) newPage()

                val avail = bottom - y
                val fit = (((avail - headBlock - headH - 6f) / rowH).toInt()).coerceAtLeast(1)
                val take = minOf(fit, block.rows.size - idx)
                val segRows = if (block.rows.isEmpty() && first) 0 else take
                val segH = headBlock + headH + segRows * rowH + 8f

                val boxTop = y
                c.drawRoundRect(
                    RectF(left, boxTop, right, boxTop + segH), 12f, 12f, boxFill
                )
                c.drawRoundRect(
                    RectF(left, boxTop, right, boxTop + segH), 12f, 12f, boxLine
                )

                var iy = boxTop + 8f
                c.drawText(block.title, right - 14f - blockTitle.measureText(block.title), iy + 13f, blockTitle)
                iy += 22f
                c.drawText(block.sizeLine, right - 14f - blockSize.measureText(block.sizeLine), iy + 11f, blockSize)
                iy += 17f
                block.lines.forEach { l ->
                    c.drawText(l, right - 14f - blockLine.measureText(l), iy + 9f, blockLine)
                    iy += 14f
                }
                if (img != null) {
                    val maxW = totalW * 0.34f
                    val sc = minOf(maxW / img.width, imgBoxH / img.height)
                    val iw = img.width * sc
                    val ih = img.height * sc
                    val boxLeft = left + 14f
                    c.drawBitmap(img, null, RectF(boxLeft, boxTop + 10f, boxLeft + iw, boxTop + 10f + ih), null)
                }
                iy = boxTop + headBlock
                drawTableHead(iy)
                drawColumnLines(iy, headH)
                iy += headH
                var k = 0
                while (k < segRows) {
                    drawRow(block.rows[idx], iy)
                    iy += rowH
                    idx++
                    k++
                }
                y = boxTop + segH + 14f
                first = false
            } while (idx < block.rows.size)
        }

        footer()
        doc.finishPage(page)

        val f = File(ctx.cacheDir, fileName)
        FileOutputStream(f).use { doc.writeTo(it) }
        doc.close()
        return f
    }
}
