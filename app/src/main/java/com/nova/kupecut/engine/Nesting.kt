package com.nova.kupecut.engine

import kotlin.random.Random

/**
 * محرك توزيع القطع على الألواح (بريف قسم التقطيع).
 *
 * القيود الأساسية:
 *  - قص مستقيم كامل: كل قص بيمشي في خط واحد من أول المساحة لآخرها (guillotine).
 *  - الحساب كله بالمليمتر (أعداد صحيحة). التقريب في العرض بس.
 *  - السلاح (kerf) بيتخصم من المتبقي عند كل قص، فالمسافة بين أي قطعتين = سماكة السلاح.
 *  - كل نوع لوح بيتقطع لوحده (المحرك بياخد نوع واحد في المرة).
 *  - الأولوية: أقل عدد ألواح ← أقل هالك ← أقل عدد قصات.
 */
object Nesting {

    /** قطعة مطلوبة للتوزيع (بتتجمّع بالكمية). */
    data class Piece(
        val id: String,
        val label: String,
        val unitNo: Int,
        val wMm: Int,
        val hMm: Int,
        val qty: Int,
        val edge: String = "",
        /** قفل العرق: القطعة مش بتتدور. */
        val grainLocked: Boolean = false,
        val thicknessCm: Double? = null
    )

    /** نوع اللوح بمقاسه وإعدادات القص. */
    data class Board(
        val typeId: String,
        val wMm: Int,
        val hMm: Int,
        val kerfMm: Int = 4,
        val trimMm: Int = 0,
        val minRemnantMm: Int = 150
    )

    data class Placement(
        val pieceId: String,
        val label: String,
        val unitNo: Int,
        val x: Int,
        val y: Int,
        val w: Int,
        val h: Int,
        val rotated: Boolean,
        val edge: String,
        val qtyIndex: Int
    )

    /** قص واحد: رأسي (بيقطع العرض) أو أفقي (بيقطع الارتفاع). */
    data class Cut(
        val index: Int,
        val vertical: Boolean,
        val atMm: Int,
        val fromMm: Int,
        val toMm: Int,
        val produces: String
    )

    data class Rect(val x: Int, val y: Int, val w: Int, val h: Int)

    data class Sheet(
        val index: Int,
        val placements: List<Placement>,
        val cuts: List<Cut>,
        val remnants: List<Rect>,
        val wasteMm2: Long,
        val boardW: Int,
        val boardH: Int
    )

    data class Unplaced(val label: String, val unitNo: Int, val w: Int, val h: Int, val reason: String)

    data class Result(
        val typeId: String,
        val sheets: List<Sheet>,
        val unplaced: List<Unplaced>,
        val pieceCount: Int,
        val boardW: Int,
        val boardH: Int,
        /** عدد الترتيبات اللي اتجرّبت في حلقة التحسين. */
        val attempts: Int = 0,
        /** الوقت اللي أخده التحسين بالميلي ثانية. */
        val elapsedMs: Long = 0
    ) {
        val sheetCount: Int get() = sheets.size
        val boardAreaMm2: Long get() = sheets.size.toLong() * boardW * boardH
        val piecesAreaMm2: Long get() = sheets.sumOf { s -> s.placements.sumOf { it.w.toLong() * it.h } }
        val wasteMm2: Long get() = (boardAreaMm2 - piecesAreaMm2).coerceAtLeast(0)
        val wastePct: Double get() = if (boardAreaMm2 == 0L) 0.0 else wasteMm2 * 100.0 / boardAreaMm2
        val cutCount: Int get() = sheets.sumOf { it.cuts.size }
        val cutMeters: Double get() =
            sheets.sumOf { s -> s.cuts.sumOf { (it.toMm - it.fromMm).toDouble() } } / 1000.0
        val ok: Boolean get() = unplaced.isEmpty()
    }

    private class Node(val x: Int, val y: Int, val w: Int, val h: Int) {
        var placement: Placement? = null
        var vertical: Boolean = false
        var cutAt: Int = 0
        var a: Node? = null
        var b: Node? = null
        val isSplit: Boolean get() = a != null && b != null
    }

    private class Item(val piece: Piece, val qtyIndex: Int, val w: Int, val h: Int)

    private class SheetState(val board: Board) {
        val root = Node(
            board.trimMm, board.trimMm,
            (board.wMm - 2 * board.trimMm).coerceAtLeast(0),
            (board.hMm - 2 * board.trimMm).coerceAtLeast(0)
        )
        val leaves = mutableListOf<Node>().also { it.add(root) }
        val placements = mutableListOf<Placement>()
    }

