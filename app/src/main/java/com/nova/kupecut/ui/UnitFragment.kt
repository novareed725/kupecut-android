package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import com.nova.kupecut.R
import com.nova.kupecut.data.BoardType
import com.nova.kupecut.data.BoardTypesStore
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.EdgeLetter
import com.nova.kupecut.engine.EdgeMeters
import com.nova.kupecut.engine.PartWarnings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.ProjectTotalsCalc
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/**
 * صفحة الوحدة: كارت رأس بالمقاس، خانات المقاسات، خامات الوحدة، الرسمة (خطوط أو مجسّم)،
 * وبعدها كل قطعة في كارت لوحدها.
 */
class UnitFragment : BaseFragment() {

    companion object {
        private const val ARG_ID = "projectId"
        private const val ARG_INDEX = "unitIndex"
        fun newInstance(projectId: String, unitIndex: Int): UnitFragment = UnitFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_ID, projectId)
                putInt(ARG_INDEX, unitIndex)
            }
        }
    }

    private val projectId: String get() = requireArguments().getString(ARG_ID) ?: ""
    private val unitIndex: Int get() = requireArguments().getInt(ARG_INDEX, -1)

    /** وضع الرسمة: خطوط ٢د (الأساسي) أو مجسّم بيتلف بالإصبع. */
    private var threeD = false

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val p = Data.project(projectId)
        val u = p?.units?.getOrNull(unitIndex)
        if (p == null || u == null) {
            content.addView(Ui.heading(ctx, "الوحدة مش موجودة"))
            return
        }

        val settings = SettingsStore.load(ctx)
        val parts = PartsEngine(settings).parts(u)
        val waste = settings.edgeBandingWastePerSize
        val warnings = PartWarnings.byIndex(u, parts, settings.chassisHandleDrop)
        val totals = ProjectTotalsCalc.of(settings, listOf(u))

        content.addView(headerCard(ctx, u))
        content.addView(sizeCells(ctx, u))

        content.addView(Ui.card(ctx) {
            val head = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            head.addView(
                Ui.cardTitle(ctx, if (threeD) "رسمة الوحدة — مجسّم" else "رسمة الوحدة — أمامي").apply {
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
            )
            head.addView(viewToggle(ctx))
            addView(head)
            addView(TextView(ctx).apply {
                text = if (threeD) "اسحب بإصبعك حوالين الوحدة: أفقي = لف، ورأسي = ميل. ضغطة واحدة ترجّع الزاوية."
                else "${fmt(u.width)} × ${fmt(u.height)} × ${fmt(u.depth)} سم — للتوضيح بس."
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                typeface = Ui.regular(ctx)
                fontFeatureSettings = "tnum"
                setPadding(0, ctx.dp(4), 0, ctx.dp(10))
            })
            if (threeD) {
                val model = UnitView3D(ctx)
                model.setUnit(u)
                model.layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(260)
                )
                addView(model)
            } else {
                val img = ImageView(ctx)
                img.layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(210)
                )
                img.scaleType = ImageView.ScaleType.FIT_CENTER
                img.setImageBitmap(UnitDrawing.bitmap(ctx, u, settings, ctx.dp(330), ctx.dp(210), dark = true))
                addView(img)
            }
        })

        content.addView(materialsCard(ctx, u))

        content.addView(Ui.section(ctx, "قائمة القطع"))
        if (parts.isEmpty()) {
            content.addView(Ui.card(ctx) {
                addView(Ui.cardTitle(ctx, "مفيش قطع"))
                addView(Ui.sub(ctx, "النوع ده مش محسوب في النسخة الأولى."))
            })
        } else {
            parts.forEachIndexed { i, part ->
                content.addView(partCard(ctx, u, i, part, warnings[i], waste))
            }
        }

        content.addView(Ui.card(ctx) {
            addView(Ui.cardTitle(ctx, "شريط الحافة"))
            addView(Ui.sub(ctx, "الهدر ${fmt(waste)} سم لكل جنب مشرّط، والمفحار مش بيضيف أمتار."))
            addView(Ui.sub(ctx, EdgeLetter.RULE))
            val byCode = EdgeMeters.byCode(parts, waste)
            if (byCode.isEmpty()) {
                addView(Ui.sub(ctx, "مفيش أجزاء عليها شريط."))
            } else {
                // كل حرف لوحده: O · U · F · I — مجموع أمتار الحرف
                val byLetter = linkedMapOf<String, Double>()
                byCode.forEach { (code, m) ->
                    val letter = EdgeLetter.ofCode(code)
                    byLetter[letter] = (byLetter[letter] ?: 0.0) + m
                }
                byLetter.toList()
                    .sortedBy { EdgeLetter.options.map { o -> o.first }.indexOf(it.first) }
                    .forEach { (letter, m) ->
                        addView(Ui.kv(ctx, "شريط $letter (${EdgeLetter.label(letter)}) — م", fmtM(m)))
                    }
                addView(Ui.divider(ctx))
                addView(Ui.kv(ctx, "إجمالي الشريط (م)", fmtM(EdgeMeters.total(parts, waste))))
                addView(Ui.kv(ctx, "عدد الأجناب المشرّطة", EdgeMeters.totalSides(parts).toString()))
            }
        })

        content.addView(Ui.button(ctx, "تصدير PDF للوحدة", primary = true) {
            val rows = parts.mapIndexed { i, part ->
                val warn = warnings[i]
                listOf(
                    (i + 1).toString(),
                    if (warn == null) part.name else part.name + " " + PartWarnings.MARK,
                    fmt(part.width),
                    fmt(part.height),
                    part.qty.toString(),
                    "شريط " + EdgeLetter.ofPart(part)
                )
            }
            val notes = mutableListOf(
                "${parts.sumOf { it.qty }} ${Ui.pieces(parts.sumOf { it.qty })} · ${fmt(totals.areaM2)} م² · شريط ${fmtM(EdgeMeters.total(parts, waste))} م"
            )
            unitDetails(u)?.let { notes += it }
            materialsLine(ctx, u)?.let { notes += it }
            if (warnings.isNotEmpty()) {
                notes += "${PartWarnings.MARK} = مقاس غير منطقي — الأرقام زي ما هي، مفيش أي تغيير في الحساب"
            }
            val file = PdfExport.buildBlocks(
                ctx,
                "أجزاء الوحدة — " + UnitTypes.labelOf(u.type),
                listOf(
                    "المقاس: ${fmt(u.width)} × ${fmt(u.height)} × ${fmt(u.depth)} سم"
                ),
                listOf(
                    PdfExport.Column("م", 0.5f),
                    PdfExport.Column("القطعة", 2.0f),
                    PdfExport.Column("العرض", 0.9f),
                    PdfExport.Column("الارتفاع", 0.9f),
                    PdfExport.Column("الكمية", 0.8f),
                    PdfExport.Column("شريط", 1.1f)
                ),
                listOf(
                    PdfExport.Block(
                        UnitTypes.labelOf(u.type),
                        "${fmt(u.width)} × ${fmt(u.height)} × ${fmt(u.depth)} سم",
                        notes,
                        rows,
                        UnitDrawing.bitmap(ctx, u, settings, 720, 440)
                    )
                ),
                "أجزاء-الوحدة-${UnitTypes.labelOf(u.type)}-${fmt(u.width)}x${fmt(u.height)}.pdf"
            )
            (activity as? MainActivity)?.push(PdfPreviewFragment.newInstance(file.absolutePath, "أجزاء الوحدة"))
        })

        // سمك الوحدة: محفوظ وقت الإنشاء، و«تحديث الإعدادات» جوه الوحدة بس
        val savedMm = u.boardThicknessMm
        val nowMm = Math.round(settings.counterThickness * 1000.0) / 100.0
        content.addView(Ui.card(ctx) {
            addView(Ui.section(ctx, "إعدادات الوحدة"))
            addView(Ui.sub(ctx, "السمك المحفوظ في الوحدة: " + (savedMm?.let { BoardType.num(it) + " مم" } ?: "مش محفوظ") + " · الإعداد الحالي: " + BoardType.num(nowMm) + " مم"))
            if (savedMm != null && Math.abs(savedMm - nowMm) > 1e-9) {
                addView(Ui.warn(ctx, "الإعداد الحالي اتغيّر. الوحدة لسه بسمكها المحفوظ لحد ما تحدّثها."))
            }
            addView(Ui.button(ctx, "تحديث الإعدادات", primary = false) {
                val now = SettingsStore.load(ctx)
                val ids = BoardTypesStore.load(ctx).map { it.id }.toSet()
                u.boardThicknessMm = Math.round(now.counterThickness * 1000.0) / 100.0
                if (u.chassisBoardType !in ids) u.chassisBoardType = BoardType.DEFAULT_ID
                if (u.doorBoardType !in ids) u.doorBoardType = BoardType.DEFAULT_ID
                if (u.backBoardType !in ids) u.backBoardType = BoardType.DEFAULT_ID
                p.updatedAt = System.currentTimeMillis()
                Data.save(ctx)
                rerender()
            })
        })
        content.addView(Ui.button(ctx, "تقطيع سريع", primary = false) {
            (activity as? MainActivity)?.push(CutFragment.quick(projectId, unitIndex))
        })
        content.addView(Ui.space(ctx, 8))
    }

    // ===== خانات المقاسات =====

    /** خانات المقاسات: العرض · الارتفاع · العمق، وعدد الأدراج بس للوحدة اللي فيها أدراج. */
    private fun sizeCells(ctx: Context, u: UnitSpec): View {
        val cells = mutableListOf(
            "العرض" to fmt(u.width) + " سم",
            "الارتفاع" to fmt(u.height) + " سم",
            "العمق" to fmt(u.depth) + " سم"
        )
        if (UnitTypes.hasDrawers(u.type) && u.drawerCount > 0) {
            cells += "عدد الأدراج" to u.drawerCount.toString()
        }
        val wrap = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        cells.chunked(2).forEach { pair ->
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEachIndexed { i, c ->
                if (i > 0) row.addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(ctx.dp(8), 1) })
                row.addView(cell(ctx, c.first, c.second))
            }
            // خانة لوحدها في آخر سطر بتاخد نص العرض زي التانية بالظبط
            if (pair.size == 1) {
                row.addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
            }
            row.setPadding(0, 0, 0, ctx.dp(8))
            wrap.addView(row)
        }
        wrap.setPadding(0, 0, 0, ctx.dp(4))
        return wrap
    }

    private fun cell(ctx: Context, label: String, value: String): View {
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = Ui.rounded(ctx, ContextCompat.getColor(ctx, R.color.surface_alt), 12)
            setPadding(ctx.dp(10), ctx.dp(8), ctx.dp(10), ctx.dp(8))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        box.addView(TextView(ctx).apply {
            text = label
            textSize = 11f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
        })
        box.addView(TextView(ctx).apply {
            text = value
            textSize = 19f
            setTextColor(ContextCompat.getColor(ctx, R.color.numbers))
            typeface = Ui.bold(ctx)
            fontFeatureSettings = "tnum"
            setPadding(0, ctx.dp(2), 0, 0)
        })
        return box
    }

    /** زرار واحد بيبدّل الرسمة بين الخطوط والمجسّم. */
    private fun viewToggle(ctx: Context): View = TextView(ctx).apply {
        text = if (threeD) "خطوط 2D" else "مجسّم 3D"
        textSize = 13f
        typeface = Ui.semi(ctx)
        setTextColor(ContextCompat.getColor(ctx, R.color.on_brand))
        background = Ui.rounded(ctx, ContextCompat.getColor(ctx, R.color.brand), 18)
        setPadding(ctx.dp(14), ctx.dp(8), ctx.dp(14), ctx.dp(8))
        isClickable = true
        setOnClickListener {
            threeD = !threeD
            rerender()
        }
    }

    // ===== الخامات =====

    /** خامة وسُمك الشاسيه والضلف والظهر — من أنواع الألواح اللي الوحدة بتشاور عليها. */
    private fun materialsCard(ctx: Context, u: UnitSpec): View = Ui.card(ctx) {
        addView(Ui.cardTitle(ctx, "خامات الوحدة"))
        addView(Ui.sub(ctx, "الخامة والسُمك لكل جزء: الشاسيه والضلف والظهر."))
        val types = BoardTypesStore.load(ctx).associateBy { it.id }
        val rows = listOf(
            "الشاسيه" to u.chassisBoardType,
            "الضلف" to u.doorBoardType,
            "الظهر" to u.backBoardType
        )
        rows.forEachIndexed { i, (label, id) ->
            if (i > 0) addView(Ui.divider(ctx))
            val t = types[id] ?: types[BoardType.DEFAULT_ID] ?: BoardType.basic()
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, ctx.dp(6), 0, ctx.dp(6))
            }
            row.addView(TextView(ctx).apply {
                text = label
                textSize = 13.5f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                typeface = Ui.regular(ctx)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            val col = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.END
            }
            col.addView(TextView(ctx).apply {
                text = t.name
                textSize = 16f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                typeface = Ui.semi(ctx)
                gravity = Gravity.END
            })
            col.addView(TextView(ctx).apply {
                text = t.sizeLabel + " · " + BoardType.num(t.effectiveThicknessMm) + " مم"
                textSize = 12.5f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                typeface = Ui.regular(ctx)
                gravity = Gravity.END
                fontFeatureSettings = "tnum"
            })
            row.addView(col)
            addView(row)
        }
    }

    /** سطر الخامات للـPDF. */
    private fun materialsLine(ctx: Context, u: UnitSpec): String? {
        val types = BoardTypesStore.load(ctx).associateBy { it.id }
        fun of(id: String): String {
            val t = types[id] ?: types[BoardType.DEFAULT_ID] ?: BoardType.basic()
            return t.name + " " + BoardType.num(t.effectiveThicknessMm) + " مم"
        }
        return "الشاسيه: " + of(u.chassisBoardType) + " · الضلف: " + of(u.doorBoardType) +
            " · الظهر: " + of(u.backBoardType)
    }

    /** سطر تفاصيل الوحدة (رفوف/ضلف/ثابت/أدراج) — بيرجع null لو مفيش حاجة. */
    private fun unitDetails(u: UnitSpec): String? {
        val bits = mutableListOf<String>()
        if (UnitTypes.hasShelves(u.type)) bits += "رفوف ${u.shelfCount}"
        if (UnitTypes.hasDoors(u.type)) bits += "ضلف ${u.doorCount}"
        if (UnitTypes.hasFixedPart(u.type) && u.fixedPart > 0) bits += "ثابت ${fmt(u.fixedPart)} سم"
        if (UnitTypes.hasDrawers(u.type)) bits += "أدراج ${u.drawerCount} × ${fmt(u.drawerHeight)} سم"
        if (u.copies > 1) bits += "عدد ${u.copies}"
        return if (bits.isEmpty()) null else bits.joinToString(" · ")
    }

    /** كارت الرأس: الاسم والمقاس الكبير وزرار تعديل. */
    private fun headerCard(ctx: Context, u: UnitSpec): View {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(20).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            strokeWidth = ctx.dp(1)
            strokeColor = ContextCompat.getColor(ctx, R.color.line)
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(12) }
        }
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(ctx.dp(16), ctx.dp(16), ctx.dp(16), ctx.dp(16))
        }
        val texts = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(ctx).apply {
            text = "الوحدة المختارة"
            textSize = 12f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
        })
        texts.addView(TextView(ctx).apply {
            text = UnitTypes.labelOf(u.type)
            textSize = 18f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.bold(ctx)
            setPadding(0, ctx.dp(2), 0, 0)
        })
        unitDetails(u)?.let { d ->
            texts.addView(TextView(ctx).apply {
                text = d
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                typeface = Ui.regular(ctx)
                setPadding(0, ctx.dp(6), 0, 0)
            })
        }
        row.addView(texts)
        row.addView(Ui.iconButton(
            ctx, R.drawable.ic_edit, R.color.brand_light, R.color.surface_alt, R.color.brand,
            sizeDp = 34, iconDp = 16
        ) {
            (activity as? MainActivity)?.push(UnitFormFragment.newInstance(projectId, unitIndex))
        })
        card.addView(row)
        return card
    }

    /**
     * كارت القطعة: اسم القطعة والكمية فوق، والمقاس الكبير في النص، وتحته حرف الشريط والسمك لو موجود.
     * مفيش خانة «اتقطعت» هنا — اتشالت بقرار إبراهيم.
     */
    private fun partCard(
        ctx: Context,
        u: UnitSpec,
        index: Int,
        part: com.nova.kupecut.model.Part,
        warning: String?,
        waste: Double
    ): View {
        val card = MaterialCardView(ctx).apply {
            radius = ctx.dp(14).toFloat()
            setCardBackgroundColor(ContextCompat.getColor(ctx, R.color.surface))
            strokeWidth = ctx.dp(if (warning == null) 1 else 2)
            strokeColor = ContextCompat.getColor(ctx, if (warning == null) R.color.line else R.color.warn)
            cardElevation = 0f
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(10) }
        }
        val inner = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(ctx.dp(14), ctx.dp(12), ctx.dp(14), ctx.dp(12))
        }

        val top = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(TextView(ctx).apply {
            text = part.name
            textSize = 15f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.bold(ctx)
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        })
        // حرف الشريط جنب الكمية: O · U · F · I · —
        val letter = EdgeLetter.ofPart(part)
        top.addView(TextView(ctx).apply {
            text = "شريط $letter"
            textSize = 12f
            setTextColor(ContextCompat.getColor(ctx, if (letter == EdgeLetter.NONE) R.color.ink_soft else R.color.brand_light))
            typeface = Ui.semi(ctx)
            background = Ui.rounded(
                ctx,
                ContextCompat.getColor(ctx, if (letter == EdgeLetter.NONE) R.color.surface_alt else R.color.brand_soft),
                10
            )
            setPadding(ctx.dp(8), ctx.dp(3), ctx.dp(8), ctx.dp(3))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = ctx.dp(8) }
        })
        top.addView(TextView(ctx).apply {
            text = "×${part.qty}"
            textDirection = View.TEXT_DIRECTION_LTR
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
            typeface = Ui.bold(ctx)
            fontFeatureSettings = "tnum"
            setPadding(ctx.dp(8), 0, 0, 0)
        })
        inner.addView(top)

        // المقاس بالاسم مش رقمين جنب بعض
        inner.addView(TextView(ctx).apply {
            text = "الطول " + fmt(part.width) + " سم · العرض " + fmt(part.height) + " سم"
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            fontFeatureSettings = "tnum"
            setPadding(0, ctx.dp(3), 0, 0)
        })

        val details = mutableListOf<String>()
        if (letter != EdgeLetter.NONE) {
            details += "شريط ${fmtM(EdgeMeters.meters(part, waste))} م"
        }
        part.thickness?.let { details += "سمك ${fmt(it)} سم" }
        if (details.isNotEmpty()) {
            inner.addView(TextView(ctx).apply {
                text = details.joinToString(" · ")
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                typeface = Ui.regular(ctx)
                setPadding(0, ctx.dp(4), 0, 0)
            })
        }

        if (warning != null) {
            inner.addView(TextView(ctx).apply {
                text = "⚠ $warning — الرقم زي ما هو"
                textSize = 13f
                setTextColor(ContextCompat.getColor(ctx, R.color.warn))
                typeface = Ui.regular(ctx)
                setPadding(0, ctx.dp(6), 0, 0)
            })
        }

        card.addView(inner)
        return card
    }
}
