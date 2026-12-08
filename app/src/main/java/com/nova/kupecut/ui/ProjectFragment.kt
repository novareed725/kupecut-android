package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import com.nova.kupecut.R
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.Prefs
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.engine.PartWarnings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.ProjectTotalsCalc
import com.nova.kupecut.engine.UnitShortDims
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/** صفحة المشروع: الوحدات الأول في كروت، وبعدها إجمالي الخامات. */
class ProjectFragment : BaseFragment() {

    companion object {
        private const val ARG_ID = "projectId"
        fun newInstance(projectId: String): ProjectFragment = ProjectFragment().apply {
            arguments = Bundle().apply { putString(ARG_ID, projectId) }
        }
    }

    private val projectId: String get() = requireArguments().getString(ARG_ID) ?: ""

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val p = Data.project(projectId)
        if (p == null) {
            content.addView(Ui.heading(ctx, "المشروع مش موجود"))
            return
        }
        Prefs.setLastProjectId(ctx, p.id)

        content.addView(Ui.heading(ctx, p.name.ifBlank { "من غير اسم" }))
        content.addView(Ui.sub(ctx, listOf(p.client, p.description).filter { it.isNotBlank() }.joinToString(" · ")))
        val settings = SettingsStore.load(ctx)
        val totals = ProjectTotalsCalc.of(settings, p.units)

        // الوحدات هي أول حاجة تقابل المستخدم — الملخص بينزل تحت خالص
        if (p.units.isEmpty()) {
            content.addView(emptyCard(ctx))
        } else {
            content.addView(Ui.section(ctx, "وحدات المشروع"))
            p.units.forEachIndexed { index, u ->
                content.addView(unitCard(ctx, p, index, u, settings))
            }
        }
        content.addView(Ui.button(ctx, "إنشاء وحدة جديدة", primary = true) {
            (activity as? MainActivity)?.push(UnitFormFragment.newInstance(p.id))
        })

        content.addView(Ui.section(ctx, "إجمالي خامات المشروع"))
        content.addView(Ui.card(ctx) {
            addView(Ui.kv(ctx, "عدد الوحدات", p.units.size.toString()))
            addView(Ui.kv(ctx, "عدد القطع", totals.pieces.toString()))
            addView(Ui.kv(ctx, "مساحة الخام (م²)", fmt(totals.areaM2)))
            if (totals.edgeByCode.isNotEmpty()) {
                addView(Ui.divider(ctx))
                totals.edgeByCode.toList().sortedByDescending { it.second }.forEach { (code, m) ->
                    addView(Ui.kv(ctx, "${EdgeMeters.describe(code)} (م)", fmtM(m)))
                }
                addView(Ui.kv(ctx, "إجمالي أمتار الشريط (م)", fmtM(totals.edgeMeters)))
            }
        })

