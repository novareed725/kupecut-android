package com.nova.kupecut.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.nova.kupecut.R
import com.google.android.material.switchmaterial.SwitchMaterial
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.data.BoardType
import com.nova.kupecut.data.BoardTypesStore
import com.nova.kupecut.data.DemoData
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.EdgeLetter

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
            addView(Ui.sub(ctx, EdgeLetter.RULE))
            addView(Ui.sub(ctx, "دوس على أي جزء عشان تغيّر حرفه. تحت كل جزء حرفه الحالي والافتراضي."))
            val def = AppSettings()
            val fields = listOf(
                EdgeField("قاعدة سفلية", { s.edgeMapGroundBase }, def.edgeMapGroundBase) { v -> s.edgeMapGroundBase = v },
                EdgeField("قاعدة/برنيطة علوية", { s.edgeMapWallBase }, def.edgeMapWallBase) { v -> s.edgeMapWallBase = v },
                EdgeField("مراية أمامية", { s.edgeMapFrontMirror }, def.edgeMapFrontMirror) { v -> s.edgeMapFrontMirror = v },
                EdgeField("مراية خلفية", { s.edgeMapBackMirror }, def.edgeMapBackMirror) { v -> s.edgeMapBackMirror = v },
                EdgeField("جانبين أرضي", { s.edgeMapGroundSides }, def.edgeMapGroundSides) { v -> s.edgeMapGroundSides = v },
                EdgeField("جانبين علوي", { s.edgeMapWallSides }, def.edgeMapWallSides) { v -> s.edgeMapWallSides = v },
                EdgeField("ضلف", { s.edgeMapDoor }, def.edgeMapDoor) { v -> s.edgeMapDoor = v },
                EdgeField("جنب عيرة", { s.edgeMapDummySide }, def.edgeMapDummySide) { v -> s.edgeMapDummySide = v },
                EdgeField("رف", { s.edgeMapShelf }, def.edgeMapShelf) { v -> s.edgeMapShelf = v },
                EdgeField("عرض الدرج", { s.edgeMapDrawerWidth }, def.edgeMapDrawerWidth) { v -> s.edgeMapDrawerWidth = v },
                EdgeField("عمق الدرج", { s.edgeMapDrawerDepth }, def.edgeMapDrawerDepth) { v -> s.edgeMapDrawerDepth = v },
                EdgeField("مراية تركيب", { s.edgeMapInstallationMirror }, def.edgeMapInstallationMirror) { v -> s.edgeMapInstallationMirror = v },
                EdgeField("جزء ثابت", { s.edgeMapFixedPart }, def.edgeMapFixedPart) { v -> s.edgeMapFixedPart = v },
                EdgeField("حشوة (فيلر)", { s.edgeMapFiller }, def.edgeMapFiller) { v -> s.edgeMapFiller = v }
            )
            fields.forEach { f ->
                addView(edgeRow(ctx, f.label, f.get(), f.def) { letter ->
                    f.set(EdgeLetter.codeFor(letter))
                    persist()
                    rerender()
                })
            }
        })

        // بيانات تجريبية: الزرع من مفتاح واحد في الكود، والمسح من هنا
        if (DemoData.ENABLED) {
            content.addView(Ui.card(ctx) {
                addView(Ui.label(ctx, "البيانات التجريبية"))
                addView(Ui.sub(ctx, "المشاريع التجريبية بتتزرع تلقائيًا لو مفيش. مشاريعك مش بتتأثر، والمسح بيشيل التجريبية بس."))
                addView(Ui.kv(ctx, "المشاريع التجريبية الحالية", DemoData.count().toString()))
                addView(Ui.button(ctx, "امسح البيانات التجريبية", primary = false) {
                    val n = DemoData.removeAll(ctx)
                    content.addView(Ui.kv(ctx, "اتشال", n.toString()))
                    rerender()
                })
            })
        }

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

    /** حقل شريط: الاسم، والقيمة الحالية، والافتراضي اللي التطبيق بيتسلم بيه. */
    private data class EdgeField(
        val label: String,
        val get: () -> String,
        val def: String,
        val set: (String) -> Unit
    )

    /** سطر شريط بحرف واحد، والدوس عليه بيفتح الخمس حالات. */
    private fun edgeRow(
        ctx: Context,
        label: String,
        code: String,
        defCode: String,
        onPick: (String) -> Unit
    ): View {
        val letter = EdgeLetter.ofCode(code)
        val defLetter = EdgeLetter.ofCode(defCode)
        val wrap = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, ctx.dp(8), 0, ctx.dp(8))
            isClickable = true
            setOnClickListener {
                val letters = EdgeLetter.options.map { it.first }.toTypedArray()
                val titles = EdgeLetter.options.map { it.second }.toTypedArray()
                AlertDialog.Builder(ctx)
                    .setTitle(label)
                    .setSingleChoiceItems(titles, letters.indexOf(letter)) { d, which ->
                        d.dismiss()
                        onPick(letters[which])
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }
        }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(TextView(ctx).apply {
            text = label
            textSize = 15f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.regular(ctx)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        row.addView(TextView(ctx).apply {
            text = letter
            textSize = 15f
            typeface = Ui.bold(ctx)
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.on_brand))
            background = Ui.rounded(ctx, ContextCompat.getColor(ctx, R.color.brand), 9)
            layoutParams = LinearLayout.LayoutParams(ctx.dp(34), ctx.dp(30)).apply { marginEnd = ctx.dp(8) }
        })
        row.addView(TextView(ctx).apply {
            text = "‹"
            textSize = 18f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
        })
        wrap.addView(row)
        wrap.addView(TextView(ctx).apply {
            text = EdgeLetter.label(letter) + " · الافتراضي: " + defLetter + " (" + EdgeLetter.label(defLetter) + ")"
            textSize = 12f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            setPadding(0, ctx.dp(3), 0, 0)
        })
        return wrap
    }

    private fun persist() = SettingsStore.save(requireContext(), s)
}
