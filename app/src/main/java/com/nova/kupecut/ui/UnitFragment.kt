package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.engine.PartWarnings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.UnitTypes

/** صفحة الوحدة: كروت المقاسات + قائمة الأجزاء. */
class UnitFragment : BaseFragment() {

    companion object {
        private const val ARG_ID = "projectId"
        private const val ARG_INDEX = "unitIndex"
        fun newInstance(projectId: String, index: Int): UnitFragment = UnitFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_ID, projectId)
                putInt(ARG_INDEX, index)
            }
        }
    }

    private val projectId: String get() = requireArguments().getString(ARG_ID) ?: ""
    private val index: Int get() = requireArguments().getInt(ARG_INDEX, -1)

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val p = Data.project(projectId)
        val u = p?.units?.getOrNull(index)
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

        content.addView(Ui.card(ctx) {
            addView(Ui.value(ctx, "قائمة الأجزاء"))
            addView(Ui.sub(ctx, "القياسات بالسنتيمتر — العرض × الارتفاع."))
            if (parts.isEmpty()) {
                addView(Ui.sub(ctx, "النوع ده مش محسوب في النسخة الأولى."))
                return@card
            }
            val warnings = PartWarnings.byIndex(u, parts)
            val weights = floatArrayOf(0.5f, 2.1f, 0.9f, 0.9f, 0.7f, 0.9f)
            addView(Ui.tableRow(ctx, listOf("م", "القطعة", "العرض", "الارتفاع", "الكمية", "الشريط"), weights, true))
            parts.forEachIndexed { i, part ->
                val warn = warnings[i]
                addView(Ui.tableRow(ctx, listOf(
                    (i + 1).toString(),
                    if (warn == null) part.name else part.name + " " + PartWarnings.MARK,
                    fmt(part.width),
                    fmt(part.height),
                    part.qty.toString(),
                    part.edge.ifBlank { "—" }
                ), weights, false))
                if (warn != null) addView(Ui.warn(ctx, "تحذير: $warn — الرقم زي ما هو."))
            }
            addView(Ui.space(ctx, 6))
            addView(Ui.kv(ctx, "عدد سطور الأجزاء", parts.size.toString()))
            addView(Ui.kv(ctx, "إجمالي القطع", parts.sumOf { it.qty }.toString()))

            val waste = settings.edgeBandingWastePerSize
            addView(Ui.space(ctx, 6))
            addView(Ui.label(ctx, "شريط الحافة (هدر ${fmt(waste)} سم لكل جنب)"))
            val byCode = EdgeMeters.byCode(parts, waste)
            if (byCode.isEmpty()) {
                addView(Ui.sub(ctx, "مفيش أجزاء عليها شريط."))
            } else {
                byCode.toList().sortedByDescending { it.second }.forEach { (code, m) ->
                    addView(Ui.kv(ctx, "$code — ${EdgeMeters.describe(code)}", "${fmt(m)} م"))
                }
                addView(Ui.kv(ctx, "إجمالي الشريط", "${fmt(EdgeMeters.total(parts, waste))} م"))
                addView(Ui.kv(ctx, "عدد الأجناب المشرّطة", EdgeMeters.totalSides(parts).toString()))
            }
        })

        content.addView(Ui.button(ctx, "حذف الوحدة", primary = false) {
            AlertDialog.Builder(ctx)
                .setTitle("حذف الوحدة")
                .setMessage("هتتحذف الوحدة من المشروع.")
                .setPositiveButton("حذف") { _, _ ->
                    if (index in p.units.indices) {
                        p.units.removeAt(index)
                        Data.save(ctx)
                    }
                    (activity as? MainActivity)?.back()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        })
    }
}