    private class PackResult(val sheets: List<SheetState>, val unplaced: List<Unplaced>) {
        val sheetCount: Int get() = sheets.size
        val waste: Long get() = sheets.sumOf { s ->
            val used = s.placements.sumOf { it.w.toLong() * it.h }
            s.board.wMm.toLong() * s.board.hMm - used
        }
        val cuts: Int get() = sheets.sumOf { countCuts(it.root) }
    }

    /**
     * توزيع قطع نوع لوح واحد.
     * @param budgetMs مدة التحسين بالميلي ثانية. صفر = محاولة واحدة بالترتيب الحتمي.
     */
    fun nest(
        pieces: List<Piece>,
        board: Board,
        budgetMs: Long = 2500L,
        seed: Long = 20261208L,
        /** السماح بدوران القطعة ٩٠° — مفتاح في شاشة التقطيع، والافتراضي زي الأول (مسموح). */
        allowRotate: Boolean = true
    ): Result {
        val items = mutableListOf<Item>()
        for (p in pieces) {
            if (p.qty <= 0) continue
            for (i in 0 until p.qty) items.add(Item(p, i, p.wMm, p.hMm))
        }
        if (items.isEmpty()) return Result(board.typeId, emptyList(), emptyList(), 0, board.wMm, board.hMm)

        val neverFits = items.filter { !fits(it, board, allowRotate) }
            .map { Unplaced(it.piece.label, it.piece.unitNo, it.w, it.h, "أكبر من اللوح") }
        val candidates = items.filter { fits(it, board, allowRotate) }
        if (candidates.isEmpty()) {
            return Result(board.typeId, emptyList(), neverFits, 0, board.wMm, board.hMm)
        }

        val started = System.currentTimeMillis()
        val base = orderDeterministic(candidates)
        var best = pack(base, board, allowRotate)
        val deadline = started + budgetMs.coerceAtLeast(0)
        val rnd = Random(seed)
        var attempt = 1
        // أقل عدد ألواح ممكن نظريًا: مساحة القطع ÷ مساحة اللوح — لو وصلناه مفيش فايدة من محاولات زيادة
        val usableArea = (board.wMm - 2 * board.trimMm).toLong() * (board.hMm - 2 * board.trimMm)
        val piecesArea = candidates.sumOf { it.w.toLong() * it.h }
        val floor = if (usableArea <= 0L) 1 else ((piecesArea + usableArea - 1) / usableArea).toInt().coerceAtLeast(1)
        while (System.currentTimeMillis() < deadline && attempt < MAX_ATTEMPTS) {
            if (best.sheetCount <= floor && best.unplaced.isEmpty()) break
            attempt++
            val candidate = pack(perturb(base, rnd), board, allowRotate)
            if (better(candidate, best)) best = candidate
        }

        val sheets = best.sheets.mapIndexed { i, st -> toSheet(i + 1, st, board) }
        return Result(
            board.typeId, sheets, neverFits + best.unplaced, items.size, board.wMm, board.hMm,
            attempt, System.currentTimeMillis() - started
        )
    }

    /** أقصى عدد ترتيبات في الحلقة — سقف أمان للأجهزة البطيئة. */
    private const val MAX_ATTEMPTS = 400

    private fun fits(it: Item, b: Board, allowRotate: Boolean): Boolean {
        val w = b.wMm - 2 * b.trimMm
        val h = b.hMm - 2 * b.trimMm
        if (it.w <= w && it.h <= h) return true
        if (!allowRotate) return false
        return !it.piece.grainLocked && it.h <= w && it.w <= h
    }

    /** الترتيب الحتمي: أطول ضلع تنازلي، وبعده المساحة. */
    private fun orderDeterministic(items: List<Item>): List<Item> =
        items.sortedWith(
            compareByDescending<Item> { maxOf(it.w, it.h) }
                .thenByDescending { it.w.toLong() * it.h }
                .thenByDescending { minOf(it.w, it.h) }
                .thenBy { it.piece.id }
                .thenBy { it.qtyIndex }
        )

    /** ترتيب قريب من الأساسي بتبديلات صغيرة — بيدور على ترتيب بألواح أقل. */
    private fun perturb(base: List<Item>, rnd: Random): List<Item> {
        if (base.size < 2) return base
        val out = base.toMutableList()
        val swaps = 1 + rnd.nextInt(6)
        repeat(swaps) {
            val i = rnd.nextInt(out.size)
            val j = (i + rnd.nextInt(9) - 4).coerceIn(0, out.size - 1)
            if (i != j) {
                val t = out[i]; out[i] = out[j]; out[j] = t
            }
        }
        return out
    }

