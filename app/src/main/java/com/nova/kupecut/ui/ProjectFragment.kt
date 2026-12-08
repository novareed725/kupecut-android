package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.Prefs
import com.nova.kupecut.data.ProjectStatus
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.engine.ProjectTotalsCalc
import com.nova.kupecut.engine.UnitTypes

/** صفحة المشروع: الحالة، إجمالي الخامات، ووحدات المشروع بأزرارها. */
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
        content.addView(Ui.pill(ctx, ProjectStatus.label(p.status)))

        content.addView(Ui.section(ctx, "حالة المشروع"))
        content.addView(Ui.card(ctx) {
            addView(Ui.chips(ctx, "", ProjectStatus.all, p.status) { key ->
                p.status = key
                p.updatedAt = System.currentTimeMillis()
                Data.save(ctx)
                rerender()
            })
        })

        val settings = SettingsStore.load(ctx)
        val totals = ProjectTotalsCalc.of(settings, p.units)

        content.addView(Ui.section(ctx, "إجمالي خامات المشروع"))
        content.addView(Ui.card(ctx) {
            addView(Ui.kv(ctx, "عدد الوحدات", p.units.size.toString()))
            addView(Ui.kv(ctx, "عدد القطع", totals.pieces.toString()))
            addView(Ui.kv(ctx, "مساحة الخام", "${fmt(totals.areaM2)} م²"))
            if (totals.edgeByCode.isNotEmpty()) {
                addView(Ui.divider(ctx))
                totals.edgeByCode.toList().sortedByDescending { it.second }.forEach { (code, m) ->
                    addView(Ui.kv(ctx, EdgeMeters.describe(code), "${fmt(m)} م"))
                }
                addView(Ui.kv(ctx, "إجمالي أمتار الشريط", "${fmt(totals.edgeMeters)} م"))
            }
        })

        content.addView(Ui.button(ctx, "إنشاء وحدة جديدة", primary = true) {
            (activity as? MainActivity)?.push(UnitFormFragment.newInstance(p.id))
        })

        if (p.units.isEmpty()) {
            content.addView(Ui.card(ctx) {
                addView(Ui.value(ctx, "المشروع فاضي"))
                addView(Ui.sub(ctx, "ضيف أول وحدة بالمقاسات."))
            })
        } else {
            content.addView(Ui.section(ctx, "وحدات المشروع"))
            p.units.forEachIndexed { index, u ->
                content.addView(Ui.card(ctx) {
                    addView(Ui.value(ctx, UnitTypes.labelOf(u.type)))
                    addView(Ui.kv(ctx, "المقاس", "${fmt(u.width)} × ${fmt(u.height)} × ${fmt(u.depth)} سم"))
                    if (UnitTypes.hasShelves(u.type)) addView(Ui.kv(ctx, "عدد الرفوف", u.shelfCount.toString()))
                    if (UnitTypes.hasDoors(u.type)) addView(Ui.kv(ctx, "عدد الضلف", u.doorCount.toString()))
                    if (UnitTypes.hasFixedPart(u.type)) addView(Ui.kv(ctx, "الجزء الثابت", "${fmt(u.fixedPart)} سم"))
                    if (UnitTypes.hasDrawers(u.type)) {
                        addView(Ui.kv(ctx, "عدد الأدراج", u.drawerCount.toString()))
                        addView(Ui.kv(ctx, "ارتفاع الدرج", "${fmt(u.drawerHeight)} سم"))
                    }
                    if (u.copies > 1) addView(Ui.kv(ctx, "عدد الوحدات", u.copies.toString()))
                    addView(Ui.button(ctx, "قائمة الأجزاء", primary = true) {
                        (activity as? MainActivity)?.push(UnitFragment.newInstance(p.id, index))
                    })
                    addView(Ui.button(ctx, "نسخ الوحدة", primary = false) {
                        Data.duplicateUnit(ctx, p.id, index)
                        rerender()
                    })
                    addView(Ui.button(ctx, "تعديل الوحدة", primary = false) {
                        (activity as? MainActivity)?.push(UnitFormFragment.newInstance(p.id, index))
                    })
                    addView(Ui.button(ctx, "حذف الوحدة", primary = false) {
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
                })
            }
        }

        content.addView(Ui.button(ctx, "تصدير PDF للمشروع", primary = false) {
            val rows = p.units.mapIndexed { i, one ->
                val t = ProjectTotalsCalc.of(settings, listOf(one))
                listOf(
                    (i + 1).toString(),
                    UnitTypes.labelOf(one.type),
                    "${fmt(one.width)} × ${fmt(one.height)} × ${fmt(one.depth)}",
                    t.pieces.toString(),
                    fmt(t.edgeMeters)
                )
            }
            val file = PdfExport.build(
                ctx,
                "خامات المشروع — " + p.name.ifBlank { "من غير اسم" },
                listOf(
                    "عدد الوحدات: ${p.units.size}",
                    "عدد القطع: ${totals.pieces}",
                    "مساحة الخام: ${fmt(totals.areaM2)} م²",
                    "إجمالي الشريط: ${fmt(totals.edgeMeters)} م"
                ),
                listOf(
                    PdfExport.Column("م", 0.5f),
                    PdfExport.Column("الوحدة", 2.0f),
                    PdfExport.Column("المقاس", 1.6f),
                    PdfExport.Column("القطع", 0.9f),
                    PdfExport.Column("الشريط (م)", 1.2f)
                ),
                rows,
                "خامات-المشروع.pdf"
            )
            (activity as? MainActivity)?.push(PdfPreviewFragment.newInstance(file.absolutePath, "خامات المشروع"))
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
}
