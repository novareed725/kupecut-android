package com.nova.kupecut.engine

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec

/**
 * محرك حساب الأجزاء للأنواع الخمسة في النسخة الأولى:
 * خزانة سفلية (ground) · أرضي ثابت (ground_fixed) · علوي ضلف (wall) ·
 * علوي ثابت (wall_fixed) · أدراج (drawers).
 *
 * كل رقم في المعادلات إما إعداد من شاشة «إعدادات التقطيع» أو ثابت مقاس
 * مسجّل في §٨ من وثيقة المواصفات (قايمة الثوابت تحت).
 * مفيش أي تقريب جوه الحساب — التقريب في العرض بس.
 */
class PartsEngine(private val s: AppSettings) {

    // ===== الإعدادات اللي بتدخل في المعادلات =====
    /** سمك اللوح العام (سمك الكونتر) — كل خصم «٢×» بيتحسب منه. */
    private val ct: Double get() = s.counterThickness
    private val t2: Double get() = 2.0 * s.counterThickness
    private val mw: Double get() = s.mirrorWidth

    /**
     * سمك الظهر: قيمة الموقع الافتراضية «default» = ظهر مفحور، وسمكه router_thickness (٠٫٦).
     * لو الوحدة خامة ظهرها basic/add_1/add_2 بيبقى counter_thickness — الحقل ده لسه مش موجود عندنا.
     */
    private val backThickness: Double? get() = s.routerThickness
    /** سمك المرايا الخلفية وقيعان الأدراج زي ما الـAPI بيرجّعه. */
    private val thinPanel: Double get() = s.routerThickness
    private val bd: Double get() = s.backDeduction
    private val sdd: Double get() = s.shelfDepthDeduction
    private val dwd: Double get() = s.doorWidthDeduction
    private val gdd: Double get() = s.groundDoorHeightDeduction
    private val udd: Double get() = s.upperDoorHeightDeduction
    private val hph: Double get() = s.handleProfileHeight
    private val drop: Double get() = s.chassisHandleDrop

    /** «قاعدة كاملة»: القاعدة بعرض الوحدة كامل والجنبين بيقصروا بسماكة اللوح. */
    private val baseFull: Boolean get() = s.assemblyMethod == AppSettings.ASSEMBLY_BASE_FULL

    /** خصم المقبض من ارتفاع ضلفة الأرضي: البيلت ان والمخفي بينزلوا القطاع، العادي لأ (§٦.٥). */
    private val lowerHandle: Double
        get() = if (s.handleType == AppSettings.HANDLE_REGULAR) 0.0 else hph

    /** خصم/زيادة المقبض في ضلفة العلوي (§٦.٥ و§٦.١٤). */
    private val upperHandle: Double
        get() = when (s.handleType) {
            AppSettings.HANDLE_BUILT_IN -> hph
            AppSettings.HANDLE_HIDDEN_DROP -> -drop
            else -> 0.0
        }

    /** سقف العلوي بيقصر بسقوط الضلفة في تركيبة «علوي شاسيه» (§٦.٥). */
    private val ceilingDrop: Double
        get() = if (s.handleType == AppSettings.HANDLE_HIDDEN_CHASSIS) drop else 0.0

    /**
     * القطع محسوبة بالسمك المحفوظ في الوحدة، مش بالإعداد اللحظي (§٨ بريف التقطيع).
     * الوحدة اللي معهاش سمك محفوظ بتحسب على الإعداد الحالي.
     */
    fun parts(u: UnitSpec): List<Part> {
        val saved = u.boardThicknessMm
        val engine = if (saved == null || Math.abs(saved / 10.0 - s.counterThickness) < 1e-9) this
        else PartsEngine(s.copy(counterThickness = saved / 10.0))
        return engine.rawParts(u).map { it.copy(name = PartLabels.label(u.type, it.name), type = u.type) }
    }

    private fun rawParts(u: UnitSpec): List<Part> = when (u.type) {
        UnitTypes.GROUND -> ground(u, fixed = false)
        UnitTypes.GROUND_FIXED -> ground(u, fixed = true)
        UnitTypes.SINK -> ground(u, fixed = false, sink = true)
        UnitTypes.SINK_FIXED -> ground(u, fixed = true, sink = true)
        UnitTypes.WALL -> wall(u, fixed = false)
        UnitTypes.WALL_FIXED -> wall(u, fixed = true)
        UnitTypes.DRAWERS -> drawers(u)
        else -> Extended.parts(u, s)
    }

