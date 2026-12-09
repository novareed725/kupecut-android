package com.nova.kupecut.ui

import android.content.Context
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.EdgeLetter
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.engine.PartWarnings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.ProjectTotalsCalc
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec
import java.io.File

/**
 * بناء ملف PDF للمشروع: صفحات الوحدات، والملخص المجمّع، ورسومات التقطيع.
 * نفس الأرقام اللي على الشاشة — التصدير عرض بس.
 */
object ProjectPdf {

    /** يبني الـPDF بالأجزاء المختارة: صفحات الوحدات، جدول مجمّع لكل القطع المتشابهة، ورسومات التقطيع. */
    fun build(
        ctx: Context,
        p: com.nova.kupecut.model.Project,
        settings: AppSettings,
        withUnits: Boolean,
        withSummary: Boolean,
        withCut: Boolean
    ): File? {
        val engine = PartsEngine(settings)
        val blocks = mutableListOf<PdfExport.Block>()

        if (withUnits) {
            p.units.forEachIndexed { i, one ->
                val t = ProjectTotalsCalc.of(settings, listOf(one))
                val parts = engine.parts(one)
                val warn = PartWarnings.byIndex(one, parts, settings.chassisHandleDrop)
                blocks.add(
                    PdfExport.Block(
                        "${i + 1}) ${UnitTypes.labelOf(one.type)}",
                        "${fmt(one.width)} × ${fmt(one.height)} × ${fmt(one.depth)} سم",
                        listOf(
                            "${t.pieces} ${Ui.pieces(t.pieces)} · ${fmt(t.areaM2)} م² · شريط ${fmtM(t.edgeMeters)} م",
                            unitBits(one)
                        ).filter { it.isNotBlank() },
                        parts.mapIndexed { k, part ->
                            listOf(
                                (k + 1).toString(),
                                if (warn[k] == null) part.name else part.name + " " + PartWarnings.MARK,
                                fmt(part.width),
                                fmt(part.height),
                                part.qty.toString(),
                                "شريط " + EdgeLetter.ofPart(part)
                            )
                        },
                        UnitDrawing.bitmap(ctx, one, settings, 720, 440)
                    )
                )
            }
        }

        if (withSummary) {
            val agg = LinkedHashMap<String, Triple<Double, Double, Int>>()
            p.units.forEach { one ->
                val copies = if (one.copies > 0) one.copies else 1
                engine.parts(one).forEach { part ->
                    val key = part.name + "|" + part.width + "|" + part.height
                    val prev = agg[key]
                    val qty = part.qty * copies
                    agg[key] = if (prev == null) Triple(part.width, part.height, qty)
                    else Triple(prev.first, prev.second, prev.third + qty)
                }
            }
            blocks.add(
                PdfExport.Block(
                    "الملخص المجمّع — كل القطع",
                    "كل القطع المتشابهة في المشروع في سطر واحد",
                    listOf("عدد السطور: ${agg.size}"),
                    agg.entries.mapIndexed { i, e ->
                        listOf(
                            (i + 1).toString(),
                            e.key.substringBefore("|"),
                            fmt(e.value.first),
                            fmt(e.value.second),
                            e.value.third.toString(),
                            ""
                        )
                    }
                )
            )
        }

        if (withCut) {
            val types = com.nova.kupecut.data.BoardTypesStore.load(ctx)
            val typeById = types.associateBy { it.id }
            val byType = LinkedHashMap<String, MutableList<com.nova.kupecut.engine.Nesting.Piece>>()
            p.units.forEachIndexed { ui, one ->
                val copies = if (one.copies > 0) one.copies else 1
                engine.parts(one).forEach { part ->
                    val typeId = when (part.name) {
                        "ضلفة" -> one.doorBoardType
                        "ظهر" -> one.backBoardType
                        else -> one.chassisBoardType
                    }.let { if (typeById.containsKey(it)) it else com.nova.kupecut.data.BoardType.DEFAULT_ID }
                    val wMm = Math.round(part.width * 10.0).toInt()
                    val hMm = Math.round(part.height * 10.0).toInt()
                    if (wMm <= 0 || hMm <= 0) return@forEach
                    val list = byType.getOrPut(typeId) { mutableListOf() }
                    for (c in 1..copies) {
                        list.add(
                            com.nova.kupecut.engine.Nesting.Piece(
                                id = "$ui:$c:${part.name}",
                                label = part.name,
                                unitNo = ui + 1,
                                wMm = wMm,
                                hMm = hMm,
                                qty = part.qty,
                                edge = part.edge
                            )
                        )
                    }
                }
            }
            byType.forEach { (typeId, pieces) ->
                val bt = typeById[typeId] ?: com.nova.kupecut.data.BoardType.basic()
                val board = com.nova.kupecut.engine.Nesting.Board(
                    typeId = typeId,
                    wMm = Math.round(bt.widthCm * 10.0).toInt(),
                    hMm = Math.round(bt.heightCm * 10.0).toInt(),
                    kerfMm = Math.round(settings.kerfMm).toInt(),
                    trimMm = Math.round(settings.trimCm * 10.0).toInt(),
                    minRemnantMm = Math.round(settings.minRemnantCm * 10.0).toInt()
                )
                val r = com.nova.kupecut.engine.Nesting.nest(pieces, board)
                r.sheets.take(8).forEach { sheet ->
                    val cuts = sheet.cuts.take(10).map { c ->
                        c.index.toString() + ") " + (if (c.vertical) "رأسي" else "أفقي") + " عند " + fmt(c.atMm / 10.0) + " سم"
                    }
                    blocks.add(
                        PdfExport.Block(
                            "لوح " + sheet.index + " من " + r.sheetCount + " — " + bt.name,
                            bt.sizeLabel + " · " + bt.fullLabel,
                            listOf(
                                "القطع على اللوح: " + sheet.placements.size,
                                "الهالك: " + fmt(r.wastePct) + "% · القصات: " + sheet.cuts.size
                            ) + cuts,
                            emptyList(),
                            SheetBitmap.draw(ctx, sheet)
                        )
                    )
                }
                if (r.unplaced.isNotEmpty()) {
                    blocks.add(
                        PdfExport.Block(
                            "قطع مش داخلة — " + bt.name,
                            bt.sizeLabel,
                            r.unplaced.take(12).map { up ->
                                up.label + " " + fmt(up.w / 10.0) + " × " + fmt(up.h / 10.0) + " — " + up.reason
                            },
                            emptyList()
                        )
                    )
                }
            }
        }

        if (blocks.isEmpty()) return null
        val totals = ProjectTotalsCalc.of(settings, p.units)
        val file = PdfExport.buildBlocks(
            ctx,
            "خامات المشروع — " + p.name.ifBlank { "من غير اسم" },
            listOf(
                "عدد الوحدات: ${p.units.size}",
                "عدد القطع: ${totals.pieces}",
                "مساحة الخام: ${fmt(totals.areaM2)} م²",
                "إجمالي الشريط: ${fmtM(totals.edgeMeters)} م"
            ),
            listOf(
                PdfExport.Column("م", 0.5f),
                PdfExport.Column("القطعة", 2.0f),
                PdfExport.Column("العرض", 0.9f),
                PdfExport.Column("الارتفاع", 0.9f),
                PdfExport.Column("الكمية", 0.8f),
                PdfExport.Column("شريط", 1.1f)
            ),
            blocks,
            "خامات-المشروع.pdf"
        )
        return file
    }

    /** تفاصيل الوحدة في سطر واحد: قطع + خامة + شريط + اللي النوع بيضيفه. */
    private fun unitBits(u: UnitSpec): String {
        val bits = mutableListOf<String>()
        if (UnitTypes.hasShelves(u.type)) bits += "رفوف ${u.shelfCount}"
        if (UnitTypes.hasDoors(u.type)) bits += "ضلف ${u.doorCount}"
        if (UnitTypes.hasFixedPart(u.type) && u.fixedPart > 0) bits += "ثابت ${fmt(u.fixedPart)} سم"
        if (UnitTypes.hasDrawers(u.type)) bits += "أدراج ${u.drawerCount} × ${fmt(u.drawerHeight)} سم"
        if (u.copies > 1) bits += "عدد ${u.copies}"
        return bits.joinToString(" · ")
    }
}
