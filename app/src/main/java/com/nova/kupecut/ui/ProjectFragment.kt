package com.nova.kupecut.ui

import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.nova.kupecut.R
import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.Prefs
import com.nova.kupecut.data.ProjectStatus
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.engine.PartWarnings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.ProjectTotalsCalc
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/** صفحة المشروع: الوحدات الأول، وبعدها إجمالي الخامات. */
class ProjectFragment : BaseFragment() {

    companion object {
        private const val ARG_ID = "projectId"
        fun newInstance(projectId: String): ProjectFragment = ProjectFragment().apply {
            arguments = Bundle().apply { putString(ARG_ID, projectId) }
        }
    }

    private val projectId: String get() = requireArguments().getString(ARG_ID) ?: ""

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val p = Data.project(projectId)
        if (p == null) {
            content.addView(Ui.heading(ctx, "المشروع مش موجود"))
            return
        }
        Prefs.setLastProjectId(ctx, p.id)

        content.addView(Ui.heading(ctx, p.name.ifBlank { "من غير اسم" }))
        content.addView(Ui.sub(ctx, listOf(p.client, p.description).filter { it.isNotBlank() }.joinToString(" · ")))
        val settings = SettingsStore.load(ctx)
        val totals = ProjectTotalsCalc.of(settings, p.units)

        // الوحدات هي أول حاجة تقابل المستخدم — الملخص بينزل تحت خالص
        if (p.units.isEmpty()) {
            content.addView(Ui.card(ctx) {
                addView(Ui.value(ctx, "المشروع فاضي"))
                addView(Ui.sub(ctx, "ضيف أول وحدة بالمقاسات."))
            })
        } else {
            content.addView(Ui.section(ctx, "وحدات المشروع"))
            p.units.forEachIndexed { index, u ->
                content.addView(unitCard(ctx, p, index, u, settings))
            }
        }
        content.addView(Ui.button(ctx, "إنشاء وحدة جديدة", primary = true) {
            (activity as? MainActivity)?.push(UnitFormFragment.newInstance(p.id))
        })

        content.addView(Ui.section(ctx, "إجمالي خامات المشروع"))
        content.addView(Ui.card(ctx) {
            addView(Ui.kv(ctx, "عدد الوحدات", p.units.size.toString()))
            addView(Ui.kv(ctx, "عدد القطع", totals.pieces.toString()))
            addView(Ui.kv(ctx, "مساحة الخام (م²)", fmt(totals.areaM2)))
            if (totals.edgeByCode.isNotEmpty()) {
                addView(Ui.divider(ctx))
                totals.edgeByCode.toList().sortedByDescending { it.second }.forEach { (code, m) ->
                    addView(Ui.kv(ctx, "${EdgeMeters.describe(code)} (م)", fmtM(m)))
                }
                addView(Ui.kv(ctx, "إجمالي أمتار الشريط (م)", fmtM(totals.edgeMeters)))
            }
        })

        content.addView(Ui.button(ctx, "تصدير PDF للمشروع", primary = false) {
            val engine = PartsEngine(settings)
            val blocks = p.units.mapIndexed { i, one ->
                val t = ProjectTotalsCalc.of(settings, listOf(one))
                val parts = engine.parts(one)
                val warn = PartWarnings.byIndex(one, parts, settings.chassisHandleDrop)
                PdfExport.Block(
                    "${i + 1}) ${UnitTypes.labelOf(one.type)} — ${fmt(one.width)} × ${fmt(one.height)} × ${fmt(one.depth)} سم",
                    listOf(
                        "${t.lines} سطر · ${t.pieces} قطعة · ${fmt(t.areaM2)} م² · شريط ${fmtM(t.edgeMeters)} م"
                    ),
                    parts.mapIndexed { k, part ->
                        listOf(
                            (k + 1).toString(),
                            if (warn[k] == null) part.name else part.name + " " + PartWarnings.MARK,
                            fmt(part.width),
                            fmt(part.height),
                            part.qty.toString(),
                            if (part.edge.isBlank()) "مفيش شريط" else EdgeMeters.describe(part.edge)
                        )
                    }
                )
            }
            val file = PdfExport.buildBlocks(
                ctx,
                "خامات المشروع — " + p.name.ifBlank { "من غير اسم" },
                listOf(
                    "عدد الوحدات: ${p.units.size}",
                    "عدد القطع: ${totals.pieces}",
                    "مساحة الخام: ${fmt(totals.areaM2)} م²",
                    "إجمالي الشريط: ${fmtM(totals.edgeMeters)} م"
                ),
                listOf(
                    PdfExport.Column("م", 0.5f),
                    PdfExport.Column("القطعة", 2.0f),
                    PdfExport.Column("العرض", 0.9f),
                    PdfExport.Column("الارتفاع", 0.9f),
                    PdfExport.Column("الكمية", 0.8f),
                    PdfExport.Column("شريط الحافة", 2.0f)
                ),
                blocks,
                "خامات-المشروع.pdf"
            )
            (activity as? MainActivity)?.push(PdfPreviewFragment.newInstance(file.absolutePath, "خامات المشروع"))
        })

