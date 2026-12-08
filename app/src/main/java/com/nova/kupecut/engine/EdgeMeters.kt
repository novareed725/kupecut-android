package com.nova.kupecut.engine

import com.nova.kupecut.model.Part

/**
 * أمتار شريط الحافة (§١٠ من الوثيقة، متحققة على الموقع):
 * الأمتار = مجموع أطوال الأجناب المشرّطة + (الهدر لكل جنب مشرّط).
 * المفحار (M) عملية على نفس الشريط ومش بيضيف أمتار: I = IM · II = IIM · O = OM.
 * الهدر `edge_banding_waste_per_size` بيتضاف لكل جنب مشرّط، وبيدخل في الأمتار المعروضة.
 */
object EdgeMeters {

    /** سمك الشريط: القاعدة بتتقصر ٠٫٢ سم لما كودها O/OM/C/CM. */
    const val EDGE_THICKNESS_CM = 0.2

    /** الأجناب اللي بياخدها الكود على قطعة مقاسها w × h (الطول = الضلع الأكبر). */
    fun sidesOf(code: String, w: Double, h: Double): List<Double> = sidesOf("", "", code, w, h)

    /**
     * §٢٤.٢٢: الحروف بتيجي من جدول الاستثناءات (نوع، قطعة، كود) الأول وبعده جدول الكود.
     * فوق/تحت = العرض، يمين/شمال = الارتفاع.
     */
    fun sidesOf(type: String, part: String, code: String, w: Double, h: Double): List<Double> =
        when (EdgeRules.sides(type, part, code)) {
            "4" -> listOf(w, h, w, h)
            "3T" -> listOf(w, h, h)
            "2H" -> listOf(h, h)
            "H" -> listOf(h)
            "2W" -> listOf(w, w)
            "W" -> listOf(w)
            "2" -> listOf(w, h)
            else -> emptyList()
        }

    private fun legacySides(code: String, w: Double, h: Double): List<Double> {
        val long = h
        val short = w
        return when (code.trim().uppercase().replace(Regex("-.*$"), "")) {
            "I", "IM" -> listOf(long)                      // شريط طول (مفحار عكس = نفس الأمتار)
            "II", "IIM" -> listOf(long, long)              // شريط 2 طول
            "O", "OM", "-" -> listOf(long, short, long, short)  // داير
            "U", "UM" -> listOf(long, long, short)         // 2 طول + عرض
            "C", "CM" -> listOf(long, short, short)        // طول + 2 عرض
            "L", "LM", "LS", "LSM" -> listOf(long, short)  // طول + عرض
            "\\" -> listOf(short)                          // شريط عرض
            "\\\\" -> listOf(short, short)                 // شريط 2 عرض
            else -> emptyList()                            // LL · DR · فاضي = مفيش شريط
        }
    }

    /** كود الشريط من غير حرف المفحار (M) — الحوض بيسقطه من القاعدة والجوانب (§١٢.٤). */
    fun withoutChamfer(code: String): String = code.replace("M", "")

    /** عدد الأجناب المشرّطة في قطعة واحدة. */
    fun sidesCount(code: String): Int = sidesOf(code, 10.0, 20.0).size

    /** الأكواد اللي الموقع بيقصّر بيها القاعدة ٠٫٢ سم (سمك الشريط) قبل حساب الشريط — §١٠.١. */
    val SHORTEN_BASE_CODES = setOf("O", "OM", "C", "CM")

    /** مقاس القطعة بعد قص ٢ مم للقاعدة لو كودها O/OM/C/CM، وباقي الأكواد زي ما هي. */
    fun partDims(part: Part): Pair<Double, Double> {
        var w = part.width
        var h = part.height
        val code = part.edge.trim().uppercase()
        if (part.name == "قاعدة" && code in SHORTEN_BASE_CODES) {
            if (w >= h) w -= EDGE_THICKNESS_CM else h -= EDGE_THICKNESS_CM
        }
        return w to h
    }

    /** أمتار الشريط لقطعة واحدة (بالكمية) — من غير أي تقريب. */
    fun meters(part: Part, wasteCm: Double): Double {
        val (w, h) = partDims(part)
        val sides = sidesOf(part.type, part.name, part.edge, w, h)
        if (sides.isEmpty()) return 0.0
        val lengthCm = sides.sum()
        return part.qty * ((lengthCm + sides.size * wasteCm) / 100.0)
    }

    /** أمتار الشريط لكل كود على حدة. */
    fun byCode(parts: List<Part>, wasteCm: Double): Map<String, Double> {
        val out = mutableMapOf<String, Double>()
        parts.forEach { p ->
            val code = p.edge.trim()
            if (code.isEmpty()) return@forEach
            val m = meters(p, wasteCm)
            if (m > 0.0) out[code] = (out[code] ?: 0.0) + m
        }
        return out
    }

    /** إجمالي أمتار الشريط لكل الأجزاء. */
    fun total(parts: List<Part>, wasteCm: Double): Double = parts.sumOf { maxOf(0.0, meters(it, wasteCm)) }

    /** عدد الأجناب المشرّطة في القايمة كلها. */
    fun totalSides(parts: List<Part>): Int =
        parts.sumOf { p -> p.qty * sidesCount(p.edge) }

    /** شرح عربي قصير للكود — بيتعرض في عمود شريط الحافة. */
    fun describe(code: String): String = when (code.trim().uppercase()) {
        "I" -> "طول"
        "IM" -> "طول + مفحار عكس"
        "II" -> "2 طول"
        "IIM" -> "2 طول + مفحار"
        "O" -> "داير"
        "OM" -> "داير + مفحار"
        "U" -> "2 طول + عرض"
        "UM" -> "2 طول + عرض + مفحار"
        "C" -> "طول + 2 عرض"
        "CM" -> "طول + 2 عرض + مفحار"
        "L" -> "طول + عرض"
        "LM" -> "طول + عرض + مفحار"
        "LS" -> "طول + عرض"
        "LSM" -> "طول + عرض + مفحار"
        "\\" -> "عرض"
        "\\\\" -> "2 عرض"
        "\\M" -> "عرض + مفحار"
        "\\\\M" -> "2 عرض + مفحار"
        "-" -> "داير (من غير قص)"
        "LL" -> "مفيش شريط"
        "DR" -> "طول + مفحار درج"
        else -> if (code.isBlank()) "مفيش شريط" else code
    }
}