    private fun better(a: PackResult, b: PackResult): Boolean {
        if (a.sheetCount != b.sheetCount) return a.sheetCount < b.sheetCount
        if (a.waste != b.waste) return a.waste < b.waste
        return a.cuts < b.cuts
    }

    private fun countCuts(n: Node): Int =
        if (!n.isSplit) 0 else 1 + countCuts(n.a!!) + countCuts(n.b!!)

    private fun pack(order: List<Item>, board: Board, allowRotate: Boolean): PackResult {
        val sheets = mutableListOf<SheetState>()
        val unplaced = mutableListOf<Unplaced>()
        for (item in order) {
            var bestSheet: SheetState? = null
            var bestLeaf: Node? = null
            var bestScore = Long.MAX_VALUE
            var bestRotated = false
            for (st in sheets) {
                for (leaf in st.leaves) {
                    for (rotated in orientations(item, allowRotate)) {
                        val pw = if (rotated) item.h else item.w
                        val ph = if (rotated) item.w else item.h
                        if (pw > leaf.w || ph > leaf.h) continue
                        val restW = leaf.w - pw
                        val restH = leaf.h - ph
                        // أفضل ملاءمة لأقصر ضلع متبقي، وبعدها أقل مساحة ضايعة
                        val score = minOf(restW, restH).toLong() * 1_000_000L + maxOf(restW, restH).toLong()
                        if (score < bestScore) {
                            bestScore = score
                            bestSheet = st
                            bestLeaf = leaf
                            bestRotated = rotated
                        }
                    }
                }
            }
            if (bestSheet != null && bestLeaf != null) {
                place(bestSheet, bestLeaf, item, bestRotated, board)
                continue
            }
            if (!fits(item, board, allowRotate)) {
                unplaced.add(Unplaced(item.piece.label, item.piece.unitNo, item.w, item.h, "أكبر من اللوح"))
                continue
            }
            val st = SheetState(board)
            val leaf = st.root
            val rotated = when {
                item.w <= leaf.w && item.h <= leaf.h -> false
                allowRotate && !item.piece.grainLocked && item.h <= leaf.w && item.w <= leaf.h -> true
                else -> {
                    unplaced.add(Unplaced(item.piece.label, item.piece.unitNo, item.w, item.h, "أكبر من اللوح"))
                    continue
                }
            }
            sheets.add(st)
            place(st, leaf, item, rotated, board)
        }
        return PackResult(sheets, unplaced)
    }

    private fun orientations(item: Item, allowRotate: Boolean): List<Boolean> =
        if (!allowRotate || item.piece.grainLocked || item.w == item.h) listOf(false) else listOf(false, true)

