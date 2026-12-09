package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.nova.kupecut.R
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.SettingsStore
import java.io.File

/**
 * تصدير PDF للمشروع: المعاينة بتظهر الأول، وفوقها اختيار اللي يدخل في الملف
 * (الوحدات · الملخص · التقطيع). أي تغيير في الاختيار بيعيد بناء المعاينة على طول.
 */
class PdfProjectFragment : BaseFragment() {

    companion object {
        private const val ARG_ID = "projectId"
        fun newInstance(projectId: String): PdfProjectFragment = PdfProjectFragment().apply {
            arguments = Bundle().apply { putString(ARG_ID, projectId) }
        }
    }

    private val projectId: String get() = requireArguments().getString(ARG_ID) ?: ""

    private var withUnits = true
    private var withSummary = true
    private var withCut = true

    /** آخر ملف اتبنى — المشاركة والحفظ بيستخدموه. */
    private var current: File? = null

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val p = Data.project(projectId)
        if (p == null) {
            content.addView(Ui.heading(ctx, "المشروع مش موجود"))
            return
        }
        val settings = SettingsStore.load(ctx)

        content.addView(Ui.heading(ctx, "تصدير PDF"))
        content.addView(Ui.sub(ctx, "راجع المعاينة الأول، واختار اللي يدخل في الملف."))

        // الاختيار: التلاتة مفتوحين، وأي واحد يتقفل بيخرج من الملف والمعاينة بتتحدّث
        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "الـPDF يشمل إيه؟"))
            addView(optionRow(ctx, "الوحدات", withUnits) {
                withUnits = !withUnits
                rerender()
            })
            addView(optionRow(ctx, "الملخص المجمّع", withSummary) {
                withSummary = !withSummary
                rerender()
            })
            addView(optionRow(ctx, "التقطيع", withCut) {
                withCut = !withCut
                rerender()
            })
        })

        if (!withUnits && !withSummary && !withCut) {
            current = null
            content.addView(Ui.card(ctx) { addView(Ui.warn(ctx, "اختار حاجة واحدة على الأقل عشان المعاينة تظهر.")) })
            return
        }

        val file = ProjectPdf.build(ctx, p, settings, withUnits, withSummary, withCut)
        current = file
        if (file == null) {
            content.addView(Ui.card(ctx) { addView(Ui.sub(ctx, "مفيش حاجة تتصدّر في المشروع ده.")) })
            return
        }

        content.addView(Ui.section(ctx, "المعاينة"))
        content.addView(Ui.sub(ctx, "ده الملف النهائي زي ما هيتشارك بالظبط."))
        val pages = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        if (!PdfPages.renderInto(ctx, file, pages)) {
            pages.addView(Ui.card(ctx) { addView(Ui.sub(ctx, "مش قدر يعرض المعاينة.")) })
        }
        content.addView(pages)

        content.addView(Ui.button(ctx, "مشاركة الملف", primary = true) {
            val f = current ?: return@button
            if (!PdfPages.share(ctx, f)) content.addView(Ui.warn(ctx, "مش قدر يشارك الملف."))
        })
        content.addView(Ui.button(ctx, "حفظ في التنزيلات", primary = false) {
            val f = current ?: return@button
            content.addView(Ui.kv(ctx, "الحفظ", PdfPages.save(ctx, f)))
        })
        content.addView(Ui.space(ctx, 8))
    }

    /** سطر اختيار: مربع متعلم + اسم الجزء. */
    private fun optionRow(ctx: Context, label: String, checked: Boolean, onToggle: () -> Unit): View {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, ctx.dp(10), 0, ctx.dp(10))
            isClickable = true
            setOnClickListener { onToggle() }
        }
        row.addView(TextView(ctx).apply {
            text = if (checked) "✓" else ""
            textSize = 15f
            typeface = Ui.bold(ctx)
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.on_brand))
            background = if (checked) {
                Ui.rounded(ctx, ContextCompat.getColor(ctx, R.color.brand), 7)
            } else {
                Ui.outline(ctx, ContextCompat.getColor(ctx, R.color.surface), 7, 1, ContextCompat.getColor(ctx, R.color.line))
            }
            layoutParams = LinearLayout.LayoutParams(ctx.dp(26), ctx.dp(26)).apply { marginEnd = ctx.dp(10) }
        })
        row.addView(TextView(ctx).apply {
            text = label
            textSize = 15f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.regular(ctx)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        return row
    }
}
