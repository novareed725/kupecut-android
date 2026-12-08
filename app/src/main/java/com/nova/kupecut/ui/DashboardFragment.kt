package com.nova.kupecut.ui

import android.content.Context
import com.nova.kupecut.R
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.Prefs
import com.nova.kupecut.data.ProjectStatus
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.ProjectTotalsCalc

/** لوحة التحكم: آخر مشروع، إجماليات سريعة، واختصارات الشغل. */
class DashboardFragment : BaseFragment() {

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val settings = SettingsStore.load(ctx)

        content.addView(Ui.hero(ctx, "تقطيع المطابخ", "أجزاء الوحدة من المقاسات وإعدادات التقطيع — شغال من غير نت."))

        val last = Data.project(Prefs.lastProjectId(ctx)) ?: Data.projects.firstOrNull()
        val totals = if (last != null) ProjectTotalsCalc.of(settings, last.units) else null

        content.addView(Ui.statRow(ctx,
            Ui.stat(ctx, "مشاريع", Data.projects.size.toString()),
            Ui.stat(ctx, "وحدات", Data.totalUnits().toString()),
            Ui.stat(ctx, "قطع", (totals?.pieces ?: 0).toString())
        ))

        if (last == null) {
            content.addView(Ui.card(ctx) {
                addView(Ui.value(ctx, "ابدأ أول مشروع"))
                addView(Ui.sub(ctx, "اعمل مشروع، ضيف وحدات بالمقاسات، وشوف قايمة الأجزاء وأمتار الشريط."))
                addView(Ui.button(ctx, "مشروع جديد", primary = true) {
                    (activity as? MainActivity)?.push(ProjectFormFragment.newInstance())
                })
            })
        } else {
            content.addView(Ui.section(ctx, "آخر مشروع فتحته"))
            content.addView(Ui.card(ctx) {
                addView(Ui.value(ctx, last.name.ifBlank { "من غير اسم" }))
                if (last.client.isNotBlank()) addView(Ui.kv(ctx, "العميل", last.client))
                addView(Ui.kv(ctx, "عدد الوحدات", last.units.size.toString()))
                addView(Ui.divider(ctx))
                addView(Ui.kv(ctx, "عدد القطع", (totals?.pieces ?: 0).toString()))
                addView(Ui.kv(ctx, "مساحة الخام (م²)", fmt(totals?.areaM2 ?: 0.0)))
                addView(Ui.kv(ctx, "أمتار الشريط (م)", fmtM(totals?.edgeMeters ?: 0.0)))
                addView(Ui.button(ctx, "افتح المشروع", primary = true) {
                    (activity as? MainActivity)?.push(ProjectFragment.newInstance(last.id))
                })
                addView(Ui.button(ctx, "وحدة جديدة في نفس المشروع", primary = false) {
                    (activity as? MainActivity)?.push(UnitFormFragment.newInstance(last.id))
                })
            })
        }

        content.addView(Ui.button(ctx, "كل المشاريع", primary = false) {
            (activity as? MainActivity)?.selectTab(R.id.nav_projects)
        })

        // للتصوير والاختبار بس: بيظهر لما التطبيق يتفتح بفلاج seed، ومش بيبان للمستخدم العادي.
        val seedUi = activity?.intent?.getBooleanExtra("seed", false) == true
        if (seedUi) {
            content.addView(Ui.button(ctx, "معاينة PDF طويل (اختبار)", primary = false) {
                val rows = (1..60).map { i ->
                    listOf(i.toString(), "قطعة اختبار $i", "96.4", "60", "1", "2 طول + مفحار")
                }
                val file = PdfExport.buildBlocks(
                    ctx,
                    "اختبار تعدد الصفحات",
                    listOf("عدد السطور: 60", "الغرض: التأكد إن عناوين الجدول بتتكرر في كل صفحة"),
                    listOf(
                        PdfExport.Column("م", 0.5f),
                        PdfExport.Column("القطعة", 2.0f),
                        PdfExport.Column("العرض", 0.9f),
                        PdfExport.Column("الارتفاع", 0.9f),
                        PdfExport.Column("الكمية", 0.8f),
                        PdfExport.Column("شريط الحافة", 2.0f)
                    ),
                    listOf(
                        PdfExport.Block(
                            "وحدة اختبار طويلة",
                            "100 × 80 × 60 سم",
                            listOf("60 سطر · الغرض: تكرار العناوين في كل صفحة"),
                            rows
                        )
                    ),
                    "اختبار-صفحتين.pdf"
                )
                (activity as? MainActivity)?.push(PdfPreviewFragment.newInstance(file.absolutePath, "اختبار تعدد الصفحات"))
            })
        }
        content.addView(Ui.button(ctx, "إعدادات التقطيع", primary = false) {
            (activity as? MainActivity)?.selectTab(R.id.nav_settings)
        })
    }
}
