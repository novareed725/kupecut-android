package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.nova.kupecut.R
import com.nova.kupecut.data.BoardType
import com.nova.kupecut.data.BoardTypesStore
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.Nesting
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/**
 * شاشة التقطيع: بتاخد قطع الوحدة (أو كل وحدات المشروع) وتوزّعها على أنواع الألواح،
 * كل نوع على ألواحه لوحده، وتطلّع عدد الألواح ورسمة كل لوح وتسلسل القص.
 * «تقطيع سريع» بيفتحها على وحدة واحدة بأبعادها جاهزة.
 */
class CutFragment : BaseFragment() {

    companion object {
        private const val ARG_PROJECT = "projectId"
        private const val ARG_UNIT = "unitIndex"

        /** تقطيع سريع لوحدة واحدة. */
        fun quick(projectId: String, unitIndex: Int): CutFragment = CutFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_PROJECT, projectId)
                putInt(ARG_UNIT, unitIndex)
            }
        }

        /** تقطيع كل وحدات المشروع. */
        fun forProject(projectId: String): CutFragment = quick(projectId, -1)
    }

    private val projectId: String get() = requireArguments().getString(ARG_PROJECT) ?: ""
    private val unitIndex: Int get() = requireArguments().getInt(ARG_UNIT, -1)

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val project = Data.project(projectId)
        val settings = SettingsStore.load(ctx)
        val types = BoardTypesStore.load(ctx)
        val typeById = types.associateBy { it.id }

        val units: List<UnitSpec> = if (unitIndex >= 0) {
            listOfNotNull(project?.units?.getOrNull(unitIndex))
        } else {
            project?.units.orEmpty()
        }

        content.addView(Ui.heading(ctx, if (unitIndex >= 0) "تقطيع سريع" else "التقطيع"))
        content.addView(
            Ui.sub(
                ctx,
                if (unitIndex >= 0) "الوحدة: " + (units.firstOrNull()?.let { UnitTypes.labelOf(it.type) } ?: "—")
                else "المشروع: " + (project?.name?.ifBlank { "من غير اسم" } ?: "—")
            )
        )

        if (units.isEmpty()) {
            content.addView(Ui.card(ctx) { addView(Ui.sub(ctx, "مفيش وحدات تتقطّع.")) })
            return
        }

        // قطع كل وحدة على نوع لوحها، والعدد بيعمل وحدات كاملة
        val byType = linkedMapOf<String, MutableList<Nesting.Piece>>()
        var skippedParts = 0
        val skippedUnits = sortedSetOf<Int>()
        units.forEachIndexed { ui, u ->
            val copies = if (u.copies > 0) u.copies else 1
            val parts = PartsEngine(settings).parts(u)
            parts.forEach { p ->
                val typeId = when (p.name) {
                    "ضلفة" -> u.doorBoardType
                    "ظهر" -> u.backBoardType
                    else -> u.chassisBoardType
                }.let { if (typeById.containsKey(it)) it else BoardType.DEFAULT_ID }
                val wMm = Math.round(p.width * 10.0).toInt()
                val hMm = Math.round(p.height * 10.0).toInt()
                if (wMm <= 0 || hMm <= 0) {
                    skippedParts++
                    skippedUnits += ui + 1
                    return@forEach
                }
                val list = byType.getOrPut(typeId) { mutableListOf() }
                for (c in 1..copies) {
                    list.add(
                        Nesting.Piece(
                            id = "$ui:$c:${p.name}",
                            label = p.name,
                            unitNo = ui + 1,
                            wMm = wMm,
                            hMm = hMm,
                            qty = p.qty,
                            edge = p.edge
                        )
                    )
                }
            }
        }

        var totalBoards = 0
        var totalWaste = 0.0
        var totalCuts = 0
        var anyUnplaced = false

        val results = byType.map { (typeId, pieces) ->
            val bt = typeById[typeId] ?: BoardType.basic()
            val board = Nesting.Board(
                typeId = typeId,
                wMm = Math.round(bt.widthCm * 10.0).toInt(),
                hMm = Math.round(bt.heightCm * 10.0).toInt(),
                kerfMm = Math.round(settings.kerfMm).toInt(),
                trimMm = Math.round(settings.trimCm * 10.0).toInt(),
                minRemnantMm = Math.round(settings.minRemnantCm * 10.0).toInt()
            )
            val r = Nesting.nest(pieces, board)
            totalBoards += r.sheetCount
            totalWaste += r.wastePct
            totalCuts += r.cutCount
            if (!r.ok) anyUnplaced = true
            bt to r
        }

        content.addView(Ui.card(ctx) {
            addView(Ui.cardTitle(ctx, "الملخص"))
            addView(Ui.kv(ctx, "عدد الألواح", totalBoards.toString()))
            addView(Ui.kv(ctx, "أنواع الألواح المستخدمة", results.size.toString()))
            if (skippedParts > 0) {
                addView(
                    Ui.warn(
                        ctx,
                        "$skippedParts قطعة اتجاهلت لأن مقاسها صفر أو سالب — الوحدات: " +
                            skippedUnits.joinToString("، ")
                    )
                )
            }
            addView(Ui.kv(ctx, "عدد القصات", totalCuts.toString()))
            addView(
                Ui.kv(
                    ctx, "متوسط الهالك",
                    fmt(if (results.isEmpty()) 0.0 else totalWaste / results.size) + "%"
                )
            )
            if (anyUnplaced) addView(Ui.warn(ctx, "فيه قطع أكبر من اللوح — شوفها تحت."))
        })

        results.forEach { (bt, r) ->
            content.addView(Ui.card(ctx) {
                addView(Ui.cardTitle(ctx, "لوح: " + bt.name + " · " + bt.sizeLabel))
                addView(
                    Ui.sub(
                        ctx,
                        "الألواح: " + r.sheetCount + " · الهالك: " + fmt(r.wastePct) + "% · القصات: " + r.cutCount
                    )
                )
            })
            r.unplaced.forEach { up ->
                content.addView(Ui.card(ctx) {
                    addView(Ui.warn(ctx, "قطعة مش داخلة: " + up.label + " " + mmCm(up.w) + " × " + mmCm(up.h) + " — " + up.reason))
                })
            }
            r.sheets.forEach { sheet ->
                content.addView(Ui.card(ctx) {
                    addView(Ui.cardTitle(ctx, "لوح " + sheet.index + " من " + r.sheetCount))
                    val pieceArea = sheet.placements.sumOf { it.w.toLong() * it.h }
                    val boardArea = sheet.boardW.toLong() * sheet.boardH
                    val sheetWaste = if (boardArea == 0L) 0.0 else (boardArea - pieceArea) * 100.0 / boardArea
                    addView(
                        Ui.sub(
                            ctx,
                            "عدد القطع على اللوح: " + sheet.placements.size +
                                " · هالك اللوح: " + fmt(sheetWaste) + "%"
                        )
                    )
                    val v = SheetView(ctx, sheet)
                    v.layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(230)
                    )
                    addView(v)
                    if (sheet.cuts.isNotEmpty()) {
                        addView(Ui.sub(ctx, "تسلسل القص"))
                        addView(
                            Ui.tableRow(
                                ctx, listOf("م", "القص", "على", "بيطلّع"),
                                floatArrayOf(0.5f, 1.2f, 1f, 2.4f), true
                            )
                        )
                        sheet.cuts.take(14).forEach { c ->
                            addView(
                                Ui.tableRow(
                                    ctx,
                                    listOf(
                                        c.index.toString(),
                                        if (c.vertical) "رأسي" else "أفقي",
                                        mmCm(c.atMm),
                                        c.produces
                                    ),
                                    floatArrayOf(0.5f, 1.2f, 1f, 2.4f), false
                                )
                            )
                        }
                        if (sheet.cuts.size > 14) {
                            addView(Ui.sub(ctx, "و" + (sheet.cuts.size - 14) + " قص كمان."))
                        }
                    }
                })
            }
        }
    }

    private fun mmCm(mm: Int): String {
        val v = mm / 10.0
        val r = Math.round(v * 10.0) / 10.0
        return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
    }

    /** رسمة لوح: القطع بمقاساتها وأسمائها على مقاس اللوح. */
    private class SheetView(ctx: Context, private val sheet: Nesting.Sheet) : View(ctx) {

        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val text = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onDraw(canvas: Canvas) {
            val dens = resources.displayMetrics.density
            val pad = 6f * dens
            val availW = width - pad * 2
            val availH = height - pad * 2
            val bw = sheet.boardW.toFloat()
            val bh = sheet.boardH.toFloat()
            val sc = minOf(availW / bw, availH / bh)
            val ox = pad + (availW - bw * sc) / 2f
            val oy = pad + (availH - bh * sc) / 2f

            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#F6F1E8")
            canvas.drawRect(ox, oy, ox + bw * sc, oy + bh * sc, p)

            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.2f * dens
            p.color = Color.parseColor("#C9BFAE")
            canvas.drawRect(ox, oy, ox + bw * sc, oy + bh * sc, p)

            text.color = ContextCompat.getColor(context, R.color.ink)
            text.textSize = 9f * dens
            text.textAlign = Paint.Align.CENTER

            sheet.placements.forEach { pl ->
                val l = ox + pl.x * sc
                val t = oy + pl.y * sc
                val r = l + pl.w * sc
                val b = t + pl.h * sc
                p.style = Paint.Style.FILL
                p.color = Color.parseColor(if (pl.rotated) "#D7EFEA" else "#E4F4F1")
                canvas.drawRect(l + 1f, t + 1f, r - 1f, b - 1f, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1f * dens
                p.color = ContextCompat.getColor(context, R.color.brand)
                canvas.drawRect(l + 1f, t + 1f, r - 1f, b - 1f, p)
                if ((r - l) > 46f * dens && (b - t) > 18f * dens) {
                    canvas.drawText(pl.label, (l + r) / 2f, (t + b) / 2f + 3f * dens, text)
                }
            }
        }
    }
}
