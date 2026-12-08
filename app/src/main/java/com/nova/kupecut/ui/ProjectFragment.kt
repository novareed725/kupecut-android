package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import com.nova.kupecut.data.Data
import com.nova.kupecut.engine.UnitTypes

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

        content.addView(Ui.heading(ctx, p.name.ifBlank { "من غير اسم" }))
        content.addView(Ui.sub(ctx, listOf(p.client, p.description).filter { it.isNotBlank() }.joinToString(" — ")))

        content.addView(Ui.button(ctx, "إنشاء وحدة جديدة", primary = true) {
            (activity as? MainActivity)?.push(UnitFormFragment.newInstance(p.id))
        })

        if (p.units.isEmpty()) {
            content.addView(Ui.card(ctx) {
                addView(Ui.label(ctx, "المشروع فاضي"))
                addView(Ui.sub(ctx, "ضيف أول وحدة بالمقاسات."))
            })
        } else {
            p.units.forEachIndexed { index, u ->
                content.addView(Ui.card(ctx) {
                    addView(Ui.value(ctx, UnitTypes.labelOf(u.type)))
                    addView(Ui.kv(ctx, "المقاس", "${fmt(u.width)} × ${fmt(u.height)} × ${fmt(u.depth)}"))
                    if (UnitTypes.hasShelves(u.type)) addView(Ui.kv(ctx, "عدد الرفوف", u.shelfCount.toString()))
                    if (UnitTypes.hasDoors(u.type)) addView(Ui.kv(ctx, "عدد الضلف", u.doorCount.toString()))
                    if (UnitTypes.hasFixedPart(u.type)) addView(Ui.kv(ctx, "الجزء الثابت", "${fmt(u.fixedPart)} سم"))
                    if (UnitTypes.hasDrawers(u.type)) {
                        addView(Ui.kv(ctx, "عدد الأدراج", u.drawerCount.toString()))
                        addView(Ui.kv(ctx, "ارتفاع الدرج", "${fmt(u.drawerHeight)} سم"))
                    }
                    if (u.copies > 1) addView(Ui.kv(ctx, "عدد الوحدات", u.copies.toString()))
                    addView(Ui.button(ctx, "قائمة الأجزاء", primary = false) {
                        (activity as? MainActivity)?.push(UnitFragment.newInstance(p.id, index))
                    })
                })
            }
        }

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
