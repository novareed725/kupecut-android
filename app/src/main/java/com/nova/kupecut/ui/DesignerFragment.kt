package com.nova.kupecut.ui

import android.app.AlertDialog
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import com.nova.kupecut.data.SettingsStore
import com.nova.kupecut.engine.WardrobeDesigner

/**
 * مصمم الدولاب المخصص: المقاسات ← القواطع ← الفتحات ← محتوى كل فتحة.
 * نفس منطق البروتوتايب (designer v3)، والسماكة بتتاخد من إعدادات التقطيع
 * (خانة السمك هنا بتغيّر تصميم الدولاب بس، مش الإعداد العام).
 */
class DesignerFragment : BaseFragment() {

    private lateinit var d: WardrobeDesigner
    private var sel: String = "root"
    private var view: DesignerView? = null

    private data class Snap(
        val w: Double, val h: Double, val depth: Double, val t: Double,
        val back: Boolean, val plinth: Boolean, val plinthH: Double, val sidesFull: Boolean,
        val divs: List<WardrobeDesigner.Divider>,
        val conts: List<WardrobeDesigner.Content>,
        val sel: String
    )

    private val undoStack = ArrayDeque<Snap>()

    private fun push() {
        undoStack.addLast(
            Snap(
                d.width, d.height, d.depth, d.thicknessCm, d.hasBack, d.hasPlinth, d.plinthHeight,
                d.sidesFull, d.dividers.toList(), d.contents.toList(), sel
            )
        )
        if (undoStack.size > 40) undoStack.removeFirst()
    }

