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

        // المربعات كلها بنفس النطاق: كل الوحدات في كل المشاريع — مش مربع للمشاريع ومربع لوحدة واحدة.
        val allUnits = Data.projects.flatMap { it.units }
        val unitCount = allUnits.sumOf { if (it.copies > 0) it.copies else 1 }
        val allTotals = ProjectTotalsCalc.of(settings, allUnits)
        content.addView(Ui.statRow(ctx,
            Ui.stat(ctx, Ui.units(unitCount), unitCount.toString()),
            Ui.stat(ctx, Ui.pieces(allTotals.pieces), allTotals.pieces.toString()),
            Ui.stat(ctx, "متر الشريط", fmtM(allTotals.edgeMeters), R.color.stat_amber_ink, R.color.stat_amber_bg)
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
            // كارت المشروع: الدوس عليه بيفتحه — مفيش زراير جواه
            // اسم المشروع كبير + العميل صغير تحته + عدد الوحدات على نفس السطر الناحية التانية
            val lastCard = Ui.card(ctx) {
                addView(Ui.projectLine(
                    ctx,
                    last.name.ifBlank { "من غير اسم" },
                    last.client,
                    "${last.units.size} ${Ui.units(last.units.size)}"
                ))
            }
            lastCard.isClickable = true
            lastCard.setOnClickListener {
                (activity as? MainActivity)?.push(ProjectFragment.newInstance(last.id))
            }
            content.addView(lastCard)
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
