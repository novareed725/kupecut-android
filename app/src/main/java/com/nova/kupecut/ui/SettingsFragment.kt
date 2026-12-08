package com.nova.kupecut.ui

import android.content.Context
import android.view.View
import com.google.android.material.switchmaterial.SwitchMaterial
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.data.BoardType
import com.nova.kupecut.data.BoardTypesStore
import com.nova.kupecut.data.SettingsStore

/** إعدادات التقطيع: نفس مفاتيح الموقع وقيمها الافتراضية. */
class SettingsFragment : BaseFragment() {

    private lateinit var s: AppSettings

    override fun build() {
        val ctx: Context = requireContext()
        s = SettingsStore.load(ctx)

        content.addView(Ui.heading(ctx, "إعدادات التقطيع"))
        content.addView(Ui.sub(ctx, "كل رقم في حساب الأجزاء بياخد قيمته من هنا. القيم الحالية هي قيم حساب الموقع."))

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "١) طريقة التجميع"))
            addView(Ui.chips(ctx, "نظام التجميع", AppSettings.assemblyOptions(), s.assemblyMethod) { key ->
                s.assemblyMethod = key
                persist()
            })
            addView(Ui.chips(ctx, "نوع المقبض", AppSettings.handleOptions(), s.handleType) { key ->
                s.handleType = key
                persist()
            })
            addView(num(ctx, "ارتفاع قطاع المقبض C/L", s.handleProfileHeight) { s.handleProfileHeight = it })
            addView(num(ctx, "سقوط الضلفة - قطاع الشاسيه", s.chassisHandleDrop) { s.chassisHandleDrop = it })
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "٢) الأبعاد والخصومات"))
            addView(num(ctx, "سمك الكونتر (سمك اللوح العام)", s.counterThickness) { s.counterThickness = it })
            addView(num(ctx, "عرض المراية", s.mirrorWidth) { s.mirrorWidth = it })
            addView(num(ctx, "خصم الظهر", s.backDeduction) { s.backDeduction = it })
            addView(num(ctx, "خلوص الظهر", s.backClearance) { s.backClearance = it })
            addView(num(ctx, "خصم عمق الرف", s.shelfDepthDeduction) { s.shelfDepthDeduction = it })
            addView(num(ctx, "خصم عرض الضلفة", s.doorWidthDeduction) { s.doorWidthDeduction = it })
            addView(num(ctx, "خصم ارتفاع ضلفة الأرضي", s.groundDoorHeightDeduction) { s.groundDoorHeightDeduction = it })
            addView(num(ctx, "خصم ارتفاع الضلفة العلوية", s.upperDoorHeightDeduction) { s.upperDoorHeightDeduction = it })
            addView(num(ctx, "هدر مكنة الشريط (سم لكل جنب)", s.edgeBandingWastePerSize) { s.edgeBandingWastePerSize = it })
            addView(num(ctx, "تراكب الشريط", s.edgeOverlap) { s.edgeOverlap = it })

            val sw = SwitchMaterial(ctx).apply {
                text = "تفعيل الربوة"
                isChecked = s.rabwaEnabled
                setPadding(0, ctx.dp(8), 0, 0)
            }
            sw.setOnCheckedChangeListener { _, checked ->
                s.rabwaEnabled = checked
                persist()
            }
            addView(sw)
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "٣) أكواد التقطيع"))
            addView(Ui.field(ctx, "كود أساسي", s.codeBasic, numeric = false) { s.codeBasic = it; persist() })
            addView(Ui.field(ctx, "كود إضافي ١", s.codeAdd1, numeric = false) { s.codeAdd1 = it; persist() })
            addView(Ui.field(ctx, "كود إضافي ٢", s.codeAdd2, numeric = false) { s.codeAdd2 = it; persist() })
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "٤) إعدادات المفحار"))
            addView(num(ctx, "عمق المفحار", s.routerDepth) { s.routerDepth = it })
            addView(num(ctx, "بعد المفحار", s.routerDistance) { s.routerDistance = it })
            addView(num(ctx, "سمك المفحار", s.routerThickness) { s.routerThickness = it })
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "٥) لصق الشريط لكل جزء"))
            addView(Ui.sub(ctx, "الرموز زي الموقع: I شريط طول · II شريط ٢ طول · O داير · OM داير + مفحار · IM طول + مفحار عكس."))
            addView(Ui.field(ctx, "قاعدة سفلية", s.edgeMapGroundBase, numeric = false) { s.edgeMapGroundBase = it; persist() })
            addView(Ui.field(ctx, "قاعدة/برنيطة علوية", s.edgeMapWallBase, numeric = false) { s.edgeMapWallBase = it; persist() })
            addView(Ui.field(ctx, "مراية أمامية", s.edgeMapFrontMirror, numeric = false) { s.edgeMapFrontMirror = it; persist() })
            addView(Ui.field(ctx, "مراية خلفية", s.edgeMapBackMirror, numeric = false) { s.edgeMapBackMirror = it; persist() })
            addView(Ui.field(ctx, "جانبين أرضي", s.edgeMapGroundSides, numeric = false) { s.edgeMapGroundSides = it; persist() })
            addView(Ui.field(ctx, "جانبين علوي", s.edgeMapWallSides, numeric = false) { s.edgeMapWallSides = it; persist() })
            addView(Ui.field(ctx, "ضلف", s.edgeMapDoor, numeric = false) { s.edgeMapDoor = it; persist() })
            addView(Ui.field(ctx, "جنب عيرة", s.edgeMapDummySide, numeric = false) { s.edgeMapDummySide = it; persist() })
            addView(Ui.field(ctx, "رف", s.edgeMapShelf, numeric = false) { s.edgeMapShelf = it; persist() })
            addView(Ui.field(ctx, "عرض الدرج", s.edgeMapDrawerWidth, numeric = false) { s.edgeMapDrawerWidth = it; persist() })
            addView(Ui.field(ctx, "عمق الدرج", s.edgeMapDrawerDepth, numeric = false) { s.edgeMapDrawerDepth = it; persist() })
            addView(Ui.field(ctx, "مراية تركيب", s.edgeMapInstallationMirror, numeric = false) { s.edgeMapInstallationMirror = it; persist() })
            addView(Ui.field(ctx, "جزء ثابت", s.edgeMapFixedPart, numeric = false) { s.edgeMapFixedPart = it; persist() })
            addView(Ui.field(ctx, "حشوة (فيلر)", s.edgeMapFiller, numeric = false) { s.edgeMapFiller = it; persist() })
        })

        content.addView(Ui.button(ctx, "استعادة القيم الافتراضية", primary = false) {
            SettingsStore.reset(ctx)
            s = AppSettings()
            SettingsStore.save(ctx, s)
            rerender()
        })
        // أنواع الألواح: كل نوع بيتقطع لوحده، والسماكة اختيارية (فاضية = ١٨ مم)
        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "أنواع الألواح"))
            addView(Ui.sub(ctx, "كل نوع بيتقطع لوحده على ألواحه. النوع «أساسي» ثابت ومش بيتحذف."))
            val types = BoardTypesStore.load(ctx)
            types.forEachIndexed { i, t ->
                addView(Ui.space(ctx, 8))
                addView(Ui.sub(ctx, (i + 1).toString() + ") " + t.name + " · " + t.sizeLabel + " · " + BoardType.num(t.effectiveThicknessMm) + " مم"))
                addView(Ui.field(ctx, "الاسم", t.name) { v ->
                    if (v.isNotBlank()) { t.name = v; BoardTypesStore.save(ctx, types) }
                })
                addView(Ui.field(ctx, "العرض (سم)", fmt(t.widthCm)) { v ->
                    v.toDoubleOrNull()?.let { if (it > 0) { t.widthCm = it; BoardTypesStore.save(ctx, types) } }
                })
                addView(Ui.field(ctx, "الطول (سم)", fmt(t.heightCm)) { v ->
                    v.toDoubleOrNull()?.let { if (it > 0) { t.heightCm = it; BoardTypesStore.save(ctx, types) } }
                })
                addView(Ui.field(ctx, "السماكة (مم) — سيبها فاضية لـ١٨", t.thicknessMm?.let { BoardType.num(it) } ?: "") { v ->
                    t.thicknessMm = v.trim().toDoubleOrNull()
                    BoardTypesStore.save(ctx, types)
                })
                if (!t.isDefault) {
                    addView(Ui.button(ctx, "حذف النوع", primary = false) {
                        types.removeAt(i); BoardTypesStore.save(ctx, types); rerender()
                    })
                }
            }
            addView(Ui.space(ctx, 8))
            addView(Ui.button(ctx, "+ نوع لوح جديد", primary = false) {
                types.add(BoardType(id = "b" + System.currentTimeMillis(), name = "نوع " + (types.size + 1)))
                BoardTypesStore.save(ctx, types)
                rerender()
            })
        })

    }

    private fun num(ctx: Context, label: String, value: Double, setter: (Double) -> Unit): View =
        Ui.field(ctx, label, fmt(value)) { v ->
            setter(v.toDoubleOrNull() ?: 0.0)
            persist()
        }

    private fun persist() = SettingsStore.save(requireContext(), s)
}
