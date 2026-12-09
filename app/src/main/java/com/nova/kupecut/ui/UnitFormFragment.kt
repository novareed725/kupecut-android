package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.data.BoardType
import com.nova.kupecut.data.BoardTypesStore
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/** إنشاء أو تعديل وحدة — الحقول المشتركة + الحقول الخاصة بالنوع. */
class UnitFormFragment : BaseFragment() {

    companion object {
        private const val ARG_ID = "projectId"
        private const val ARG_EDIT = "editIndex"
        fun newInstance(projectId: String, editIndex: Int = -1): UnitFormFragment = UnitFormFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_ID, projectId)
                putInt(ARG_EDIT, editIndex)
            }
        }
    }

    private val projectId: String get() = requireArguments().getString(ARG_ID) ?: ""
    private val editIndex: Int get() = requireArguments().getInt(ARG_EDIT, -1)

    private var draft: UnitSpec = UnitSpec(type = UnitTypes.GROUND, copies = 1)
    private var loaded = false

    override fun build() {
        val ctx: Context = requireContext()
        if (!loaded) {
            loaded = true
            val existing = Data.project(projectId)?.units?.getOrNull(editIndex)
            if (existing != null) draft = existing.copy(cutMarks = mutableMapOf())
            // الوحدة الجديدة بتاخد سمك الإعدادات الحالي وقت إنشائها، وبعدها بتحتفظ بيه
            if (existing == null && draft.boardThicknessMm == null) {
                draft.boardThicknessMm = currentThicknessMm(ctx)
            }
        }

        content.addView(Ui.heading(ctx, if (editIndex >= 0) "تعديل الوحدة" else "إنشاء وحدة جديدة"))
        content.addView(Ui.sub(ctx, "المقاسات بالسنتيمتر. الأرقام بتتحسب زي الموقع بالظبط."))

        content.addView(typeCard(ctx))

        content.addView(boardCard(ctx))

        content.addView(Ui.card(ctx) {
            addView(Ui.section(ctx, "المقاسات"))
            addView(Ui.field(ctx, "عدد الوحدات", draft.copies.toString()) { v -> draft.copies = v.toIntOrNull() ?: 0 })
            addView(Ui.field(ctx, "العرض (سم)", fmt(draft.width)) { v -> draft.width = v.toDoubleOrNull() ?: 0.0 })
            addView(Ui.field(ctx, "الارتفاع (سم)", fmt(draft.height)) { v -> draft.height = v.toDoubleOrNull() ?: 0.0 })
            addView(Ui.field(ctx, "العمق (سم)", fmt(draft.depth)) { v -> draft.depth = v.toDoubleOrNull() ?: 0.0 })
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.section(ctx, "حقول النوع"))
            var any = false
            if (UnitTypes.hasShelves(draft.type)) {
                any = true
                addView(Ui.field(ctx, "عدد الرفوف", draft.shelfCount.toString()) { v -> draft.shelfCount = v.toIntOrNull() ?: 0 })
            }
            if (UnitTypes.hasDoors(draft.type)) {
                any = true
                addView(Ui.field(ctx, "عدد الضلف", draft.doorCount.toString()) { v -> draft.doorCount = v.toIntOrNull() ?: 0 })
            }
            if (UnitTypes.hasFixedPart(draft.type)) {
                any = true
                addView(Ui.field(ctx, "الجزء الثابت (سم)", fmt(draft.fixedPart)) { v -> draft.fixedPart = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasDrawers(draft.type)) {
                any = true
                addView(Ui.field(ctx, "عدد الأدراج", draft.drawerCount.toString()) { v -> draft.drawerCount = v.toIntOrNull() ?: 0 })
            }
            if (UnitTypes.showsDrawerHeight(draft.type)) {
                any = true
                addView(Ui.field(ctx, "ارتفاع الدرج (سم)", fmt(draft.drawerHeight)) { v -> draft.drawerHeight = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasOven(draft.type)) {
                any = true
                addView(Ui.field(ctx, "ارتفاع الفرن (سم)", fmt(draft.ovenHeight)) { v -> draft.ovenHeight = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasMicrowave(draft.type)) {
                any = true
                addView(Ui.field(ctx, "ارتفاع الميكروويف (سم)", fmt(draft.microwaveHeight)) { v -> draft.microwaveHeight = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasVent(draft.type)) {
                any = true
                addView(Ui.field(ctx, "ارتفاع الشفاط (سم)", fmt(draft.ventHeight)) { v -> draft.ventHeight = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasFlipHeight(draft.type)) {
                any = true
                addView(Ui.field(ctx, "ارتفاع القلاب (سم)", fmt(draft.flipHeight)) { v -> draft.flipHeight = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.isCorner(draft.type)) {
                any = true
                addView(Ui.field(ctx, "العرض ٢ (سم)", fmt(draft.width2)) { v -> draft.width2 = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "العمق ٢ (سم)", fmt(draft.depth2)) { v -> draft.depth2 = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasShelfCount2(draft.type)) {
                any = true
                addView(Ui.field(ctx, "عدد رفوف ٢", draft.shelfCount2.toString()) { v -> draft.shelfCount2 = v.toIntOrNull() ?: 0 })
            }
            if (UnitTypes.hasDivisionFields(draft.type)) {
                any = true
                addView(Ui.field(ctx, "عمق القطوع العمودية (سم)", fmt(draft.verticalCutDepth)) { v -> draft.verticalCutDepth = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "عمق القطوع الأفقية (سم)", fmt(draft.horizontalCutDepth)) { v -> draft.horizontalCutDepth = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "عدد وحدات الأدراج", draft.drawerUnitCount.toString()) { v -> draft.drawerUnitCount = v.toIntOrNull() ?: 0 })
                addView(Ui.field(ctx, "عرض الفيلر (سم)", fmt(draft.fillerWidth)) { v -> draft.fillerWidth = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasSideShelfFields(draft.type)) {
                any = true
                addView(Ui.field(ctx, "عمق القاطع الرأسي (سم)", fmt(draft.verticalPartitionDepth)) { v -> draft.verticalPartitionDepth = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "ارتفاع القاطع الرأسي (سم)", fmt(draft.verticalPartitionHeight)) { v -> draft.verticalPartitionHeight = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "عمق القاطع الأفقي (سم)", fmt(draft.horizontalPartitionDepth)) { v -> draft.horizontalPartitionDepth = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "عرض الأرفف الصغيرة (سم)", fmt(draft.smallShelfWidth)) { v -> draft.smallShelfWidth = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "عدد الأرفف الصغيرة", draft.smallShelfCount.toString()) { v -> draft.smallShelfCount = v.toIntOrNull() ?: 0 })
                addView(Ui.field(ctx, "عدد الأرفف الكبيرة", draft.largeShelfCount.toString()) { v -> draft.largeShelfCount = v.toIntOrNull() ?: 0 })
                addView(Ui.field(ctx, "ارتفاع الضلفة العلوية (سم)", fmt(draft.upperDoorHeight)) { v -> draft.upperDoorHeight = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasTandemLength(draft.type)) {
                any = true
                addView(Ui.field(ctx, "طول التاندوم (سم)", fmt(draft.tandemLength)) { v -> draft.tandemLength = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasCustomDrawerFields(draft.type)) {
                any = true
                addView(Ui.field(ctx, "ارتفاع وش الدرج ١ (سم)", fmt(draft.faceHeight1)) { v -> draft.faceHeight1 = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "ارتفاع وش الدرج ٢ (سم)", fmt(draft.faceHeight2)) { v -> draft.faceHeight2 = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "ارتفاع وش الدرج ٣ (سم)", fmt(draft.faceHeight3)) { v -> draft.faceHeight3 = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "طول المجرى (سم)", fmt(draft.slideLength)) { v -> draft.slideLength = v.toDoubleOrNull() ?: 0.0 })
                addView(Ui.field(ctx, "خصم عرض المجرى (سم)", fmt(draft.slideWidthDeduction)) { v -> draft.slideWidthDeduction = v.toDoubleOrNull() ?: 0.0 })
            }
            if (UnitTypes.hasDoorTypeChoice(draft.type)) {
                any = true
                addView(Ui.chips(ctx, "نوع الضلفة", AppSettings.doorTypeOptions(), draft.doorType) { key ->
                    draft.doorType = key
                    rerender()
                })
            }
            if (!any) addView(Ui.sub(ctx, "النوع ده مالوش حقول إضافية."))
        })

        content.addView(Ui.button(ctx, if (editIndex >= 0) "حفظ التعديلات" else "إضافة الوحدة", primary = true) {
            val p = Data.project(projectId) ?: return@button
            // «عدد الوحدات» بيعمل وحدات كاملة بنفس التفاصيل، مش رقم في الخانة
            val n = draft.copies.coerceAtLeast(1)
            val one = draft.copy(copies = 1)
            if (editIndex in p.units.indices) p.units[editIndex] = one
            else p.units.add(one)
            for (k in 2..n) p.units.add(one.copy())
            p.updatedAt = System.currentTimeMillis()
            Data.save(ctx)
            (activity as? MainActivity)?.back()
        })
    }

    /** سمك الإعدادات الحالي بالمليمتر. */
    private fun currentThicknessMm(ctx: Context): Double =
        Math.round(SettingsStore.load(ctx).counterThickness * 1000.0) / 100.0

    private fun mmText(v: Double): String = BoardType.num(v) + " مم"

    /** أنواع الألواح: الشاسيه والضلف والظهر، والسمك المحفوظ مقابل الإعداد الحالي. */
    private fun boardCard(ctx: Context): android.view.View = Ui.card(ctx) {
        addView(Ui.section(ctx, "الألواح"))
        val types = BoardTypesStore.load(ctx)
        val opts = types.map { it.id to it.fullLabel }
        fun labelOf(id: String): String = types.firstOrNull { it.id == id }?.fullLabel ?: "مش متعرّف"
        if (types.size > 1) {
            addView(Ui.chips(ctx, "لوح الشاسيه", opts, draft.chassisBoardType) { id -> draft.chassisBoardType = id; rerender() })
            addView(Ui.chips(ctx, "لوح الضلف", opts, draft.doorBoardType) { id -> draft.doorBoardType = id; rerender() })
            addView(Ui.chips(ctx, "لوح الظهر", opts, draft.backBoardType) { id -> draft.backBoardType = id; rerender() })
        } else {
            addView(Ui.sub(ctx, "نوع لوح واحد متعرّف: " + labelOf(types.first().id) + " — زوّد أنواع من إعدادات التقطيع."))
        }
        val saved = draft.boardThicknessMm
        val now = currentThicknessMm(ctx)
        addView(Ui.sub(ctx, "السمك المحفوظ في الوحدة: " + (saved?.let { mmText(it) } ?: "لسه مش محفوظ") + " · الإعداد الحالي: " + mmText(now)))
        addView(Ui.sub(ctx, "الوحدة بتحتفظ بالسمك اللي اتبنت بيه. تغيير الإعداد ما بيغيّرش الوحدات القديمة."))
    }

    private fun typeCard(ctx: Context): android.view.View = Ui.card(ctx) {
        addView(Ui.section(ctx, "نوع الوحدة"))
        addView(Ui.dropdown(ctx, UnitTypes.labelOf(draft.type)) {
            Ui.typePicker(ctx, draft.type) { key ->
                draft.type = key
                // الأنواع اللي تركيبتها ثابتة بتاخد أعدادها لوحدها عشان الرسمة والملخص يبانوا صح
                UnitTypes.fixedCounts(key)?.let { (shelves, doors, drawers) ->
                    draft.shelfCount = shelves
                    draft.doorCount = doors
                    draft.drawerCount = drawers
                }
                rerender()
            }.show()
        })

        // كل الأنواع بقت مدعومة: السطر والزرار بيختفوا خالص
        val soonCount = UnitTypes.all.count { !UnitTypes.isSupported(it.key) }
        if (soonCount > 0) {
            addView(Ui.space(ctx, 12))
            addView(Ui.sub(ctx, "باقي $soonCount ${Ui.types(soonCount)} هيتفتحوا في تحديث جاي."))
            addView(Ui.button(ctx, "شوف باقي الأنواع", primary = false) {
                val names = UnitTypes.all.filter { !UnitTypes.isSupported(it.key) }
                    .joinToString(" · ") { it.label }
                androidx.appcompat.app.AlertDialog.Builder(ctx)
                    .setTitle("باقي الأنواع — قريبًا")
                    .setMessage(names)
                    .setPositiveButton("تمام", null)
                    .show()
            })
        }
    }
}