    /**
     * وضع قطعة في مساحة حرة: القطعة بتاخد الركن، والباقي بيتقسم بقص كامل الطول.
     * بنجرب تقسيم رأسي-أول وتقسيم أفقي-أول ونحتفظ باللي بيسيب أكبر مساحة قابلة للاستخدام.
     */
    private fun place(st: SheetState, leaf: Node, item: Item, rotated: Boolean, board: Board) {
        val pw = if (rotated) item.h else item.w
        val ph = if (rotated) item.w else item.h
        val p = Placement(
            pieceId = item.piece.id,
            label = item.piece.label,
            unitNo = item.piece.unitNo,
            x = leaf.x, y = leaf.y, w = pw, h = ph,
            rotated = rotated, edge = item.piece.edge, qtyIndex = item.qtyIndex
        )
        st.placements.add(p)
        st.leaves.remove(leaf)

        val k = board.kerfMm
        val restW = leaf.w - pw
        val restH = leaf.h - ph
        val rightW = restW - k
        val bottomH = restH - k
        val hasRight = rightW > 0
        val hasBottom = bottomH > 0

        val pieceNode = Node(leaf.x, leaf.y, pw, ph).apply { placement = p }

        if (!hasRight && !hasBottom) {
            leaf.a = pieceNode
            leaf.b = null
            leaf.vertical = false
            leaf.cutAt = 0
            return
        }
        if (!hasBottom) {
            // الباقي على اليمين بس: قص رأسي واحد
            val right = Node(leaf.x + pw + k, leaf.y, rightW, leaf.h)
            leaf.vertical = true
            leaf.cutAt = leaf.x + pw
            leaf.a = pieceNode
            leaf.b = right
            st.leaves.add(right)
            return
        }
        if (!hasRight) {
            // الباقي تحت بس: قص أفقي واحد
            val below = Node(leaf.x, leaf.y + ph + k, leaf.w, bottomH)
            leaf.vertical = false
            leaf.cutAt = leaf.y + ph
            leaf.a = pieceNode
            leaf.b = below
            st.leaves.add(below)
            return
        }

        // الباقي في الاتجاهين: التقسيم رأسي أول (يمين كامل الارتفاع + تحت بعرض القطعة)
        // أو أفقي أول (تحت كامل العرض + يمين بارتفاع القطعة).
        val vRight = Rect(leaf.x + pw + k, leaf.y, rightW, leaf.h)
        val vBottom = Rect(leaf.x, leaf.y + ph + k, pw, bottomH)
        val hRight = Rect(leaf.x + pw + k, leaf.y, rightW, ph)
        val hBottom = Rect(leaf.x, leaf.y + ph + k, leaf.w, bottomH)
        if (scoreRects(vRight, vBottom) >= scoreRects(hRight, hBottom)) {
            val right = Node(vRight.x, vRight.y, vRight.w, vRight.h)
            val below = Node(vBottom.x, vBottom.y, vBottom.w, vBottom.h)
            val leftPart = Node(leaf.x, leaf.y, pw, leaf.h).apply {
                vertical = false
                cutAt = leaf.y + ph
                a = pieceNode
                b = below
            }
            leaf.vertical = true
            leaf.cutAt = leaf.x + pw
            leaf.a = leftPart
            leaf.b = right
            st.leaves.add(right)
            st.leaves.add(below)
        } else {
            val right = Node(hRight.x, hRight.y, hRight.w, hRight.h)
            val below = Node(hBottom.x, hBottom.y, hBottom.w, hBottom.h)
            val topPart = Node(leaf.x, leaf.y, leaf.w, ph).apply {
                vertical = true
                cutAt = leaf.x + pw
                a = pieceNode
                b = right
            }
            leaf.vertical = false
            leaf.cutAt = leaf.y + ph
            leaf.a = topPart
            leaf.b = below
            st.leaves.add(right)
            st.leaves.add(below)
        }
    }

    /** تقييم تقسيم: بيفضّل إن أكبر مساحة متبقية تفضل قابلة للاستخدام (ضلعها الأقصر أكبر). */
    private fun scoreRects(r1: Rect, r2: Rect): Long {
        val s1 = minOf(r1.w, r1.h).toLong() * 1_000_000L + r1.w.toLong() * r1.h
        val s2 = minOf(r2.w, r2.h).toLong() * 1_000_000L + r2.w.toLong() * r2.h
        return maxOf(s1, s2)
    }

    private fun toSheet(index: Int, st: SheetState, board: Board): Sheet {
        val cuts = mutableListOf<Cut>()
        collectCuts(st.root, cuts)
        val remnants = st.leaves
            .filter { it.w >= board.minRemnantMm && it.h >= board.minRemnantMm }
            .map { Rect(it.x, it.y, it.w, it.h) }
        val used = st.placements.sumOf { it.w.toLong() * it.h }
        val area = board.wMm.toLong() * board.hMm
        return Sheet(
            index,
            st.placements.sortedWith(compareBy({ it.y }, { it.x })),
            cuts,
            remnants,
            (area - used).coerceAtLeast(0),
            board.wMm,
            board.hMm
        )
    }

    private fun collectCuts(n: Node, out: MutableList<Cut>) {
        if (!n.isSplit) return
        val a = n.a!!
        val b = n.b!!
        out.add(
            Cut(
                index = out.size + 1,
                vertical = n.vertical,
                atMm = n.cutAt,
                fromMm = if (n.vertical) n.y else n.x,
                toMm = if (n.vertical) n.y + n.h else n.x + n.w,
                produces = firstPieceLabel(b) ?: firstPieceLabel(a) ?: "مساحة حرة"
            )
        )
        collectCuts(a, out)
        collectCuts(b, out)
    }

    private fun firstPieceLabel(n: Node): String? {
        n.placement?.let { return it.label }
        n.a?.let { l -> firstPieceLabel(l)?.let { return it } }
        n.b?.let { l -> firstPieceLabel(l)?.let { return it } }
        return null
    }
}
