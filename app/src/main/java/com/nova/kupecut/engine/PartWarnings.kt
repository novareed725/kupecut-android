package com.nova.kupecut.engine

import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec

/**
 * تحذير المقاسات غير المنطقية — عرض بس.
 * مش بيمنع الحساب ولا الحفظ ولا التصدير، ومش بيغيّر أي رقم، ومش بيتخزن مع الوحدة.
 */
object PartWarnings {

    const val MARK = "⚠"

    fun of(unit: UnitSpec, part: Part): String? {
        if (part.width.isNaN() || part.height.isNaN()) return "مقاس غير صالح"
        if (part.width < 0 || part.height < 0) return "مقاس سالب"
        if (part.width == 0.0 || part.height == 0.0) return "مقاس صفر"
        val unitMax = maxOf(unit.width, unit.height, unit.depth)
        if (unitMax > 0 && (part.width > unitMax + 1e-6 || part.height > unitMax + 1e-6)) return "أطول من الوحدة"
        if (part.name.startsWith("ضلفة") && unit.width > 0 && part.width > unit.width + 1e-6) return "الضلفة أعرض من الوحدة"
        return null
    }

    fun byIndex(unit: UnitSpec, parts: List<Part>): Map<Int, String> {
        val out = mutableMapOf<Int, String>()
        parts.forEachIndexed { i, p -> of(unit, p)?.let { out[i] = it } }
        return out
    }
}
