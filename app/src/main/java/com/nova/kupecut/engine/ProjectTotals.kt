package com.nova.kupecut.engine

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.model.UnitSpec

/** إجمالي خامات مشروع كامل: عدد الأجزاء، مساحة الخام، وأمتار الشريط لكل كود. */
data class ProjectTotals(
    val lines: Int,
    val pieces: Int,
    val areaM2: Double,
    val edgeMeters: Double,
    val edgeByCode: Map<String, Double>
) {
    companion object {
        val EMPTY = ProjectTotals(0, 0, 0.0, 0.0, emptyMap())
    }
}

object ProjectTotalsCalc {

    fun of(settings: AppSettings, units: List<UnitSpec>): ProjectTotals {
        if (units.isEmpty()) return ProjectTotals.EMPTY
        val engine = PartsEngine(settings)
        var lines = 0
        var pieces = 0
        var area = 0.0
        var edge = 0.0
        val byCode = mutableMapOf<String, Double>()

        units.forEach { u ->
            val copies = if (u.copies > 0) u.copies else 1
            val parts = engine.parts(u)
            lines += parts.size
            parts.forEach { p ->
                pieces += p.qty * copies
                area += p.width * p.height * p.qty * copies / 10000.0
                val m = EdgeMeters.meters(p, settings.edgeBandingWastePerSize) * copies
                edge += m
                val code = p.edge.trim()
                if (code.isNotEmpty() && m > 0.0) byCode[code] = (byCode[code] ?: 0.0) + m
            }
        }
        return ProjectTotals(lines, pieces, area, edge, byCode)
    }
}
