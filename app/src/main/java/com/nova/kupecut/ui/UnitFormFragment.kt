package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.data.Data
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/** نافذة «إنشاء وحدة جديدة» — الحقول المشتركة + الحقول الخاصة بكل نوع. */
class UnitFormFragment : BaseFragment() {

    companion object {
        private const val ARG_ID = "projectId"
        fun newInstance(projectId: String): UnitFormFragment = UnitFormFragment().apply {
            arguments = Bundle().apply { putString(ARG_ID, projectId) }
        }
    }

    private val projectId: String get() = requireArguments().getString(ARG_ID) ?: ""
    private val draft = UnitSpec(type = UnitTypes.GROUND, copies = 1)

    override fun build() {
        val ctx: Context = requireContext()

        content.addView(Ui.heading(ctx, "إنشاء وحدة جديدة"))
        content.addView(Ui.sub(ctx, "المقاسات بالسنتيمتر. مفيش تحقق من المقاسات — أي رقم بيتحسب زي الموقع."))

        content.addView(typeCard(ctx))

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "المقاسات"))
            addView(Ui.field(ctx, "عدد الوحدات", draft.copies.toString()) { v -> draft.copies = v.toIntOrNull() ?: 0 })
            addView(Ui.field(ctx, "العرض (سم)", fmt(draft.width)) { v -> draft.width = v.toDoubleOrNull() ?: 0.0 })
            addView(Ui.field(ctx, "الارتفاع (سم)", fmt(draft.height)) { v -> draft.height = v.toDoubleOrNull() ?: 0.0 })
            addView(Ui.field(ctx, "العمق (سم)", fmt(draft.depth)) { v -> draft.depth = v.toDoubleOrNull() ?: 0.0 })
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "حقول النوع"))
            if (UnitTypes.hasShelves(draft.type)) {
                addView(Ui.field(ctx, "عدد الرفوف", draft.shelfCount.toString()) { v -> draft.shelfCount = v.toIntOrNull() ?: 0 })
            }
            if (UnitTypes.hasDoors(draft.type)) {
                addView(Ui.field(ctx, "عدد الضلف", draft.doorCount.toString()) { v -> draft.doorCount = v.toIntOrNull() ?: 0 })
            }
            if (UnitTypes.hasFixedPart(draft.type)) {
                addView(Ui.field(ctx, "الجزء الثابت (سم)", fmt(draft.fixedPart)) { v -> draft.fixedPart = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasDrawers(draft.type)) {
                addView(Ui.field(ctx, "عدد الأدراج", draft.drawerCount.toString()) { v -> draft.drawerCount = v.toIntOrNull() ?: 0 })
                addView(Ui.field(ctx, "ارتفاع الدرج (سم)", fmt(draft.drawerHeight)) { v -> draft.drawerHeight = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasDoorTypeChoice(draft.type)) {
                addView(Ui.chips(ctx, "نوع الضلفة", AppSettings.doorTypeOptions(), draft.doorType) { key ->
                    draft.doorType = key
                    rerender()
                })
            }
            if (!UnitTypes.hasShelves(draft.type) && !UnitTypes.hasDoors(draft.type) &&
                !UnitTypes.hasFixedPart(draft.type) && !UnitTypes.hasDrawers(draft.type)
            ) {
                addView(Ui.sub(ctx, "النوع ده مالوش حقول إضافية."))
            }
        })

        content.addView(Ui.button(ctx, "إضافة الوحدة", primary = true) {
            val p = Data.project(projectId) ?: return@button
            p.units.add(draft.copy())
            Data.save(ctx)
            (activity as? MainActivity)?.back()
        })
    }

    private fun typeCard(ctx: Context): android.view.View {
        val card = Ui.card(ctx) {
            addView(Ui.label(ctx, "نوع الوحدة"))

            val supported = ChipGroup(ctx).apply { isSingleSelection = true }
            UnitTypes.all.filter { UnitTypes.isSupported(it.key) }.forEach { t ->
                val chip = Chip(ctx).apply {
                    text = t.label
                    isCheckable = true
                    isChecked = t.key == draft.type
                }
                chip.setOnClickListener {
                    draft.type = t.key
                    rerender()
                }
                supported.addView(chip)
            }
            addView(supported)

            addView(Ui.label(ctx, "باقي الأنواع (قريبًا)"))
            val soon = ChipGroup(ctx).apply { isSingleSelection = true }
            UnitTypes.all.filter { !UnitTypes.isSupported(it.key) }.forEach { t ->
                val chip = Chip(ctx).apply {
                    text = "${t.label} — قريبًا"
                    isCheckable = false
                    isEnabled = false
                    isClickable = false
                }
                soon.addView(chip)
            }
            addView(soon)
        }
        return card
    }
}
