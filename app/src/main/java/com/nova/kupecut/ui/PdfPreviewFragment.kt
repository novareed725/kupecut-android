package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import android.widget.LinearLayout
import java.io.File

/** معاينة الـPDF قبل التصدير: صفحات مرسومة + مشاركة + حفظ في التنزيلات. */
class PdfPreviewFragment : BaseFragment() {

    companion object {
        private const val ARG_PATH = "path"
        private const val ARG_TITLE = "title"
        fun newInstance(path: String, title: String): PdfPreviewFragment = PdfPreviewFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_PATH, path)
                putString(ARG_TITLE, title)
            }
        }
    }

    override fun build() {
        val ctx: Context = requireContext()
        val path = requireArguments().getString(ARG_PATH) ?: ""
        val title = requireArguments().getString(ARG_TITLE) ?: "ملف"
        val file = File(path)

        content.addView(Ui.heading(ctx, "معاينة: $title"))
        content.addView(Ui.sub(ctx, "راجع الأرقام قبل المشاركة أو الحفظ."))

        if (!file.exists() || file.length() == 0L) {
            content.addView(Ui.card(ctx) { addView(Ui.sub(ctx, "الملف مش موجود.")) })
            return
        }

        val pages = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        if (!PdfPages.renderInto(ctx, file, pages)) {
            pages.addView(Ui.card(ctx) { addView(Ui.sub(ctx, "مش قدر يعرض المعاينة.")) })
        }
        content.addView(pages)

        content.addView(Ui.button(ctx, "مشاركة الملف", primary = true) {
            if (!PdfPages.share(ctx, file)) content.addView(Ui.warn(ctx, "مش قدر يشارك الملف."))
        })
        content.addView(Ui.button(ctx, "حفظ في التنزيلات", primary = false) {
            content.addView(Ui.kv(ctx, "الحفظ", PdfPages.save(ctx, file)))
        })
    }
}
