package com.nova.kupecut.ui

import android.os.Bundle
import android.content.Context

/** شاشة عنصر لسه مش في النسخة الأولى. */
class SoonFragment : BaseFragment() {

    companion object {
        private const val ARG_TITLE = "title"
        fun newInstance(title: String): SoonFragment = SoonFragment().apply {
            arguments = Bundle().apply { putString(ARG_TITLE, title) }
        }
    }

    override fun build() {
        val ctx: Context = requireContext()
        val title = requireArguments().getString(ARG_TITLE) ?: ""
        content.addView(Ui.heading(ctx, title))
        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "قريبًا"))
            addView(Ui.sub(ctx, "الشاشة دي مش في النسخة الأولى. النسخة الأولى فيها: لوحة التحكم، المشاريع، إنشاء وحدة، قائمة الأجزاء، وإعدادات التقطيع."))
        })
    }
}