    override fun build() {
        val ctx: Context = requireContext()
        if (!::d.isInitialized) {
            val s = SettingsStore.load(ctx)
            d = WardrobeDesigner(s.counterThickness)
            d.setColumns(listOf(1.0 / 3, 1.0 / 3, 1.0 / 3))
        }

        content.addView(Ui.heading(ctx, "دولاب مخصص"))
        content.addView(Ui.sub(ctx, "المقاسات ← القواطع ← الفتحات ← محتوى كل فتحة. القياس جوه كل فتحة، وكل درج بارتفاعه."))

        // ١) المقاسات
        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "١) مقاسات الدولاب"))
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            fun col(v: View) {
                v.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                row.addView(v)
            }
            col(Ui.field(ctx, "العرض (سم)", fmt(d.width)) { v ->
                v.toDoubleOrNull()?.let { if (it >= 20) { d.width = it; redraw() } }
            })
            val gap = View(ctx); gap.layoutParams = LinearLayout.LayoutParams(ctx.dp(8), 1); row.addView(gap)
            col(Ui.field(ctx, "الارتفاع (سم)", fmt(d.height)) { v ->
                v.toDoubleOrNull()?.let { if (it >= 20) { d.height = it; redraw() } }
            })
            addView(row)
            val row2 = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            fun col2(v: View) {
                v.layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                row2.addView(v)
            }
            col2(Ui.field(ctx, "العمق (سم)", fmt(d.depth)) { v ->
                v.toDoubleOrNull()?.let { if (it >= 15) { d.depth = it; redraw() } }
            })
            val gap2 = View(ctx); gap2.layoutParams = LinearLayout.LayoutParams(ctx.dp(8), 1); row2.addView(gap2)
            col2(Ui.field(ctx, "سمك اللوح (سم)", fmt(d.thicknessCm)) { v ->
                v.toDoubleOrNull()?.let { if (it in 0.6..4.0) { d.thicknessCm = it; redraw() } }
            })
            addView(row2)
            addView(Ui.chips(ctx, "الارتفاع", listOf(
                "220" to "٢٢٠", "230" to "٢٣٠", "240" to "٢٤٠", "240d" to "دريسنج ٢٤٠"
            ), when (d.height) {
                220.0 -> "220"
                230.0 -> "230"
                240.0 -> "240"
                else -> ""
            }) { key ->
                d.height = if (key == "240d") 240.0 else key.toDouble()
                redraw()
            })
            addView(Ui.chips(ctx, "طريقة التجميع", listOf("sides" to "الجنبان كاملان", "base" to "القاعدة والبرنيطة كاملتان"),
                if (d.sidesFull) "sides" else "base") { key ->
                d.sidesFull = key == "sides"; redraw()
            })
            addView(Ui.chips(ctx, "إضافات", listOf("back" to if (d.hasBack) "ظهر ✓" else "ظهر", "plinth" to if (d.hasPlinth) "وزرة ✓" else "وزرة"),
                "") { key ->
                if (key == "back") d.hasBack = !d.hasBack else d.hasPlinth = !d.hasPlinth
                redraw()
            })
        })

        // ٢) القواطع والمعرض
        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "٢) القواطع والفتحات"))
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(Ui.button(ctx, "معرض النماذج", primary = false) { gallery() })
            val gap = View(ctx); gap.layoutParams = LinearLayout.LayoutParams(ctx.dp(8), 1); row.addView(gap)
            row.addView(Ui.button(ctx, "أعمدة متساوية", primary = false) { push(); d.setColumns(List(3) { 1.0 / 3 }); sel = "root"; redraw() })
            addView(row)
            addView(Ui.field(ctx, "مسافة القاطع من اليمين (سم)", "10") { v ->
                pendingOffset = v.toDoubleOrNull() ?: 10.0
            })
            addView(Ui.button(ctx, "+ إضافة قاطع رأسي", primary = false) {
                push()
                val off = pendingOffset
                d.dividers.add(
                    WardrobeDesigner.Divider(
                        "d" + (d.dividers.size + 1), sel, vertical = true, offsetCm = off, origin = "right"
                    )
                )
                redraw()
            })
            addView(Ui.button(ctx, "↶ تراجع", primary = false) { undo() })
            addView(Ui.button(ctx, "تصفير", primary = false) {
                push(); d.dividers.clear(); d.contents.clear(); sel = "root"; redraw()
            })
        })

        // ٣) الرسم
        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "الرسم"))
            val v = DesignerView(ctx).apply {
                designer = d
                selected = sel
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ctx.dp(420))
                onSelect = { id -> sel = id; redraw() }
            }
            view = v
            addView(v)
            val tools = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
                setPadding(0, ctx.dp(6), 0, 0)
            }
            tools.addView(Ui.pill(ctx, "اضغط على فتحة لاختيارها"))
            addView(tools)
        })

        // التحذيرات
        val warns = d.warnings()
        if (warns.isNotEmpty()) {
            content.addView(Ui.card(ctx) {
                addView(Ui.label(ctx, "تحذيرات (مش بتمنع الحساب)"))
                warns.forEach { addView(Ui.warn(ctx, it)) }
            })
        }

        // ٤) محتوى الفتحة المختارة
        val openings = d.layout().openings
        val current = openings.firstOrNull { it.id == sel } ?: openings.firstOrNull()
        if (current != null && sel != current.id) sel = current.id
        content.addView(Ui.card(ctx) {
            addView(Ui.label(ctx, "٣) محتوى الفتحة المختارة"))
            if (current == null) {
                addView(Ui.sub(ctx, "مفيش فتحات."))
            } else {
                addView(Ui.sub(ctx, "الفتحة: " + fmt(current.w) + " × " + fmt(current.h) + " سم"))
                val chips = openings.mapIndexed { i, op -> op.id to ("فتحة " + (i + 1)) }
                addView(Ui.chips(ctx, "اختار الفتحة", chips, current.id) { id -> sel = id; redraw() })
                addView(Ui.chips(ctx, "نوع المحتوى", listOf(
                    "shelf" to "رفوف", "drawers" to "أدراج", "door" to "ضلف", "rail" to "سكة"
                ), kind) { k -> kind = k; rerender() })
                when (kind) {
                    "shelf" -> {
                        addView(Ui.chips(ctx, "طريقة التوزيع", listOf("equal" to "بالتساوي", "ratio" to "بنسب"), shelfMode) { m ->
                            shelfMode = m; rerender()
                        })
                        if (shelfMode == "equal") {
                            addView(Ui.field(ctx, "العدد", count.toString()) { v -> v.toIntOrNull()?.let { count = it.coerceIn(1, 30) } })
                        } else {
                            addView(Ui.field(ctx, "النسب (مثال: 0.25, 0.5, 0.72)", ratiosText) { v -> ratiosText = v })
                        }
                    }
                    "drawers" -> {
                        addView(Ui.field(ctx, "العدد", drawerCount.toString()) { v -> v.toIntOrNull()?.let { drawerCount = it.coerceIn(1, 20) } })
                        addView(Ui.field(ctx, "ارتفاع الوش (سم)", fmt(drawerHeight)) { v -> v.toDoubleOrNull()?.let { drawerHeight = it } })
                        addView(Ui.chips(ctx, "مكان الأدراج", listOf(
                            "bottom" to "تحت", "center" to "في النص", "top" to "فوق"
                        ), drawerPos) { p -> drawerPos = p })
                    }
                    "door" -> {
                        addView(Ui.chips(ctx, "عدد الضلف", listOf("1" to "ضلفة واحدة", "2" to "ضلفتين"), doorCount.toString()) { n ->
                            doorCount = n.toIntOrNull() ?: 1
                        })
                        addView(Ui.chips(ctx, "خامة الضلفة (عرض فقط)", listOf(
                            "wood" to "خشب", "glass" to "زجاج", "mirror" to "مراية"
                        ), d.doorMaterialOf(current.id)) { m -> push(); d.setDoorMaterial(current.id, m); redraw() })
                        addView(Ui.sub(ctx, "خامة الضلفة بتترسم وبس ومابتغيّرش أي قطعة."))
                    }
                    else -> addView(Ui.sub(ctx, "السكة بتترسم وبس ومابتطلّعش قطع."))
                }
                addView(Ui.button(ctx, "+ إضافة للمحتوى") { addContent(current.id) })
                val mine = d.contents.filter { it.openingId == current.id }
                if (mine.isNotEmpty()) {
                    addView(Ui.button(ctx, "مسح محتوى الفتحة", primary = false) {
                        push(); d.contents.removeAll { it.openingId == current.id }; redraw()
                    })
                    addView(Ui.sub(ctx, "المحتوى الحالي: " + mine.joinToString(" · ") { label(it) }))

                    // النموذج نقطة بداية: كل محتوى موجود بيتعدّل من هنا (عدد/ارتفاع/مكان/حذف)
                    d.contents.forEachIndexed { idx, c ->
                        if (c.openingId != current.id) return@forEachIndexed
                        addView(Ui.space(ctx, 6))
                        addView(Ui.label(ctx, label(c)))
                        when (c) {
                            is WardrobeDesigner.Content.Shelves -> {
                                addView(Ui.field(ctx, "عدد الرفوف", c.count.toString()) { v ->
                                    v.toIntOrNull()?.let { n ->
                                        push(); d.contents[idx] = c.copy(count = n.coerceIn(1, 30)); redraw()
                                    }
                                })
                                addView(Ui.field(ctx, "النسب من فوق (بفاصلة)", c.ratios.joinToString(", ")) { v ->
                                    val rs = v.split(",", " ").mapNotNull { it.trim().toDoubleOrNull() }
                                        .filter { it > 0.0 && it < 1.0 }
                                    push()
                                    d.contents[idx] = c.copy(
                                        mode = if (rs.isEmpty()) "equal" else "ratio",
                                        ratios = rs,
                                        count = if (rs.isEmpty()) c.count else rs.size
                                    )
                                    redraw()
                                })
                                addView(Ui.button(ctx, "مسح الرفوف", primary = false) {
                                    push(); d.contents.removeAt(idx); redraw()
                                })
                            }
                            is WardrobeDesigner.Content.Drawers -> {
                                addView(Ui.field(ctx, "عدد الأدراج", c.count.toString()) { v ->
                                    v.toIntOrNull()?.let { n ->
                                        push(); d.contents[idx] = c.copy(count = n.coerceIn(1, 20)); redraw()
                                    }
                                })
                                addView(Ui.field(ctx, "ارتفاع الوش (سم)", fmt(c.drawerHeight)) { v ->
                                    v.toDoubleOrNull()?.let { h2 ->
                                        push(); d.contents[idx] = c.copy(drawerHeight = h2); redraw()
                                    }
                                })
                                addView(Ui.chips(ctx, "مكان الأدراج", listOf(
                                    "top" to "فوق", "center" to "وسط", "bottom" to "تحت"
                                ), c.position) { pz ->
                                    push(); d.contents[idx] = c.copy(position = pz); redraw()
                                })
                                addView(Ui.button(ctx, "مسح الأدراج", primary = false) {
                                    push(); d.contents.removeAt(idx); redraw()
                                })
                            }
                            is WardrobeDesigner.Content.Doors -> {
                                addView(Ui.chips(ctx, "عدد الضلف", listOf("1" to "ضلفة", "2" to "ضلفتين"), c.count.toString()) { n ->
                                    push(); d.contents[idx] = c.copy(count = n.toIntOrNull() ?: 1); redraw()
                                })
                                addView(Ui.button(ctx, "مسح الضلف", primary = false) {
                                    push(); d.contents.removeAt(idx); redraw()
                                })
                            }
                            else -> {}
                        }
                    }
                }

                // ضلف النموذج (معلومة على النموذج) — عددها يتعدّل هنا
                if (d.doorCountOf(current.id) > 0) {
                    addView(Ui.space(ctx, 6))
                    addView(Ui.field(ctx, "عدد ضلف النموذج على الفتحة", d.doorCountOf(current.id).toString()) { v ->
                        v.toIntOrNull()?.let { n ->
                            push(); d.doorCounts[current.id] = n.coerceIn(0, 6); redraw()
                        }
                    })
                }

                // قواطع الفتحة: تحريك المسافة أو مسح القاطع
                val myDivs = d.dividers.withIndex().filter { it.value.openingId == current.id }
                if (myDivs.isNotEmpty()) {
                    addView(Ui.space(ctx, 6))
                    addView(Ui.label(ctx, "قواطع الفتحة"))
                    myDivs.forEach { (i, dv) ->
                        val from = when (dv.origin) {
                            "right" -> "اليمين"
                            "left" -> "الشمال"
                            "top" -> "فوق"
                            else -> "تحت"
                        }
                        val which = if (dv.vertical) "بعد القاطع الرأسي" else "بعد القاطع الأفقي"
                        addView(Ui.field(ctx, which + " من " + from + " (سم)", fmt(dv.offsetCm)) { v ->
                            v.toDoubleOrNull()?.let { off ->
                                push(); d.dividers[i] = dv.copy(offsetCm = off); redraw()
                            }
                        })
                        addView(Ui.button(ctx, "مسح القاطع", primary = false) {
                            push(); d.dividers.removeAt(i); redraw()
                        })
                    }
                }
            }
        })

        // ٥) ملخص القطع
        content.addView(Ui.card(ctx) {
            val ps = d.parts()
            addView(Ui.label(ctx, "ملخص القطع · " + ps.sumOf { it.qty } + " قطعة"))
            addView(Ui.tableRow(ctx, listOf("القطعة", "عرض", "ارتفاع", "عدد", "شريط"), floatArrayOf(2.2f, 1f, 1f, 0.7f, 0.9f), true))
            ps.forEach { p ->
                addView(Ui.tableRow(ctx, listOf(
                    p.name, fmt(p.width), fmt(p.height), p.qty.toString(), p.edge.ifBlank { "—" }
                ), floatArrayOf(2.2f, 1f, 1f, 0.7f, 0.9f), false))
            }
        })
    }

    private var pendingOffset = 10.0
    private var kind = "shelf"
    private var shelfMode = "ratio"
    private var ratiosText = "0.3, 0.6"
    private var count = 3
    private var drawerCount = 3
    private var drawerHeight = 18.0
    private var drawerPos = "bottom"
    private var doorCount = 2

    private fun redraw() {
        view?.designer = d
        view?.selected = sel
        view?.refresh()
        rerender()
    }

    private fun undo() {
        val s = undoStack.removeLastOrNull() ?: return
        d.width = s.w; d.height = s.h; d.depth = s.depth; d.thicknessCm = s.t
        d.hasBack = s.back; d.hasPlinth = s.plinth; d.plinthHeight = s.plinthH; d.sidesFull = s.sidesFull
        d.dividers.clear(); d.dividers.addAll(s.divs)
        d.contents.clear(); d.contents.addAll(s.conts)
        sel = s.sel
        redraw()
    }

    private fun addContent(openingId: String) {
        push()
        val id = "c" + System.currentTimeMillis().toString().takeLast(5)
        when (kind) {
            "shelf" -> {
                if (shelfMode == "equal") {
                    d.contents.add(WardrobeDesigner.Content.Shelves(id, openingId, mode = "equal", count = count))
                } else {
                    val fr = ratiosText.split(",", " ").mapNotNull { it.trim().toDoubleOrNull() }.filter { it > 0 && it < 1 }
                    if (fr.isEmpty()) return
                    d.contents.add(WardrobeDesigner.Content.Shelves(id, openingId, mode = "ratio", ratios = fr))
                }
            }
            "drawers" -> d.contents.add(
                WardrobeDesigner.Content.Drawers(
                    id, openingId, count = drawerCount, drawerHeight = drawerHeight, position = drawerPos
                )
            )
            "door" -> d.contents.add(WardrobeDesigner.Content.Doors(id, openingId, count = doorCount))
            else -> d.contents.add(WardrobeDesigner.Content.Rail(id, openingId, count = 1))
        }
        redraw()
    }

    private fun gallery() {
        val ctx = requireContext()
        val tpls = WardrobeDesigner.templates()
        val names = tpls.map { it.name }.toTypedArray()
        AlertDialog.Builder(ctx)
            .setTitle("معرض النماذج")
            .setItems(names) { _, i ->
                push()
                d.applyTemplate(tpls[i])
                sel = d.layout().openings.firstOrNull()?.id ?: "root"
                redraw()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun label(c: WardrobeDesigner.Content): String = when (c) {
        is WardrobeDesigner.Content.Shelves ->
            if (c.mode == "ratio") "رفوف " + c.ratios.size + " بنسب"
            else "رفوف " + c.count
        is WardrobeDesigner.Content.Drawers -> "أدراج " + c.count + "×" + fmt(c.drawerHeight)
        is WardrobeDesigner.Content.Doors -> "ضلف " + c.count
        is WardrobeDesigner.Content.Rail -> "سكة " + c.count
    }
}
