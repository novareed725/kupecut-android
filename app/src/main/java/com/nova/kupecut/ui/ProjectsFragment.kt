package com.nova.kupecut.ui

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import com.nova.kupecut.R
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.ProjectStatus
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.ProjectTotalsCalc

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
            addView(Ui.field(ctx, "ابحث بالاسم أو العميل", query, numeric = false, hint = "اكتب اسم المشروع أو العميل") { v ->
                if (v != query) {
                    query = v
                    refreshList()
                }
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

    /** كارت المشروع: الاسم الكبير، وتحته اسم العميل، وفي نفس السطر عدد الوحدات. الدوس عليه بيفتحه. */
    private fun projectCard(ctx: Context, p: com.nova.kupecut.model.Project): View {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(16).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            strokeWidth = ctx.dp(1)
            strokeColor = ContextCompat.getColor(ctx, R.color.line)
            cardElevation = 0f
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(10) }
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(14), ctx.dp(12), ctx.dp(14), ctx.dp(12))
        }
        inner.addView(TextView(ctx).apply {
            text = p.name.ifBlank { "من غير اسم" }
            textSize = 20f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.bold(ctx)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        })
        val line = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, ctx.dp(4), 0, 0)
        }
        line.addView(TextView(ctx).apply {
            text = p.client.ifBlank { "من غير عميل" }
            textSize = 12.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        line.addView(TextView(ctx).apply {
            text = "${p.units.size} ${Ui.units(p.units.size)}"
            textSize = 12.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
            typeface = Ui.semi(ctx)
            fontFeatureSettings = "tnum"
        })
        inner.addView(line)
        card.addView(inner)
        card.setOnClickListener {
            (activity as? MainActivity)?.push(ProjectFragment.newInstance(p.id))
        }
        return card
    }

    private fun refreshList() {
        if (!::listBox.isInitialized) return
        val ctx = requireContext()
        listBox.removeAllViews()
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

        filtered.forEach { p ->
            listBox.addView(projectCard(ctx, p))
        }
    }
}
