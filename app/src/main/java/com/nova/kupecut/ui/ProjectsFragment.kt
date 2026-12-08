package com.nova.kupecut.ui

import android.content.Context
import android.widget.LinearLayout
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.ProjectStatus
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.ProjectTotalsCalc
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** قايمة المشاريع: بحث بالاسم والعميل، فلترة بالحالة، وترتيب بالتاريخ. */
class ProjectsFragment : BaseFragment() {

    private var query = ""
    private var statusFilter = "all"
    private var newestFirst = true
    private lateinit var listBox: LinearLayout

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)

        content.addView(Ui.heading(ctx, "المشاريع"))
        content.addView(Ui.button(ctx, "مشروع جديد", primary = true) {
            (activity as? MainActivity)?.push(ProjectFormFragment.newInstance())
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.field(ctx, "ابحث بالاسم أو العميل", query, numeric = false) { v ->
                if (v != query) {
                    query = v
                    refreshList()
                }
            })
            addView(Ui.chips(ctx, "الحالة", listOf("all" to "الكل") + ProjectStatus.all, statusFilter) { key ->
                statusFilter = key
                refreshList()
            })
            addView(Ui.chips(ctx, "الترتيب",
                listOf("new" to "الأحدث الأول", "old" to "الأقدم الأول"),
                if (newestFirst) "new" else "old"
            ) { key ->
                newestFirst = key == "new"
                refreshList()
            })
        })

        listBox = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        content.addView(listBox)
        refreshList()
    }

    private fun refreshList() {
        if (!::listBox.isInitialized) return
        val ctx = requireContext()
        listBox.removeAllViews()
        val settings = SettingsStore.load(ctx)
        val q = query.trim()

        val filtered = Data.projects
            .filter { statusFilter == "all" || it.status == statusFilter }
            .filter { q.isEmpty() || it.name.contains(q, true) || it.client.contains(q, true) }
            .sortedByDescending { if (newestFirst) it.createdAt else -it.createdAt }

        if (filtered.isEmpty()) {
            listBox.addView(Ui.card(ctx) {
                addView(Ui.value(ctx, if (Data.projects.isEmpty()) "مفيش مشاريع لسه" else "مفيش نتايج"))
                addView(Ui.sub(ctx, if (Data.projects.isEmpty()) "اعمل مشروع جديد وابدأ تضيف وحدات." else "جرّب اسم تاني أو غيّر الحالة."))
            })
            return
        }

        val df = SimpleDateFormat("d MMM yyyy", Locale("ar", "EG"))
        filtered.forEach { p ->
            val totals = ProjectTotalsCalc.of(settings, p.units)
            listBox.addView(Ui.card(ctx) {
                addView(Ui.value(ctx, p.name.ifBlank { "من غير اسم" }))
                addView(Ui.sub(ctx, listOf(
                    p.client.ifBlank { "من غير عميل" },
                    df.format(Date(if (p.createdAt > 0) p.createdAt else 0L))
                ).joinToString(" · ")))
                addView(Ui.pill(ctx, ProjectStatus.label(p.status)))
                addView(Ui.kv(ctx, "الوحدات", p.units.size.toString()))
                addView(Ui.kv(ctx, "القطع", totals.pieces.toString()))
                addView(Ui.kv(ctx, "أمتار الشريط", "${fmt(totals.edgeMeters)} م"))
                addView(Ui.button(ctx, "فتح المشروع", primary = false) {
                    (activity as? MainActivity)?.push(ProjectFragment.newInstance(p.id))
                })
            })
        }
    }
}
