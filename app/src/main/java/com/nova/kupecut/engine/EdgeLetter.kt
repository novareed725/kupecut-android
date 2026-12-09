package com.nova.kupecut.engine

import com.nova.kupecut.model.Part

/**
 * الشريط بحرف واحد بدل الكلام (طلب إبراهيم ٩ ديسمبر ٢٠٢٦):
 * O = أربع حواف · U = تلات حواف · F = حافتين · I = حافة واحدة · — = مفيش شريط.
 *
 * الحساب نفسه مابيتغيّرش: الحرف بيتحدد من عدد الأجناب اللي المحرك بيحسبها فعلًا
 * للقطعة (نفس دالة أمتار الشريط)، فالحرف عرض للرقم اللي موجود، مش رقم جديد.
 */
object EdgeLetter {

    const val FOUR = "O"
    const val THREE = "U"
    const val TWO = "F"
    const val ONE = "I"
    const val NONE = "—"

    /** القايمة اللي بتظهر للمستخدم في الإعدادات وفي القطع. */
    val options: List<Pair<String, String>> = listOf(
        FOUR to "O — أربع حواف",
        THREE to "U — تلات حواف",
        TWO to "F — حافتين",
        ONE to "I — حافة واحدة",
        NONE to "— — مفيش شريط"
    )

    /** سطر الشرح اللي تحت قسم الشريط في الإعدادات. */
    const val RULE = "O = الشريط على الأربع حواف · U = تلات حواف (الضهر اللي على الحيطة من غير شريط) · " +
        "F = حافتين · I = حافة واحدة (زي القاعدة) · — = مفيش شريط."

    /** الحرف من عدد الأجناب. */
    fun of(sides: Int): String = when (sides) {
        4 -> FOUR
        3 -> THREE
        2 -> TWO
        1 -> ONE
        else -> NONE
    }

    /** حرف القطعة من المحرك نفسه — نفس مدخلات حساب الأمتار. */
    fun ofPart(part: Part): String =
        of(EdgeMeters.sidesOf(part.type, part.name, part.edge, part.width, part.height).size)

    /** حرف كود الشريط المخزّن في الإعدادات. */
    fun ofCode(code: String): String = of(EdgeMeters.sidesOf("", "", code, 10.0, 20.0).size)

    /** الكود اللي بيتخزن لما المستخدم يختار حرف. */
    fun codeFor(letter: String): String = when (letter.trim().uppercase()) {
        FOUR -> "O"
        THREE -> "U"
        TWO -> "II"
        ONE -> "I"
        else -> "-"
    }

    /** وصف قصير للحرف: بيتكتب جنبه في الجداول. */
    fun label(letter: String): String = when (letter) {
        FOUR -> "أربع حواف"
        THREE -> "تلات حواف"
        TWO -> "حافتين"
        ONE -> "حافة واحدة"
        else -> "مفيش"
    }
}