        content.addView(Ui.space(ctx, 8))
        content.addView(Ui.button(ctx, "حذف المشروع", primary = false) {
            AlertDialog.Builder(ctx)
                .setTitle("حذف المشروع")
                .setMessage("هيتحذف المشروع وكل وحداته.")
                .setPositiveButton("حذف") { _, _ ->
                    Data.deleteProject(p.id)
                    Data.save(ctx)
                    (activity as? MainActivity)?.back()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        })
    }

    /** كارت الوحدة: الاسم والمقاس والتفاصيل، ومعاهم مربعين: قلم للتعديل وسلة حمرا للحذف. */
    private fun unitCard(ctx: Context, p: com.nova.kupecut.model.Project, index: Int, u: UnitSpec, settings: AppSettings): View {
        val t = ProjectTotalsCalc.of(settings, listOf(u))
        val bits = mutableListOf<String>()
        if (UnitTypes.hasShelves(u.type)) bits += "رفوف ${u.shelfCount}"
        if (UnitTypes.hasDoors(u.type)) bits += "ضلف ${u.doorCount}"
        if (UnitTypes.hasFixedPart(u.type)) bits += "ثابت ${fmt(u.fixedPart)} سم"
        if (UnitTypes.hasDrawers(u.type)) bits += "أدراج ${u.drawerCount} × ${fmt(u.drawerHeight)} سم"
        if (u.copies > 1) bits += "عدد ${u.copies}"
        bits += "${t.lines} سطور · ${t.pieces} قطعة"

        val card = Ui.card(ctx) {
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val texts = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            texts.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            texts.addView(Ui.value(ctx, UnitTypes.labelOf(u.type)))
            texts.addView(TextView(ctx).apply {
                text = "${fmt(u.width)} × ${fmt(u.height)} × ${fmt(u.depth)} سم"
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                setPadding(0, ctx.dp(3), 0, 0)
            })
            texts.addView(TextView(ctx).apply {
                text = bits.joinToString(" · ")
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                setPadding(0, ctx.dp(4), 0, 0)
            })
            row.addView(texts)
            row.addView(iconButton(ctx, R.drawable.ic_edit, R.color.brand, R.color.brand_soft) {
                (activity as? MainActivity)?.push(UnitFormFragment.newInstance(p.id, index))
            })
            row.addView(iconButton(ctx, R.drawable.ic_delete, R.color.danger, R.color.danger_soft) {
                AlertDialog.Builder(ctx)
                    .setTitle("حذف الوحدة")
                    .setMessage("هتتحذف من المشروع.")
                    .setPositiveButton("حذف") { _, _ ->
                        if (index in p.units.indices) p.units.removeAt(index)
                        p.updatedAt = System.currentTimeMillis()
                        Data.save(ctx)
                        rerender()
                    }
                    .setNegativeButton("إلغاء", null)
                    .show()
            })
            addView(row)
        }
        card.setOnClickListener {
            (activity as? MainActivity)?.push(UnitFragment.newInstance(p.id, index))
        }
        return card
    }

    private fun iconButton(ctx: Context, icon: Int, tint: Int, bg: Int, onClick: () -> Unit): FrameLayout {
        val size = ctx.dp(42)
        val box = FrameLayout(ctx)
        box.layoutParams = LinearLayout.LayoutParams(size, size).apply { marginStart = ctx.dp(8) }
        box.background = Ui.rounded(ctx, ContextCompat.getColor(ctx, bg), 12)
        box.isClickable = true
        box.addView(ImageView(ctx).apply {
            setImageResource(icon)
            setColorFilter(ContextCompat.getColor(ctx, tint))
            layoutParams = FrameLayout.LayoutParams(ctx.dp(20), ctx.dp(20), Gravity.CENTER)
        })
        box.setOnClickListener { onClick() }
        return box
    }
}
