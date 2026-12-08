package com.nova.kupecut.engine

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.model.UnitSpec

/**
 * بيسمّي المقاس الناقص في الوحدة اللي بيسبّب تحذيرات القطع.
 *
 * الطريقة: بنعدّ تحذيرات القطع زي ما هي، وبعدين بنجرّب كل مقاس لوحده بمقاس منطقي
 * ونشوف التحذيرات بتقل ولا لأ. المقاس اللي تحذيراته بتقل هو السبب.
 * عرض بس: مش بيغيّر أي رقم ومش بيمنع حفظ ولا تصدير.
 */
object UnitShortDims {

    /** مقاس منطقي بنجرّب بيه — مش رقم بيتحسب، ده للمقارنة بس. */
    private const val SANE = 60.0

    fun of(unit: UnitSpec, settings: AppSettings): List<String> {
        val base = warnCount(unit, settings)
        if (base == 0) return emptyList()
        val out = mutableListOf<String>()
        if (unit.width < SANE && warnCount(unit.copy(width = SANE), settings) < base) out += "العرض"
        if (unit.height < SANE && warnCount(unit.copy(height = SANE), settings) < base) out += "الارتفاع"
        if (unit.depth < SANE && warnCount(unit.copy(depth = SANE), settings) < base) out += "العمق"
        if (out.isEmpty()) out += "المقاسات"
        return out
    }

    /** نص الشارة: «العمق ناقص» أو «العرض والعمق ناقص». */
    fun chip(dims: List<String>): String = when {
        dims.isEmpty() -> "مقاس ناقص"
        dims.size == 1 -> dims[0] + " ناقص"
        else -> dims.dropLast(1).joinToString(" و") + " و" + dims.last() + " ناقص"
    }

    private fun warnCount(u: UnitSpec, settings: AppSettings): Int {
        val parts = PartsEngine(settings).parts(u)
        return PartWarnings.byIndex(u, parts, settings.chassisHandleDrop).size
    }
}
