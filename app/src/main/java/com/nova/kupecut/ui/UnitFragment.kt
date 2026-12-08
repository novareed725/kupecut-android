package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.nova.kupecut.R
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.engine.PartWarnings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.ProjectTotalsCalc
import com.nova.kupecut.engine.UnitTypes

/** قايمة أجزاء الوحدة: شريط الحافة واضح، علامة «اتقطعت»، وتفاصيل لكل قطعة. */
class UnitFragment : BaseFragment() {

    companion object {
        private const val ARG_ID = "projectId"
        private const val ARG_INDEX = "unitIndex"
        fun newInstance(projectId: String, unitIndex: Int): UnitFragment = UnitFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_ID, projectId)
                putInt(ARG_INDEX, unitIndex)
            }
        }
    }

    private val projectId: String get() = requireArguments().getString(ARG_ID) ?: ""
    private val unitIndex: Int get() = requireArguments().getInt(ARG_INDEX, -1)

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val p = Data.project(projectId)
        val u = p?.units?.getOrNull(unitIndex)
        if (p == null || u == null) {
            content.addView(Ui.heading(ctx, "الوحدة مش موجودة"))
            return
        }

        content.addView(Ui.heading(ctx, UnitTypes.labelOf(u.type)))
        content.addView(Ui.sub(ctx, UnitTypes.byKey(u.type)?.group ?: ""))

        content.addView(Ui.card(ctx) {
            addView(Ui.kv(ctx, "العرض", "${fmt(u.width)} سم"))
            addView(Ui.kv(ctx, "الارتفاع", "${fmt(u.height)} سم"))
            addView(Ui.kv(ctx, "العمق", "${fmt(u.depth)} سم"))
            if (UnitTypes.hasShelves(u.type)) addView(Ui.kv(ctx, "عدد الرفوف", u.shelfCount.toString()))
            if (UnitTypes.hasDoors(u.type)) addView(Ui.kv(ctx, "عدد الضلف", u.doorCount.toString()))
            if (UnitTypes.hasFixedPart(u.type)) addView(Ui.kv(ctx, "الجزء الثابت", "${fmt(u.fixedPart)} سم"))
            if (UnitTypes.hasDrawers(u.type)) {
                addView(Ui.kv(ctx, "عدد الأدراج", u.drawerCount.toString()))
                addView(Ui.kv(ctx, "ارتفاع الدرج", "${fmt(u.drawerHeight)} سم"))
            }
            if (u.copies > 1) addView(Ui.kv(ctx, "عدد الوحدات", u.copies.toString()))
        })

        val settings = SettingsStore.load(ctx)
        val parts = PartsEngine(settings).parts(u)
        val waste = settings.edgeBandingWastePerSize
        val warnings = PartWarnings.byIndex(u, parts, settings.chassisHandleDrop)

        content.addView(Ui.button(ctx, "تصدير PDF للوحدة", primary = false) {
            val rows = parts.mapIndexed { i, part ->
                val warn = warnings[i]
                listOf(
                    (i + 1).toString(),
                    if (warn == null) part.name else part.name + " " + PartWarnings.MARK,
                    fmt(part.width),
                    fmt(part.height),
                    part.qty.toString(),
                    EdgeMeters.describe(part.edge)
                )
            }
            val file = PdfExport.build(
                ctx,
                "أجزاء الوحدة — " + UnitTypes.labelOf(u.type),
                listOf(
                    "المقاس: ${fmt(u.width)} × ${fmt(u.height)} × ${fmt(u.depth)} سم",
                    "عدد القطع: ${parts.sumOf { it.qty }}",
                    "مساحة الخام: ${fmt(ProjectTotalsCalc.of(settings, listOf(u)).areaM2)} م²",
                    "إجمالي الشريط: ${fmtM(EdgeMeters.total(parts, waste))} م"
                ) + if (warnings.isEmpty()) emptyList() else listOf(
                    "${PartWarnings.MARK} = مقاس غير منطقي — الأرقام زي ما هي، مفيش أي تغيير في الحساب"
                ),
                listOf(
                    PdfExport.Column("م", 0.5f),
                    PdfExport.Column("القطعة", 2.0f),
                    PdfExport.Column("العرض", 0.9f),
                    PdfExport.Column("الارتفاع", 0.9f),
                    PdfExport.Column("الكمية", 0.8f),
                    PdfExport.Column("شريط الحافة", 2.0f)
                ),
                rows,
                "أجزاء-الوحدة-${UnitTypes.labelOf(u.type)}-${fmt(u.width)}x${fmt(u.height)}.pdf",
                UnitDrawing.bitmap(ctx, u, settings, 640, 400)
            )
            (activity as? MainActivity)?.push(PdfPreviewFragment.newInstance(file.absolutePath, "أجزاء الوحدة"))
        })
        content.addView(Ui.card(ctx) {
            addView(Ui.value(ctx, "رسمة الوحدة"))
            addView(Ui.sub(ctx, "منظر أمامي بالمقاسات — للتوضيح بس."))
            val img = android.widget.ImageView(ctx)
            img.layoutParams = android.widget.LinearLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(210)
            )
            img.scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            img.setImageBitmap(UnitDrawing.bitmap(ctx, u, settings, ctx.dp(330), ctx.dp(210)))
            addView(img)
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.value(ctx, "قائمة الأجزاء"))
            addView(Ui.sub(ctx, "القياسات بالسنتيمتر — العرض × الارتفاع. دوس على أي سطر تشوف تفاصيله."))
            if (parts.isEmpty()) {
                addView(Ui.sub(ctx, "النوع ده مش محسوب في النسخة الأولى."))
                return@card
            }

            addView(headerRow(ctx))
            parts.forEachIndexed { i, part ->
                val warn = warnings[i]
                addView(partRow(ctx, u.cutMarks, i, part.name + if (warn == null) "" else " " + PartWarnings.MARK,
                    fmt(part.width), fmt(part.height), part.qty.toString(),
                    if (part.edge.isBlank()) "—" else EdgeMeters.describe(part.edge), part, waste))
                if (warn != null) addView(Ui.warn(ctx, "تحذير: $warn — الرقم زي ما هو."))
            }

            val cutCount = parts.indices.count { u.cutMarks[it] == true }
            addView(Ui.divider(ctx))
            addView(Ui.kv(ctx, "عدد سطور الأجزاء", parts.size.toString()))
            addView(Ui.kv(ctx, "إجمالي القطع", parts.sumOf { it.qty }.toString()))
            addView(Ui.kv(ctx, "اتقطعت", "$cutCount من ${parts.size} سطور"))
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.value(ctx, "شريط الحافة"))
            addView(Ui.sub(ctx, "الهدر ${fmt(waste)} سم لكل جنب مشرّط، والمفحار مش بيضيف أمتار."))
            val byCode = EdgeMeters.byCode(parts, waste)
            if (byCode.isEmpty()) {
                addView(Ui.sub(ctx, "مفيش أجزاء عليها شريط."))
            } else {
                byCode.toList().sortedByDescending { it.second }.forEach { (code, m) ->
                    addView(Ui.kv(ctx, "${EdgeMeters.describe(code)} (م)", fmtM(m)))
                }
                addView(Ui.divider(ctx))
                addView(Ui.kv(ctx, "إجمالي الشريط (م)", fmtM(EdgeMeters.total(parts, waste))))
                addView(Ui.sub(ctx, "العرض هو الطول في الورقة، والارتفاع هو العرض."))
                addView(Ui.kv(ctx, "عدد الأجناب المشرّطة", EdgeMeters.totalSides(parts).toString()))
            }
        })

        content.addView(Ui.button(ctx, "نسخ الوحدة", primary = false) {
            Data.duplicateUnit(ctx, projectId, unitIndex)
            (activity as? MainActivity)?.back()
        })
        content.addView(Ui.button(ctx, "تعديل الوحدة", primary = false) {
            (activity as? MainActivity)?.push(UnitFormFragment.newInstance(projectId, unitIndex))
        })
        content.addView(Ui.button(ctx, "حذف الوحدة", primary = false) {
            AlertDialog.Builder(ctx)
                .setTitle("حذف الوحدة")
                .setMessage("هتتحذف من المشروع.")
                .setPositiveButton("حذف") { _, _ ->
                    if (unitIndex in p.units.indices) p.units.removeAt(unitIndex)
                    Data.save(ctx)
                    (activity as? MainActivity)?.back()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        })
    }

    private fun cell(ctx: Context, text: String, weight: Float, bold: Boolean = false, size: Float = 15f): TextView =
        TextView(ctx).apply {
            this.text = text
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            if (bold) setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
        }

    private fun headerRow(ctx: Context): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(ctx.dp(4), ctx.dp(8), ctx.dp(4), ctx.dp(8))
            background = Ui.rounded(ctx, ContextCompat.getColor(ctx, R.color.brand_soft), 10)
        }
        row.addView(TextView(ctx).apply { layoutParams = LinearLayout.LayoutParams(ctx.dp(40), 1) })
        row.addView(cell(ctx, "القطعة", 1.7f, true, 14f))
        row.addView(cell(ctx, "العرض", 0.9f, true, 14f))
        row.addView(cell(ctx, "الارتفاع", 0.9f, true, 14f))
        row.addView(cell(ctx, "الكمية", 0.7f, true, 14f))
        row.addView(cell(ctx, "شريط الحافة", 1.5f, true, 14f))
        return row
    }

    private fun partRow(
        ctx: Context,
        marks: MutableMap<Int, Boolean>,
        index: Int,
        name: String,
        width: String,
        height: String,
        qty: String,
        edgeText: String,
        part: com.nova.kupecut.model.Part,
        waste: Double
    ): LinearLayout {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(ctx.dp(4), ctx.dp(4), ctx.dp(4), ctx.dp(4))
        }
        val cb = CheckBox(ctx).apply {
            isChecked = marks[index] == true
            layoutParams = LinearLayout.LayoutParams(ctx.dp(40), ViewGroup.LayoutParams.WRAP_CONTENT)
            setOnCheckedChangeListener { _, v ->
                marks[index] = v
                Data.save(ctx)
            }
        }
        row.addView(cb)
        row.addView(cell(ctx, name, 1.7f, true))
        row.addView(cell(ctx, numText(width), 0.9f))
        row.addView(cell(ctx, numText(height), 0.9f))
        row.addView(cell(ctx, qty, 0.7f))
        row.addView(cell(ctx, edgeText, 1.5f, false, 13.5f))

        val details = TextView(ctx).apply {
            text = "المقاس ${numText(width)} × ${numText(height)} سم · الكمية ${qty} · الشريط ${part.edge.ifBlank { "مفيش" }} · أمتار الشريط للقطعة ${fmtM(EdgeMeters.meters(part, waste))} م"
            textSize = 13.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            setPadding(ctx.dp(46), ctx.dp(2), ctx.dp(4), ctx.dp(6))
            visibility = View.GONE
        }
        row.setOnClickListener {
            details.visibility = if (details.visibility == View.GONE) View.VISIBLE else View.GONE
        }

        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        wrap.addView(row)
        wrap.addView(details)
        return wrap
    }
}
