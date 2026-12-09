package com.nova.kupecut.ui

import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.text.InputType
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.switchmaterial.SwitchMaterial
import com.nova.kupecut.R
import com.nova.kupecut.data.BoardType
import com.nova.kupecut.data.BoardTypesStore
import com.nova.kupecut.data.CutRow
import com.nova.kupecut.data.CutRows
import com.nova.kupecut.data.Data
import com.nova.kupecut.data.Prefs
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.EdgeLetter
import com.nova.kupecut.engine.Nesting
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.UnitSpec

/**
 * شاشة التقطيع على شكل شاشة الموقع:
 * خمس خانات أرقام فوق (الألواح · القطع · متوسط الهدر · أكبر متبقّى · مرفوضة)،
 * وبعدها لكل نوع لوح: شرائح الألواح بنِسَب الهدر، واللوح المختار برسمته ومفتاح ألوانه وجدول قطعه،
 * وتسلسل القص تحتهم. مفتاح «تدوير القطع» بيغيّر التوزيع قدام المستخدم.
 */
class CutFragment : BaseFragment() {

    companion object {
        private const val ARG_PROJECT = "projectId"
        private const val ARG_UNIT = "unitIndex"
        private const val ARG_MANUAL = "manual"

        /** تقطيع من جدول الدخل اليدوي — زي صفحة الأوبتيميزر في الموقع. */
        fun manual(): CutFragment = CutFragment().apply {
            arguments = Bundle().apply { putBoolean(ARG_MANUAL, true) }
        }

        /** تقطيع سريع لوحدة واحدة. */
        fun quick(projectId: String, unitIndex: Int): CutFragment = CutFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_PROJECT, projectId)
                putInt(ARG_UNIT, unitIndex)
            }
        }

        /** تقطيع كل وحدات المشروع. */
        fun forProject(projectId: String): CutFragment = quick(projectId, -1)
    }

    private val projectId: String get() = arguments?.getString(ARG_PROJECT) ?: ""
    private val unitIndex: Int get() = arguments?.getInt(ARG_UNIT, -1) ?: -1

    /** وضع جدول الدخل اليدوي. */
    private val manual: Boolean get() = arguments?.getBoolean(ARG_MANUAL, false) == true

    /** أسطر جدول الدخل (وضع [manual] بس). */
    private var rows: MutableList<CutRow> = mutableListOf()

    /** السماح بدوران القطع ٩٠° — زي مفتاح الموقع. */
    private var allowRotate = true

    /** اللوح المختار لكل نوع لوح. */
    private val selectedSheet = mutableMapOf<String, Int>()

    override fun build() {
        val ctx: Context = requireContext()
        Data.ensure(ctx)
        val project = if (manual) null else Data.project(projectId)
        val settings = SettingsStore.load(ctx)
        val types = BoardTypesStore.load(ctx)
        val typeById = types.associateBy { it.id }

        val units: List<UnitSpec> = if (manual) {
            emptyList()
        } else if (unitIndex >= 0) {
            listOfNotNull(project?.units?.getOrNull(unitIndex))
        } else {
            project?.units.orEmpty()
        }

        content.addView(Ui.heading(ctx, if (manual || unitIndex < 0) "التقطيع" else "تقطيع سريع"))
        content.addView(
            Ui.sub(
                ctx,
                when {
                    manual -> "جدول الدخل: الطول والعرض بالسنتيمتر، الكمية، والخامة."
                    unitIndex >= 0 -> "الوحدة: " + (units.firstOrNull()?.let { UnitTypes.labelOf(it.type) } ?: "—")
                    else -> "المشروع: " + (project?.name?.ifBlank { "من غير اسم" } ?: "—")
                }
            )
        )

        if (manual) {
            rows = CutRows.load(ctx)
            content.addView(inputCard(ctx, types))
        } else if (units.isEmpty()) {
            content.addView(Ui.card(ctx) { addView(Ui.sub(ctx, "مفيش وحدات تتقطّع.")) })
            return
        }

        // قطع كل وحدة على نوع لوحها، والعدد بيعمل وحدات كاملة
        val byType = linkedMapOf<String, MutableList<Nesting.Piece>>()
        var skippedParts = 0
        val skippedUnits = sortedSetOf<Int>()
        if (manual) {
            // كل سطر في الجدول = قطعة بالكمية بتاعتها، ونوع اللوح من عمود الخامة
            rows.forEachIndexed { i, r ->
                if (!r.checked || !r.valid) return@forEachIndexed
                val typeId = if (typeById.containsKey(r.boardTypeId)) r.boardTypeId else BoardType.DEFAULT_ID
                byType.getOrPut(typeId) { mutableListOf() }.add(
                    Nesting.Piece(
                        id = "row:" + i,
                        label = "سطر " + (i + 1),
                        unitNo = 0,
                        wMm = r.lengthMm,
                        hMm = r.widthMm,
                        qty = r.qty,
                        edge = ""
                    )
                )
            }
        } else units.forEachIndexed { ui, u ->
            val copies = if (u.copies > 0) u.copies else 1
            val parts = PartsEngine(settings).parts(u)
            parts.forEach { p ->
                val typeId = when (p.name) {
                    "ضلفة" -> u.doorBoardType
                    "ظهر" -> u.backBoardType
                    else -> u.chassisBoardType
                }.let { if (typeById.containsKey(it)) it else BoardType.DEFAULT_ID }
                val wMm = Math.round(p.width * 10.0).toInt()
                val hMm = Math.round(p.height * 10.0).toInt()
                if (wMm <= 0 || hMm <= 0) {
                    skippedParts++
                    skippedUnits += ui + 1
                    return@forEach
                }
                val list = byType.getOrPut(typeId) { mutableListOf() }
                for (c in 1..copies) {
                    list.add(
                        Nesting.Piece(
                            id = "$ui:$c:${p.name}",
                            label = p.name,
                            unitNo = ui + 1,
                            wMm = wMm,
                            hMm = hMm,
                            qty = p.qty,
                            edge = p.edge
                        )
                    )
                }
            }
        }

        var totalBoards = 0
        var totalPieces = 0
        var totalWaste = 0.0
        var unplacedCount = 0
        var biggestRemnant = 0

        val results = byType.map { (typeId, pieces) ->
            val bt = typeById[typeId] ?: BoardType.basic()
            val board = Nesting.Board(
                typeId = typeId,
                wMm = Math.round(bt.widthCm * 10.0).toInt(),
                hMm = Math.round(bt.heightCm * 10.0).toInt(),
                kerfMm = Math.round(settings.kerfMm).toInt(),
                trimMm = Math.round(settings.trimCm * 10.0).toInt(),
                minRemnantMm = Math.round(settings.minRemnantCm * 10.0).toInt()
            )
            val r = Nesting.nest(pieces, board, budgetMs = 2000L, allowRotate = allowRotate)
            totalBoards += r.sheetCount
            totalPieces += r.pieceCount
            totalWaste += r.wastePct
            unplacedCount += r.unplaced.size
            r.sheets.forEach { sh ->
                sh.remnants.forEach { rm ->
                    val area = rm.w.toLong() * rm.h
                    if (area > biggestRemnant) biggestRemnant = area.toInt()
                }
            }
            bt to r
        }

        // أكبر متبقّى: أطول ضلع × أقصر ضلع بالمليمتر
        var remnantText = "—"
        if (biggestRemnant > 0) {
            var best = 0L
            var bw = 0
            var bh = 0
            results.forEach { (_, r) ->
                r.sheets.forEach { sh ->
                    sh.remnants.forEach { rm ->
                        val area = rm.w.toLong() * rm.h
                        if (area > best) {
                            best = area
                            bw = maxOf(rm.w, rm.h)
                            bh = minOf(rm.w, rm.h)
                        }
                    }
                }
            }
            remnantText = mmCm(bw) + "×" + mmCm(bh)
        }

        content.addView(kpiRow(ctx, totalBoards, totalPieces, if (results.isEmpty()) 0.0 else totalWaste / results.size, remnantText, unplacedCount))

        content.addView(rotateCard(ctx))

        if (skippedParts > 0) {
            content.addView(Ui.card(ctx) {
                addView(
                    Ui.warn(
                        ctx,
                        "$skippedParts قطعة اتجاهلت لأن مقاسها صفر أو سالب — الوحدات: " +
                            skippedUnits.joinToString("، ")
                    )
                )
            })
        }

        if (manual && results.isEmpty()) {
            content.addView(
                Ui.card(ctx) {
                    addView(Ui.sub(ctx, "مفيش سطر داخل الحساب — علّم على سطر واحد على الأقل أو اضغط «إضافة سطر»."))
                }
            )
        }

        results.forEach { (bt, r) ->
            content.addView(boardTypeCard(ctx, bt, r, settings.kerfMm))
        }

        if (manual) content.addView(manualFooter(ctx))
    }

    /** جدول الدخل: الطول · العرض · الكمية · الخامة — بعلامة صح وزرار مسح لكل سطر. */
    private fun inputCard(ctx: Context, types: List<BoardType>): View = Ui.card(ctx) {
        addView(Ui.cardTitle(ctx, "جدول الدخل"))
        addView(
            Ui.sub(
                ctx,
                "الطول × العرض بالسنتيمتر. علّم على السطر اللي داخل الحساب، والخامة بتتحدد لكل سطر."
            )
        )
        addView(
            Ui.tableRow(
                ctx,
                listOf("", "الطول", "العرض", "الكمية", "الخامة", ""),
                floatArrayOf(0.5f, 1f, 1f, 0.8f, 1.4f, 0.5f),
                true
            )
        )
        val snapshot = rows.toList()
        snapshot.forEachIndexed { i, r -> addView(cutRowView(ctx, i, r, types)) }
        if (snapshot.isEmpty()) addView(Ui.sub(ctx, "الجدول فاضي — اضغط «إضافة سطر»."))

        addView(
            LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, ctx.dp(8), 0, 0)
                addView(
                    Ui.button(ctx, "إضافة سطر", primary = false) {
                        rows.add(
                            CutRow(
                                lengthMm = 0,
                                widthMm = 0,
                                qty = 1,
                                boardTypeId = types.firstOrNull()?.id ?: BoardType.DEFAULT_ID
                            )
                        )
                        CutRows.save(ctx, rows)
                        rerender()
                    }.apply {
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                            .apply { marginEnd = ctx.dp(8) }
                    }
                )
                addView(
                    Ui.button(ctx, "احسب التقطيع") {
                        CutRows.save(ctx, rows)
                        rerender()
                    }.apply {
                        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                    }
                )
            }
        )
        addView(Ui.sub(ctx, "علامة الصح = السطر داخل الحساب. ✕ بيمسح السطر من الجدول."))
    }

    private fun cutRowView(ctx: Context, index: Int, r: CutRow, types: List<BoardType>): View {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, ctx.dp(2), 0, ctx.dp(2))
        }
        row.addView(CheckBox(ctx).apply {
            isChecked = r.checked
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.5f)
            setOnCheckedChangeListener { _, checked ->
                r.checked = checked
                CutRows.save(ctx, rows)
                rerender()
            }
        })

        fun cell(value: String, weight: Float, numeric: Boolean, onChange: (String) -> Unit) {
            val et = EditText(ctx).apply {
                setText(value)
                textDirection = View.TEXT_DIRECTION_LTR
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                typeface = Ui.semi(ctx)
                fontFeatureSettings = "tnum"
                background = Ui.outline(
                    ctx,
                    ContextCompat.getColor(ctx, R.color.surface_alt),
                    8,
                    1,
                    ContextCompat.getColor(ctx, R.color.line)
                )
                inputType = if (numeric) {
                    InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                } else {
                    InputType.TYPE_CLASS_NUMBER
                }
                setPadding(ctx.dp(4), ctx.dp(8), ctx.dp(4), ctx.dp(8))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight)
                    .apply { marginEnd = ctx.dp(4) }
            }
            et.doAfterTextChanged { onChange(it?.toString() ?: "") }
            row.addView(et)
        }

        cell(mmCm(r.lengthMm), 1f, true) { r.lengthMm = cmToMm(it) }
        cell(mmCm(r.widthMm), 1f, true) { r.widthMm = cmToMm(it) }
        cell(if (r.qty > 0) r.qty.toString() else "", 0.8f, false) { r.qty = digitsOf(it).toIntOrNull() ?: 0 }

        val bt = types.firstOrNull { it.id == r.boardTypeId } ?: types.firstOrNull()
        row.addView(TextView(ctx).apply {
            text = bt?.name ?: "أساسي"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_light))
            typeface = Ui.semi(ctx)
            background = Ui.rounded(ctx, ContextCompat.getColor(ctx, R.color.brand_soft), 10)
            setPadding(ctx.dp(6), ctx.dp(10), ctx.dp(6), ctx.dp(10))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f)
                .apply { marginEnd = ctx.dp(4) }
            isClickable = true
            setOnClickListener {
                val names = types.map { it.name + " · " + it.sizeLabel }.toTypedArray()
                AlertDialog.Builder(ctx)
                    .setTitle("الخامة")
                    .setItems(names) { _, which ->
                        types.getOrNull(which)?.let { r.boardTypeId = it.id }
                        CutRows.save(ctx, rows)
                        rerender()
                    }
                    .show()
            }
        })

        row.addView(TextView(ctx).apply {
            text = "✕"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.danger))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.5f)
            isClickable = true
            setOnClickListener {
                if (index in rows.indices) rows.removeAt(index)
                CutRows.save(ctx, rows)
                rerender()
            }
        })
        return row
    }

    /** تحت الجدول: تقطيع مشروع محفوظ + رجّع الجدول الجاهز. */
    private fun manualFooter(ctx: Context): View = Ui.card(ctx) {
        addView(Ui.cardTitle(ctx, "الجدول"))
        addView(Ui.sub(ctx, rows.count { it.checked && it.valid }.toString() + " سطر داخل الحساب من " + rows.size + "."))
        addView(Ui.button(ctx, "رجّع الجدول الجاهز", primary = false) {
            rows = CutRows.reseed(ctx)
            rerender()
        })
        val projects = Data.projects
        if (projects.isNotEmpty()) {
            addView(Ui.button(ctx, "تقطيع مشروع محفوظ", primary = false) {
                val p = projects.firstOrNull { it.id == Prefs.lastProjectId(ctx) } ?: projects.first()
                (activity as? MainActivity)?.open(CutFragment.forProject(p.id))
            })
        }
    }

    /** «216.4» ← 2164 مم. الأرقام العربية بتتحوّل لاتنجليزي. */
    private fun cmToMm(text: String): Int {
        val norm = digitsOf(text).replace(',', '.')
        val v = norm.toDoubleOrNull() ?: return 0
        return Math.round(v * 10.0).toInt()
    }

    private fun digitsOf(text: String): String = text.trim().map { c ->
        when {
            c in '\u0660'..'\u0669' -> '0' + (c - '\u0660')
            c in '\u06F0'..'\u06F9' -> '0' + (c - '\u06F0')
            else -> c
        }
    }.joinToString("").filter { it.isDigit() || it == '.' }

    /** خمس خانات الأرقام اللي فوق — زي كروت الموقع. */
    private fun kpiRow(
        ctx: Context,
        boards: Int,
        pieces: Int,
        waste: Double,
        remnant: String,
        unplaced: Int
    ): View {
        val scroll = HorizontalScrollView(ctx).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = ctx.dp(10) }
        }
        val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
        fun box(title: String, value: String, tint: Int, bg: Int) {
            val cell = Ui.stat(ctx, title, value, tint, bg)
            cell.layoutParams = LinearLayout.LayoutParams(ctx.dp(104), ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { marginEnd = ctx.dp(8) }
            row.addView(cell)
        }
        box("الألواح", boards.toString(), R.color.stat_navy_ink, R.color.stat_navy_bg)
        box("القطع", pieces.toString(), R.color.stat_teal_ink, R.color.stat_teal_bg)
        box("متوسط الهدر", fmt(waste) + "%", R.color.stat_amber_ink, R.color.stat_amber_bg)
        box("أكبر متبقّى", remnant, R.color.stat_navy_ink, R.color.stat_navy_bg)
        box(
            "مرفوضة",
            unplaced.toString(),
            if (unplaced > 0) R.color.danger else R.color.stat_teal_ink,
            if (unplaced > 0) R.color.danger_soft else R.color.stat_teal_bg
        )
        scroll.addView(row)
        return scroll
    }

    /** مفتاح تدوير القطع: النتيجة بتتغيّر قدام المستخدم. */
    private fun rotateCard(ctx: Context): View = Ui.card(ctx) {
        val row = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val texts = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(ctx).apply {
            text = "السماح بدوران القطع 90°"
            textSize = 15f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.semi(ctx)
        })
        texts.addView(TextView(ctx).apply {
            text = "الدوران بيقلّل عدد الألواح والهدر. اقفله لو الخامة ليها عرق."
            textSize = 12.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            setPadding(0, ctx.dp(3), 0, 0)
        })
        row.addView(texts)
        val sw = SwitchMaterial(ctx).apply {
            isChecked = allowRotate
            setPadding(ctx.dp(8), 0, 0, 0)
        }
        sw.setOnCheckedChangeListener { _, checked ->
            if (checked != allowRotate) {
                allowRotate = checked
                rerender()
            }
        }
        row.addView(sw)
        addView(row)
    }

    /** كارت نوع اللوح: الاسم والمقاس والشرائح واللوح المختار. */
    private fun boardTypeCard(
        ctx: Context,
        bt: BoardType,
        r: Nesting.Result,
        kerfMm: Double
    ): View = Ui.card(ctx) {
        val head = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val texts = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        texts.addView(TextView(ctx).apply {
            text = bt.name
            textSize = 17f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink))
            typeface = Ui.bold(ctx)
        })
        texts.addView(TextView(ctx).apply {
            text = bt.sizeLabel + " سم · " + r.sheetCount + " " + Ui.pieces(r.sheetCount) +
                " · سُمك المنشار " + fmt(kerfMm / 10.0) + " سم" +
                " · التحسين: " + r.attempts + " ترتيب في " + fmt(r.elapsedMs / 1000.0) + " ث"
            textSize = 12.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            fontFeatureSettings = "tnum"
            setPadding(0, ctx.dp(2), 0, 0)
        })
        head.addView(texts)
        head.addView(TextView(ctx).apply {
            text = "هدر " + fmt(r.wastePct) + "%"
            textSize = 13f
            setTextColor(ContextCompat.getColor(ctx, if (r.wastePct > 35) R.color.stat_amber_ink else R.color.brand_light))
            typeface = Ui.semi(ctx)
            background = Ui.rounded(
                ctx,
                ContextCompat.getColor(ctx, if (r.wastePct > 35) R.color.stat_amber_bg else R.color.brand_soft),
                12
            )
            setPadding(ctx.dp(10), ctx.dp(4), ctx.dp(10), ctx.dp(4))
        })
        addView(head)

        if (r.sheets.isEmpty()) {
            addView(Ui.warn(ctx, "مفيش لوح اتوزّعت عليه قطع النوع ده."))
        } else {
            // شرائح الألواح: كل لوح بنسبة هالكه
            val chipsScroll = HorizontalScrollView(ctx).apply {
                isHorizontalScrollBarEnabled = false
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = ctx.dp(10) }
            }
            val chips = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            val current = (selectedSheet[bt.id] ?: 1).coerceIn(1, r.sheetCount)
            r.sheets.forEach { sh ->
                val active = sh.index == current
                val pieceArea = sh.placements.sumOf { it.w.toLong() * it.h }
                val boardArea = sh.boardW.toLong() * sh.boardH
                val pct = if (boardArea == 0L) 0.0 else (boardArea - pieceArea) * 100.0 / boardArea
                chips.addView(TextView(ctx).apply {
                    text = "لوح ${sh.index} · " + fmt(pct) + "%"
                    textSize = 12.5f
                    typeface = Ui.semi(ctx)
                    fontFeatureSettings = "tnum"
                    setTextColor(
                        ContextCompat.getColor(ctx, if (active) R.color.on_brand else R.color.ink)
                    )
                    background = Ui.rounded(
                        ctx,
                        ContextCompat.getColor(ctx, if (active) R.color.brand else R.color.surface_alt),
                        14
                    )
                    setPadding(ctx.dp(12), ctx.dp(7), ctx.dp(12), ctx.dp(7))
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { marginEnd = ctx.dp(8) }
                    isClickable = true
                    setOnClickListener {
                        selectedSheet[bt.id] = sh.index
                        rerender()
                    }
                })
            }
            chipsScroll.addView(chips)
            addView(chipsScroll)

            val sheet = r.sheets.first { it.index == current }
            val pieceArea = sheet.placements.sumOf { it.w.toLong() * it.h }
            val boardArea = sheet.boardW.toLong() * sheet.boardH
            val sheetWaste = if (boardArea == 0L) 0.0 else (boardArea - pieceArea) * 100.0 / boardArea

            // سطر إحصاءات اللوح المختار
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, ctx.dp(10), 0, ctx.dp(6))
                fun stat(label: String, value: String) {
                    addView(TextView(ctx).apply {
                        text = "$label: $value"
                        textSize = 12.5f
                        setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                        typeface = Ui.regular(ctx)
                        fontFeatureSettings = "tnum"
                        setPadding(0, 0, ctx.dp(14), 0)
                    })
                }
                stat("الهدر", fmt(sheetWaste) + "%")
                stat("القطع", sheet.placements.size.toString())
                stat("المساحة المستخدمة", fmt(pieceArea / 10000.0) + " م²")
            })

            val canvas = SheetCanvas(ctx)
            canvas.setSheet(sheet)
            canvas.layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(240)
            )
            addView(canvas)

            // مفتاح الألوان + رموز الشريط
            addView(legendRow(ctx, sheet))

            // جدول قطع اللوح
            addView(TextView(ctx).apply {
                text = "قطع اللوح"
                textSize = 14f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                typeface = Ui.semi(ctx)
                setPadding(0, ctx.dp(12), 0, ctx.dp(4))
            })
            addView(
                Ui.tableRow(
                    ctx, listOf("م", "القطعة", "الوحدة", "العرض", "الطول", "شريط", "مقلوبة"),
                    floatArrayOf(0.45f, 1.9f, 0.7f, 0.8f, 0.8f, 0.7f, 0.8f), true
                )
            )
            sheet.placements.forEachIndexed { i, pl ->
                addView(
                    Ui.tableRow(
                        ctx,
                        listOf(
                            (i + 1).toString(),
                            pl.label,
                            if (pl.unitNo > 0) pl.unitNo.toString() else "—",
                            mmCm(pl.w),
                            mmCm(pl.h),
                            EdgeLetter.ofCode(pl.edge),
                            if (pl.rotated) "نعم" else "—"
                        ),
                        floatArrayOf(0.45f, 1.9f, 0.7f, 0.8f, 0.8f, 0.7f, 0.8f), false
                    )
                )
            }

            // تسلسل القص — زي الأول
            if (sheet.cuts.isNotEmpty()) {
                addView(TextView(ctx).apply {
                    text = "تسلسل القص"
                    textSize = 14f
                    setTextColor(ContextCompat.getColor(ctx, R.color.ink))
                    typeface = Ui.semi(ctx)
                    setPadding(0, ctx.dp(12), 0, ctx.dp(4))
                })
                addView(
                    Ui.tableRow(
                        ctx, listOf("م", "القص", "على", "بيطلّع"),
                        floatArrayOf(0.5f, 1.2f, 1f, 2.4f), true
                    )
                )
                sheet.cuts.take(14).forEach { c ->
                    addView(
                        Ui.tableRow(
                            ctx,
                            listOf(
                                c.index.toString(),
                                if (c.vertical) "رأسي" else "أفقي",
                                mmCm(c.atMm),
                                c.produces
                            ),
                            floatArrayOf(0.5f, 1.2f, 1f, 2.4f), false
                        )
                    )
                }
                if (sheet.cuts.size > 14) {
                    addView(Ui.sub(ctx, "و" + (sheet.cuts.size - 14) + " قص كمان."))
                }
            }
        }

        r.unplaced.forEach { up ->
            addView(Ui.warn(ctx, "قطعة مش داخلة: " + up.label + " " + mmCm(up.w) + " × " + mmCm(up.h) + " — " + up.reason))
        }
    }

    /** مفتاح ألوان القطع + معنى رموز الشريط. */
    private fun legendRow(ctx: Context, sheet: Nesting.Sheet): View {
        val wrap = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, ctx.dp(8), 0, 0)
        }
        val colors = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        SheetCanvas.legend(sheet).forEach { (name, color) ->
            val cell = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, ctx.dp(12), 0)
            }
            cell.addView(View(ctx).apply {
                background = Ui.rounded(ctx, color, 3)
                layoutParams = LinearLayout.LayoutParams(ctx.dp(10), ctx.dp(10))
                    .apply { marginEnd = ctx.dp(4) }
            })
            cell.addView(TextView(ctx).apply {
                text = name
                textSize = 11.5f
                setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
                typeface = Ui.regular(ctx)
            })
            colors.addView(cell)
        }
        wrap.addView(colors)
        wrap.addView(TextView(ctx).apply {
            text = "الشريط خط متقطع بالحرف (O · U · F · I) · «م» = مفحار"
            textSize = 11.5f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_soft))
            typeface = Ui.regular(ctx)
            setPadding(0, ctx.dp(6), 0, 0)
        })
        return wrap
    }

    private fun mmCm(mm: Int): String {
        val v = mm / 10.0
        val r = Math.round(v * 10.0) / 10.0
        return if (r == Math.floor(r)) r.toLong().toString() else r.toString()
    }
}
