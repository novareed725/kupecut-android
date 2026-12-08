package com.nova.kupecut.ui

import android.content.Context
import com.nova.kupecut.data.Data

class DashboardFragment : BaseFragment() {

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)

        content.addView(Ui.heading(ctx, "لوحة التحكم"))
        content.addView(Ui.sub(ctx, "تقطيع المطابخ — حساب أجزاء الوحدة من المقاسات والإعدادات، من غير نت."))

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "بداية سريعة"))
            addView(Ui.kv(ctx, "١) اعمل مشروع", "المشاريع ← مشروع جديد"))
            addView(Ui.kv(ctx, "٢) راجع الإعدادات", "إعدادات التقطيع"))
            addView(Ui.kv(ctx, "٣) ضيف وحدة", "إنشاء وحدة جديدة"))
            addView(Ui.kv(ctx, "٤) شوف الأجزاء", "قائمة الأجزاء جوه الوحدة"))
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "اللي عندك دلوقتي"))
            addView(Ui.kv(ctx, "المشاريع", Data.projects.size.toString()))
            addView(Ui.kv(ctx, "الوحدات", Data.totalUnits().toString()))
        })

        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "الأنواع المحسوبة في النسخة دي"))
            addView(Ui.kv(ctx, "خزانة سفلية", "ground"))
            addView(Ui.kv(ctx, "أرضي ثابت", "ground_fixed"))
            addView(Ui.kv(ctx, "علوي ضلف", "wall"))
            addView(Ui.kv(ctx, "علوي ثابت", "wall_fixed"))
            addView(Ui.kv(ctx, "أدراج", "drawers"))
            addView(Ui.sub(ctx, "باقي الأنواع الـ٥٢ هتظهر في القايمة كـ«قريبًا» لحد ما معادلاتها تقفل."))
        })

        content.addView(Ui.button(ctx, "المشاريع", primary = true) {
            (activity as? MainActivity)?.selectTab(com.nova.kupecut.R.id.nav_projects)
        })
    }
}
