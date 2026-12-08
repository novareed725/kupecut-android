package com.nova.kupecut.engine

import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec

/**
 * عائلة الأركان (§٢٠): ركنة L أرضي · ركنة L علوي · وثلاث ركنات دريسينج.
 * كل صف مأخوذ حرفيًا من جداول §٢٠، والتصحيحات من §٢١.١ مطبّقة
 * (ضلفة الركنة التانية في الدريسنج بتاخد العمق الأول D مش D2).
 */
object CornerFamily {

    /** قاعدة/سقف الركنة: (W − ١٫٨) × (W2 − ١٫٨). */
    /** ظهر الركنة التاني: W2 − ٣٫٤ في الأرضي و−٣٫٢ في الدريسنج، و−٧٫٤ في العلوي. */
    private const val BACK2_GROUND = 3.4
    private const val BACK2_DRESSING = 3.2
    private const val BACK2_WALL = 7.4
    /** عرض المرايا: ٨ في المطبخ و١٠ في الدريسنج. */
    private const val KITCHEN_MIRROR = 8.0
    private const val DRESSING_MIRROR = 10.0

    fun parts(u: UnitSpec, c: ExtendedCtx): List<Part> = when (u.type) {
        "corner_l_ground" -> cornerGround(u, c)
        "corner_l_wall" -> cornerWall(u, c)
        "dressing_corner_l_shelves" -> dressingCornerL(u, c)
        "dressing_corner_straight_shelves" -> dressingCornerStraight(u, c)
        "dressing_corner_l_side_shelves" -> dressingCornerSide(u, c)
        else -> emptyList()
    }

    /** ركنة L أرضي (§٢٠.١). */
    private fun cornerGround(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val w2 = u.width2
        val d2 = u.depth2
        val sc = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d2, h, 1, "OM")
        out += c.p("ظهر ١", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ظهر ٢", w2 - c.rr - 0.5 * c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("مراية خلفية", c.mw, h - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("مراية خلفية عارضة ١", c.mw, w - c.ct, 1, c.backMirrorCode)
        out += c.p("مراية خلفية عارضة ٢", c.mw, w2 - c.ct, 1, c.backMirrorCode)
        out += c.p("مراية أمامية ١", c.mw, w - c.ct - c.rr, 1, c.frontMirrorCode)
        out += c.p("مراية أمامية ٢", c.mw, w2 - c.ct - d2, 1, c.frontMirrorCode)
        out += c.p("ضلفة ركنة ١", w - d - 2.3, h - 4 - c.dLow - c.dGdd, 1, "O")
        out += c.p("ضلفة ركنة ٢", w2 - d2 - 1, h - 4 - c.dLow - c.dGdd, 1, "O")
        if (sc > 0) out += c.p("رف", w - c.ct - c.rr, w2 - c.ct - c.rr, sc, "I")
        return out
    }

    /** ركنة L علوي (§٢٠.٢). */
    private fun cornerWall(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val w2 = u.width2
        val d2 = u.depth2
        val sc = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("سقف", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("جانب ١", d, h, 1, "OM")
        out += c.p("جانب ٢", d2, h, 1, "OM")
        out += c.p("ظهر ١", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ظهر ٢", w2 - BACK2_WALL, h - c.bd, 1, "", c.thin)
        out += c.p("مراية تركيب", c.mw, h - c.t2, 1, "IIM")
        out += c.p("ضلفة ١", w - d - 2.3, h - c.lowerHandle - c.udd, 1, "O")
        out += c.p("ضلفة ٢", w2 - d2 - 1.2, h - c.lowerHandle - c.udd, 1, "O")
        if (sc > 0) out += c.p("رف", w - c.ct - c.rr, w2 - c.ct - c.rr, sc, "I")
        return out
    }

    /** ركنة دريسنج L أرفف (§٢٠.٣) — الضلفة التانية بتاخد D الأول مش D2 (§٢١.١). */
    private fun dressingCornerL(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val w2 = u.width2
        val d2 = u.depth2
        val sc = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("سقف", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d2, h, 1, "OM")
        out += c.p("ظهر ١", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ظهر ٢", w2 - BACK2_DRESSING, h - c.bd, 1, "", c.thin)
        out += c.p("مراية خلفية ١", DRESSING_MIRROR, h - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("مراية خلفية ٢", DRESSING_MIRROR, h - c.t2, 2, c.backMirrorCode, c.thin)
        out += c.p("ضلفة ١", w - d - 1, h - c.gdd, 1, "O")
        out += c.p("ضلفة ٢", w2 - d - 2.6, h - c.gdd, 1, "O")
        if (sc > 0) out += c.p("رف", w - c.ct - c.rr, w2 - c.ct - c.rr, sc, "رف ركنة شكل L")
        return out
    }

    /** ركنة دريسنج أرفف عدلة (§٢٠.٤): رف لكل ضلع، والتاني بعدد shelf_count_2. */
    private fun dressingCornerStraight(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val w2 = u.width2
        val d2 = u.depth2
        val sc = u.shelfCount
        val s2 = u.shelfCount2
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("سقف", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d2, h, 1, "OM")
        out += c.p("ظهر ١", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ظهر ٢", w2 - BACK2_DRESSING, h - c.bd, 1, "", c.thin)
        out += c.p("مراية خلفية ١", DRESSING_MIRROR, h - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("مراية خلفية ٢", DRESSING_MIRROR, h - c.t2, 2, c.backMirrorCode, c.thin)
        out += c.p("ضلفة ١", w - d - 1, h - c.gdd, 1, "O")
        out += c.p("ضلفة ٢", w2 - d2 - 2.6, h - c.gdd, 1, "O")
        // §٢٤.٢١: صفّين رفوف دايمًا — عدد الصف التاني بيتبع shelf_count لو مش متحدد.
        if (sc > 0) out += c.p("رف ١", d - c.sdd, w - c.ct - c.rr, sc, "I")
        val sc2 = if (s2 > 0) s2 else sc
        if (sc2 > 0) out += c.p("رف ٢", d2 - c.sdd, w2 - c.ct - c.rr, sc2, "I")
        return out
    }

    /** ركنة دريسنج رفوف جانبية (§٢٠.٥). */
    private fun dressingCornerSide(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val w2 = u.width2
        val d2 = u.depth2
        val sc = u.shelfCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("سقف", w - c.ct, w2 - c.ct, 1, "قاعدة/برنيطة ركنة")
        out += c.p("جانب أيمن", d, h, 1, "OM")
        out += c.p("جانب أيسر", d2, h, 1, "OM")
        out += c.p("جانب داخلي", d2, h - c.t2, 1, "I")
        out += c.p("ظهر ١", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("ظهر ٢", w2 - BACK2_DRESSING, h - c.bd, 1, "", c.thin)
        out += c.p("مراية خلفية ١", DRESSING_MIRROR, h - c.t2, 1, c.backMirrorCode, c.thin)
        out += c.p("مراية خلفية ٢", DRESSING_MIRROR, h - c.t2, 2, c.backMirrorCode, c.thin)
        out += c.p("ضلفة ١", w - d - 1, h - c.gdd, 1, "O")
        out += c.p("ضلفة ٢", w2 - d2 - 2.6, h - c.gdd, 1, "O")
        out += c.p("رف", d - c.sdd, w - c.ct - c.rr, 1, "I")
        if (sc > 0) out += c.p("رف صغير", d2, w2 - d2 - c.ct, sc, "I")
        return out
    }
}