        content.addView(Ui.button(ctx, "تقطيع المشروع", primary = true) {
            (activity as? MainActivity)?.push(CutFragment.forProject(projectId))
        })
        content.addView(Ui.button(ctx, "تصدير PDF للمشروع", primary = false) {
            // اختيار أجزاء الـPDF: التلاتة متعلمين صح، وأي واحد يتشال مابيجيش في الملف
            val box = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(ctx.dp(18), ctx.dp(6), ctx.dp(18), 0)
            }
            fun cb(label: String): android.widget.CheckBox = android.widget.CheckBox(ctx).apply {
                text = label
                isChecked = true
                textSize = 15f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                setPadding(0, ctx.dp(4), 0, ctx.dp(4))
            }
            val cbUnits = cb("الوحدات")
            val cbSummary = cb("الملخص")
            val cbCut = cb("التقطيع")
            box.addView(cbUnits)
            box.addView(cbSummary)
            box.addView(cbCut)
            AlertDialog.Builder(ctx)
                .setTitle("الـPDF يشمل إيه؟")
                .setView(box)
                .setPositiveButton("تصدير") { _, _ ->
                    exportPdf(ctx, p, settings, cbUnits.isChecked, cbSummary.isChecked, cbCut.isChecked)
                }
                .setNegativeButton("إلغاء", null)
                .show()
        })

        content.addView(Ui.space(ctx, 8))
        content.addView(Ui.button(ctx, "حذف المشروع", primary = false) {
            AlertDialog.Builder(ctx)
                .setTitle("حذف المشروع")
                .setMessage("هيتحذف المشروع وكل وحداته.")
                .setPositiveButton("حذف") { _, _ ->
                    Data.deleteProject(p.id)
                    Data.save(ctx)
                    (activity as? MainActivity)?.back()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        })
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

    /**
     * كارت الوحدة: الاسم والمقاس والتفاصيل، ومعاهم مربعين 48dp — قلم للتعديل وسلة حمرا للحذف.
     * أي لمسة تانية في الكارت بتفتح الوحدة.
     */
    private fun unitCard(
        ctx: Context,
        p: com.nova.kupecut.model.Project,
        index: Int,
        u: UnitSpec,
        settings: AppSettings
    ): View {
        val t = ProjectTotalsCalc.of(settings, listOf(u))
        val parts = PartsEngine(settings).parts(u)
        val warn = PartWarnings.byIndex(u, parts, settings.chassisHandleDrop)
        val short = warn.isNotEmpty()
        val shortDims = if (short) UnitShortDims.of(u, settings) else emptyList()

        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(20).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            strokeWidth = ctx.dp(if (short) 2 else 1)
            strokeColor = ContextCompat.getColor(ctx, if (short) R.color.warn else R.color.line)
            cardElevation = 0f
            isClickable = true
            isFocusable = true
            minimumHeight = ctx.dp(96)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(12) }
        }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(ctx.dp(14), ctx.dp(12), ctx.dp(14), ctx.dp(12))
        }

        val texts = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(ctx).apply {
            text = UnitTypes.labelOf(u.type)
            textSize = 18f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.bold(ctx)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        val sizeRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, ctx.dp(2), 0, 0)
        }
        // كل مقاس باسمه: عشان اللي ناقص يبان بعينه، مش رقم مجهول في سطر
        val dims = listOf("العرض" to u.width, "الارتفاع" to u.height, "العمق" to u.depth)
        dims.forEachIndexed { i, (label, value) ->
            if (i > 0) sizeRow.addView(TextView(ctx).apply {
                text = "·"
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                setPadding(ctx.dp(6), 0, ctx.dp(6), 0)
            })
            val allBad = shortDims.contains("المقاسات")
            val bad = allBad || shortDims.any { label.startsWith(it) }
            sizeRow.addView(TextView(ctx).apply {
                text = label + " " + fmt(value)
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, if (bad) R.color.warn else R.color.numbers))
                typeface = Ui.semi(ctx)
                fontFeatureSettings = "tnum"
            })
        }
        sizeRow.addView(TextView(ctx).apply {
            text = "سم"
            textSize = 12f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            setPadding(ctx.dp(4), 0, 0, 0)
        })
        texts.addView(sizeRow)
        // سطر صغير جداً: الرفوف والضلف وعدد القطع بس
        val details = mutableListOf<String>()
        if (UnitTypes.hasShelves(u.type)) details += "رفوف ${u.shelfCount}"
        if (UnitTypes.hasDoors(u.type)) details += "ضلف ${u.doorCount}"
        if (UnitTypes.hasDrawers(u.type)) details += "أدراج ${u.drawerCount}"
        details += "${t.pieces} ${Ui.pieces(t.pieces)}"
        texts.addView(TextView(ctx).apply {
            text = details.joinToString(" · ")
            textSize = 11.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, ctx.dp(5), 0, 0)
        })
        // شارة «مقاس ناقص» في سطر لوحدها تحت التفاصيل — مش فوق المقاس
        if (short) {
            texts.addView(Ui.badgeWarn(ctx, UnitShortDims.chip(shortDims)).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = ctx.dp(6) }
            })
        }

        // شريط رفيع بلون النوع — لمسة هادية، مش خلفية كاملة للكارت
        row.addView(View(ctx).apply {
            background = Ui.rounded(ctx, ContextCompat.getColor(ctx, Ui.typeAccent(u.type)), 2)
            layoutParams = LinearLayout.LayoutParams(ctx.dp(4), ctx.dp(34)).apply { marginEnd = ctx.dp(10) }
        })
        row.addView(texts)
        row.addView(Ui.iconButton(
            ctx, R.drawable.ic_edit, R.color.brand_light, R.color.surface_alt, R.color.brand,
            sizeDp = 24, iconDp = 12
        ) {
            (activity as? MainActivity)?.push(UnitFormFragment.newInstance(p.id, index))
        })
        row.addView(Ui.iconButton(
            ctx, R.drawable.ic_delete, R.color.danger, R.color.danger_soft, R.color.danger,
            sizeDp = 24, iconDp = 12
        ) {
            AlertDialog.Builder(ctx)
                .setTitle("حذف الوحدة")
                .setMessage("هتتحذف من المشروع.")
                .setPositiveButton("حذف") { _, _ ->
                    if (index in p.units.indices) p.units.removeAt(index)
                    p.updatedAt = System.currentTimeMillis()
                    Data.save(ctx)
                    rerender()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        })
        card.addView(row)

        // حالة مضغوط: الكارت بيصغر شوية — الحركة هي اللي بتأكد اللمسة، مش اللون لوحده
        card.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.98f).scaleY(0.98f).setDuration(90).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
            }
            false
        }
        card.setOnClickListener {
            (activity as? MainActivity)?.push(UnitFragment.newInstance(p.id, index))
        }
        return card
    }

    /** حالة فاضية: كارت بحواف متقطعة ورسالة واضحة. */
    private fun emptyCard(ctx: Context): View {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(20).toFloat()
            setCardBackgroundColor(android.graphics.Color.TRANSPARENT)
            strokeWidth = 0
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(12) }
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(ctx.dp(24), ctx.dp(32), ctx.dp(24), ctx.dp(32))
            background = Ui.dashed(ctx, ContextCompat.getColor(ctx, R.color.brand), 20)
        }
        inner.addView(TextView(ctx).apply {
            text = "+"
            textSize = 40f
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
            typeface = Ui.bold(ctx)
            gravity = Gravity.CENTER
        })
        inner.addView(TextView(ctx).apply {
            text = "لسه مفيش وحدات في المشروع"
            textSize = 16f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.semi(ctx)
            gravity = Gravity.CENTER
            setPadding(0, ctx.dp(8), 0, 0)
        })
        inner.addView(TextView(ctx).apply {
            text = "ضيف أول وحدة بالمقاسات."
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            gravity = Gravity.CENTER
            setPadding(0, ctx.dp(4), 0, 0)
        })
        card.addView(inner)
        return card
    }

    /** يبني الـPDF بالأجزاء المختارة: صفحات الوحدات، جدول مجمّع لكل القطع المتشابهة، ورسومات التقطيع. */
    private fun exportPdf(
        ctx: Context,
        p: com.nova.kupecut.model.Project,
        settings: AppSettings,
        withUnits: Boolean,
        withSummary: Boolean,
        withCut: Boolean
    ) {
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
                                if (part.edge.isBlank()) "مفيش شريط" else EdgeMeters.describe(part.edge)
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

        if (blocks.isEmpty()) return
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
                PdfExport.Column("شريط الحافة", 2.0f)
            ),
            blocks,
            "خامات-المشروع.pdf"
        )
        (activity as? MainActivity)?.push(PdfPreviewFragment.newInstance(file.absolutePath, "خامات المشروع"))
    }
}
