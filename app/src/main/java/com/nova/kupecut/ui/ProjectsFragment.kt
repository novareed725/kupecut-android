package com.nova.kupecut.ui

import android.content.Context
import androidx.appcompat.app.AlertDialog
import com.nova.kupecut.data.Data

class ProjectsFragment : BaseFragment() {

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)

        content.addView(Ui.heading(ctx, "المشاريع"))
        content.addView(Ui.button(ctx, "مشروع جديد", primary = true) { newProjectDialog() })

        if (Data.projects.isEmpty()) {
            content.addView(Ui.card(ctx) {
                addView(Ui.label(ctx, "مفيش مشاريع لسه"))
                addView(Ui.sub(ctx, "اعمل مشروع جديد وابدأ تضيف وحدات."))
            })
            return
        }

        Data.projects.forEach { p ->
            content.addView(Ui.card(ctx) {
                addView(Ui.value(ctx, p.name.ifBlank { "من غير اسم" }))
                if (p.client.isNotBlank()) addView(Ui.kv(ctx, "العميل", p.client))
                addView(Ui.kv(ctx, "عدد الوحدات", p.units.size.toString()))
                if (p.description.isNotBlank()) addView(Ui.sub(ctx, p.description))
                addView(Ui.button(ctx, "فتح المشروع", primary = false) {
                    (activity as? MainActivity)?.push(ProjectFragment.newInstance(p.id))
                })
            })
        }
    }

    private fun newProjectDialog() {
        val ctx = requireContext()
        val box = android.widget.LinearLayout(ctx).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(ctx.dp(20), ctx.dp(8), ctx.dp(20), 0)
        }
        val name = Ui.field(ctx, "اسم المشروع", "", numeric = false) { }
        val client = Ui.field(ctx, "اسم العميل", "", numeric = false) { }
        val desc = Ui.field(ctx, "وصف", "", numeric = false) { }
        box.addView(name)
        box.addView(client)
        box.addView(desc)

        AlertDialog.Builder(ctx)
            .setTitle("مشروع جديد")
            .setView(box)
            .setPositiveButton("إنشاء") { _, _ ->
                val p = Data.newProject(
                    name.editText?.text?.toString()?.trim() ?: "",
                    client.editText?.text?.toString()?.trim() ?: "",
                    desc.editText?.text?.toString()?.trim() ?: ""
                )
                Data.save(ctx)
                (activity as? MainActivity)?.push(ProjectFragment.newInstance(p.id))
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}