    // ===== خزانة سفلية / أرضي ثابت / وحدة حوض / حوض ثابت =====
    /**
     * [sink] = نوع الحوض (§١٢): من غير ظهر ولا مراية خلفية، المرايا الأمامية ٣،
     * ومن غير مفحار (M) على القاعدة والجوانب. باقي القطع زي الأرضي بالحرف.
     */
    private fun ground(u: UnitSpec, fixed: Boolean, sink: Boolean = false): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()

        val baseW = if (baseFull) w else w - t2          // عرض القاعدة (قاعدة كاملة = العرض كامل)
        val inner = w - t2                               // المرايا والرفوف بين الجنبين دايمًا
        val sideH = if (baseFull) h - ct else h          // ارتفاع الجنب
        val doorH = h - lowerHandle - gdd                // ارتفاع ضلفة الأرضي

        val baseCode = if (sink) EdgeMeters.withoutChamfer(s.edgeMapGroundBase) else s.edgeMapGroundBase
        val sideCode = if (sink) EdgeMeters.withoutChamfer(s.edgeMapGroundSides) else s.edgeMapGroundSides

        out += Part("قاعدة", d, baseW, 1, baseCode)
        out += Part("مراية أمامية", mw, inner, if (sink) SINK_FRONT_MIRRORS else 1, s.edgeMapFrontMirror)
        // الحوض مفتوح من الخلف: مفيش مراية خلفية ولا ظهر خالص (§١٢.٣)
        if (!sink) out += Part("مراية خلفية", mw, inner, 1, s.edgeMapBackMirror, thinPanel)
        out += Part("جانب أيمن", d, sideH, 1, sideCode)
        out += Part("جانب أيسر", d, sideH, 1, sideCode)
        if (r > 0) out += Part("رف", d - sdd, inner, r, s.edgeMapShelf)
        if (!sink) out += Part("ظهر", w - bd, h - bd, 1, "", backThickness)

        if (fixed) {
            out += Part("مراية تركيب", mw, h - t2, 1, s.edgeMapInstallationMirror)
            // الجزء الثابت (ث + ٣٫٥ − مـ) في الأرضي الثابت والحوض الثابت — متحققة من الـAPI
            // مع mirror_width = ٠ و٦ و٨ و١٠ (§١٢.٤ في v2.8). الضلفة مش بتتأثر بعرض المراية.
            val fixedW = u.fixedPart + FIXED_PART_OFFSET - mw
            out += Part("الجزء الثابت", fixedW, h, 1, s.edgeMapFixedPart)
            // الحشوة = mw x (H - hph(e)) من غير خصم ارتفاع ضلفة الأرضي (جدول التحقق 8.7ب: 8x76.5)
            out += Part("حشوة", mw, h - lowerHandle, 2, s.edgeMapFiller)
        }

