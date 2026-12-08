package com.nova.kupecut.ui

import android.content.Context
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.Prefs
import com.nova.kupecut.data.ProjectStatus

/** إنشاء مشروع جديد — شاشة كاملة بدل النافذة القديمة. */
class ProjectFormFragment : BaseFragment() {

    companion object {
        fun newInstance(): ProjectFormFragment = ProjectFormFragment()
    }

    private var name = ""
    private var client = ""
    private var description = ""
    private var status = ProjectStatus.NEW

    override fun build() {
        val ctx: Context = requireContext()
        content.addView(Ui.heading(ctx, "مشروع جديد"))
        content.addView(Ui.sub(ctx, "اسم المشروع مطلوب. العميل والوصف اختياريين."))

        content.addView(Ui.card(ctx) {
            addView(Ui.field(ctx, "اسم المشروع", name, numeric = false) { name = it })
            addView(Ui.field(ctx, "اسم العميل", client, numeric = false) { client = it })
            addView(Ui.field(ctx, "وصف", description, numeric = false) { description = it })
            addView(Ui.chips(ctx, "حالة المشروع", ProjectStatus.all, status) { key ->
                status = key
                rerender()
            })
        })

        content.addView(Ui.button(ctx, "إنشاء المشروع", primary = true) {
            val p = Data.newProject(name.trim(), client.trim(), description.trim())
            p.status = status
            Data.save(ctx)
            Prefs.setLastProjectId(ctx, p.id)
            (activity as? MainActivity)?.push(ProjectFragment.newInstance(p.id))
        })
    }
}