        if (n > 0) {
            val dw = if (fixed) fixedDoorWidth(w, u.fixedPart, n) else w / n - dwd
            out += Part("ضلفة", dw, doorH, n, s.edgeMapDoor)
        }
        return out
    }

    // ===== علوي ضلف / علوي ثابت =====
    private fun wall(u: UnitSpec, fixed: Boolean): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val r = u.shelfCount
        val out = mutableListOf<Part>()

        val inner = w - t2                                // العلوي بين الجنبين دايمًا (§٨.٣)
        val doorH = h - upperHandle - udd
        val doorName = if (u.doorType == AppSettings.DOOR_FLIP) "ضلفة قلاب" else "ضلفة"

        out += Part("قاعدة", d, inner, 1, s.edgeMapWallBase)
        out += Part("برنيطة", d - ceilingDrop, inner, 1, s.edgeMapWallBase)
        out += Part("جانب أيمن", d, h, 1, s.edgeMapWallSides)
        out += Part("جانب أيسر", d, h, 1, s.edgeMapWallSides)
        if (r > 0) out += Part("رف", d - sdd, inner, r, s.edgeMapShelf)
        out += Part("ظهر", w - bd, h - bd, 1, "", backThickness)

        if (fixed) {
            out += Part("مراية تركيب", mw, h - t2, 1, s.edgeMapInstallationMirror)
            out += Part("الجزء الثابت", u.fixedPart + FIXED_PART_OFFSET - mw, h, 1, s.edgeMapFixedPart)
            out += Part("حشوة", mw, doorH, 2, s.edgeMapFiller)
        }

        if (n > 0) {
            val dw = if (fixed) fixedDoorWidth(w, u.fixedPart, n) else w / n - dwd
            out += Part(doorName, dw, doorH, n, s.edgeMapDoor)
        }
        return out
    }

    // ===== أدراج =====
    private fun drawers(u: UnitSpec): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.drawerCount
        val dh = u.drawerHeight
        val out = mutableListOf<Part>()

        val baseW = if (baseFull) w else w - t2
        val inner = w - t2
        val sideH = if (baseFull) h - ct else h

        out += Part("قاعدة", d, baseW, 1, s.edgeMapGroundBase)
        out += Part("مراية أمامية", mw, inner, 1, s.edgeMapFrontMirror)
        out += Part("مراية خلفية", mw, inner, 1, s.edgeMapBackMirror, thinPanel)
        out += Part("جانب أيمن", d, sideH, 1, s.edgeMapGroundSides)
        out += Part("جانب أيسر", d, sideH, 1, s.edgeMapGroundSides)
        out += Part("ظهر", w - bd, h - bd, 1, "", backThickness)

        if (n > 0) {
            out += Part("عرض الدرج", dh, w - DRAWER_WIDTH_CT_FACTOR * ct - DRAWER_WIDTH_CLEARANCE, 2 * n, s.edgeMapDrawerWidth)
            out += Part("عمق الدرج", dh, d - DRAWER_DEPTH_CLEARANCE, 2 * n, s.edgeMapDrawerDepth)
            out += Part("قاع درج", w - t2 - DRAWER_BOTTOM_CLEARANCE - bd, d - DRAWER_DEPTH_CLEARANCE - bd, n, "", thinPanel)
            out += Part("وش الدرج", w - dwd, h / n - DRAWER_FACE_DEDUCTION - lowerHandle, n, s.edgeMapDoor)
        }
        return out
    }

    /**
     * عرض ضلفة الوحدة الثابتة (تصحيح ١): (W − الجزء الثابت − ٤) ÷ عدد الضلف − خصم عرض الضلفة.
     * الخصم بيتشال بعد القسمة مش قبلها.
     */
    private fun fixedDoorWidth(w: Double, fixedPart: Double, n: Int): Double =
        (w - fixedPart - FIXED_DOOR_INNER) / n - dwd

    companion object {
        /** تصحيح ١: الثابت ٤ في معادلة ضلفة الوحدة الثابتة. */
        const val FIXED_DOOR_INNER = 4.0
        /** §١٢: مرايا الوحدة الأمامية في الحوض ٣ قطع ثابتة في النوع. */
        const val SINK_FRONT_MIRRORS = 3

        /** §٨.٥: الثابت ٠٫٥ في ارتفاع وجه الدرج (مش خصم ارتفاع الضلفة). */
        const val DRAWER_FACE_DEDUCTION = 0.5

        /**
         * الثابت ٣٫٥ في عرض الجزء الثابت (البند ٨.٢ و٨.٤ و٨.٧ج).
         * ثابت في الكود مش handle_profile_height: تغيير القطاع لـ٥ مالوش أثر عليه.
         */
        const val FIXED_PART_OFFSET = 3.5
        /** §٨.٥: عرض الدرج = dh × (W − ٤×ct − ٢٫٦). */
        const val DRAWER_WIDTH_CT_FACTOR = 4.0
        const val DRAWER_WIDTH_CLEARANCE = 2.6
        /** §٨.٥: عمق الدرج = dh × (D − ٨). */
        const val DRAWER_DEPTH_CLEARANCE = 8.0
        /**
         * §٨.٥: قاع الدرج = (W − ٦٫٢ − bd) × (D − ٨ − bd).
         * الـ٦٫٢ فيها ٢×ct (٣٫٦ بالقيمة الافتراضية) + ٢٫٦، وجدول الحساسية في §٨
         * بيوري إن قاع الدرج بيتغير مع ct (٩١٫٨ ← ٩١٫٩ لما ct ١٫٨ ← ١٫٧٥)،
         * فالثابت اللي بيفضل رقم هو ٢٫٦.
         */
        const val DRAWER_BOTTOM_CLEARANCE = 2.6
    }
}
