package com.nova.kupecut

import com.nova.kupecut.data.AppSettings
import com.nova.kupecut.engine.PartsEngine
import com.nova.kupecut.model.UnitSpec
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

/**
 * مقارنة قطعة بقطعة مع القيم المرجعية من الموقع. مش جزء من التطبيق.
 * الملف: compare/site_cases.json (أو المسار في متغير KC_CASES).
 * كل حالة: {id, type, config:{...}, settings?:{...}, rows:[{name,width_cm,height_cm,qty,edge_code}]}
 * التقرير بيتكتب في compare/report.txt وبيتطبع كمان. الاختبار بيفشل لو أي حالة مش مطابقة.
 */
class SiteComparisonTest {
    private val tol = 0.001

    private fun camel(s: String): String {
        val k = s.replace(Regex("_no_edge$"), "").replace(Regex("_cm$"), "")
            .replace(Regex("_(\\d)"), "$1")
        return k.split('_').mapIndexed { i, p -> if (i == 0) p else p.replaceFirstChar { it.uppercase() } }.joinToString("")
    }

    private val unitAlias = mapOf(
        "fixedPartCm" to "fixedPart", "fixedPart" to "fixedPart", "flipDoorHeight" to "flipHeight",
        "bottomDoorHeight" to "bottomDoorHeight", "tandemLength" to "tandemLength",
        "verticalDividerCount" to "", "hiddenDrawerCount" to "", "hiddenDrawerHeight" to ""
    )

    private fun setField(target: Any, name: String, v: Any?): Boolean {
        val f = target.javaClass.declaredFields.firstOrNull { it.name == name } ?: return false
        f.isAccessible = true
        when (f.type) {
            java.lang.Integer.TYPE -> f.setInt(target, (v as Number).toInt())
            java.lang.Double.TYPE -> f.setDouble(target, (v as Number).toDouble())
            java.lang.Boolean.TYPE -> f.setBoolean(target, v as Boolean)
            String::class.java -> f.set(target, v.toString())
            else -> return false
        }
        return true
    }

    /** حقول عامة الموقع بيقراها من أعلى الـbody بس؛ لو جت جوه options بيتجاهلها من غير خطأ (الوثيقة §١٥). */
    private val topLevelOnly = setOf("width_cm", "height_cm", "depth_cm", "shelf_count",
        "door_count", "door_type", "drawer_count", "drawer_height_cm", "hidden_drawer_count", "hidden_drawer_height_cm",
        "fixed_part_cm", "flip_door_height", "bottom_door_height", "oven_height", "microwave_height", "vent_height", "is_glass_doors")
    val ignoredInOptions = sortedSetOf<String>()

    private fun apply(u: UnitSpec, s: AppSettings, obj: JSONObject?, unmapped: MutableSet<String>, inOptions: Boolean = false) {
        if (obj == null) return
        for (key in obj.keys()) {
            val v = obj.get(key)
            if ((key == "options" || key == "settings_override") && v is JSONObject) { apply(u, s, v, unmapped, key == "options"); continue }
            if (v == JSONObject.NULL || v is JSONObject || v is JSONArray) continue
            var n = camel(key)
            n = unitAlias[n] ?: n
            if (key in setOf("id", "name", "type", "unit_type")) continue
            if (inOptions && key in topLevelOnly) { ignoredInOptions += key; continue }
            if (n.isEmpty()) { unmapped += key; continue }
            val ok = try { setField(u, n, v) || setField(s, n, v) } catch (e: Exception) { false }
            if (!ok) unmapped += key
        }
    }

    private fun f(x: Double) = java.math.BigDecimal(x).setScale(3, java.math.RoundingMode.HALF_UP).toPlainString()

    @Test
    fun compareWithSite() {
        val dir = listOf("compare", "../compare").map { File(it) }.firstOrNull { it.isDirectory }
        val files = dir?.listFiles { f -> f.name.endsWith("_cases.json") }?.sortedBy { it.name } ?: emptyList()
        assumeTrue("no *_cases.json yet", files.isNotEmpty())
        val failed = mutableListOf<String>()
        for (f in files) {
            try { runFile(f.path, f.name.removeSuffix("_cases.json")) } catch (e: AssertionError) { failed += e.message ?: f.name }
        }
        File("compare").mkdirs()
        if (failed.isNotEmpty()) throw AssertionError(failed.joinToString("; "))
    }

    private fun runFile(path: String, stem: String) {
        val names = JSONObject(javaClass.getResourceAsStream("/part_names.json")!!.bufferedReader().readText())
        val cases = JSONArray(File(path).readText())
        val out = StringBuilder()
        var ok = 0
        val dump = JSONArray()
        val bad = mutableListOf<String>()
        val allUnmapped = sortedSetOf<String>()
        for (i in 0 until cases.length()) {
            val c = cases.getJSONObject(i)
            val id = c.optString("id", "case$i")
            val u = UnitSpec(type = c.getString("type"), shelfCount = 2, doorCount = 2, drawerHeight = 20.0)
            val s = AppSettings()
            val unmapped = linkedSetOf<String>()
            apply(u, s, c.optJSONObject("settings"), unmapped)
            apply(u, s, c.optJSONObject("settings_override"), unmapped)
            apply(u, s, c.optJSONObject("config"), unmapped)
            allUnmapped += unmapped
            // الوحدة في كل حالة اتبنت بإعدادات الحالة نفسها، فالسمك المحفوظ = سمك الإعداد
            u.boardThicknessMm = s.counterThickness * 10.0
            val ours = PartsEngine(s).parts(u)
            val rows = c.getJSONArray("rows")
            dump.put(JSONObject().put("id", id).put("rows", JSONArray().also { a -> ours.forEach { p ->
                a.put(JSONObject().put("name", p.name).put("width_cm", p.width).put("height_cm", p.height).put("qty", p.qty).put("edge_code", p.edge)) } }))
            // المطابقة بالاسم مش بالترتيب: نفس القطع بترتيب مختلف مش فرق (دفعة ٤).
            val diffs = mutableListOf<String>()
            val siteRows = (0 until rows.length()).map { k ->
                val r = rows.getJSONObject(k)
                val code = r.getString("name")
                Triple(names.optString(code, code), code, r)
            }
            val oursByName = ours.groupBy { it.name }.toMutableMap()
            val struct = mutableListOf<String>()
            for ((siteName, code, r) in siteRows) {
                val bucket = oursByName[siteName] ?: oursByName[code]
                if (bucket.isNullOrEmpty()) { struct += "قطعة ناقصة عندنا: «$siteName» ($code)"; continue }
                val p = bucket.first()
                oursByName[siteName] = bucket.drop(1)
                if (bucket.size == 1) oursByName.remove(siteName)
                val sw = r.getDouble("width_cm"); val sh = r.getDouble("height_cm")
                if (abs(p.width - sw) > tol) diffs += "«$siteName» العرض: عندنا ${f(p.width)} / الموقع ${f(sw)} / فرق ${f(p.width - sw)}"
                if (abs(p.height - sh) > tol) diffs += "«$siteName» الارتفاع: عندنا ${f(p.height)} / الموقع ${f(sh)} / فرق ${f(p.height - sh)}"
                if (p.qty != r.getInt("qty")) diffs += "«$siteName» الكمية: عندنا ${p.qty} / الموقع ${r.getInt("qty")}"
                val se = if (r.isNull("edge_code")) "" else r.getString("edge_code")
                if (p.edge != se) diffs += "«$siteName» كود الشريط: عندنا «${p.edge}» / الموقع «$se»"
                // §٢٤.١٣: متر الشريط لكل قطعة (الحزمة فيها الحقل، بنقارنه لو موجود)
                if (!r.isNull("edge_m") && r.has("edge_m")) {
                    val sm = r.getDouble("edge_m")
                    val om = com.nova.kupecut.engine.EdgeMeters.meters(p, s.edgeBandingWastePerSize)
                    if (abs(om - sm) > 0.002) diffs += "«$siteName» متر الشريط: عندنا ${f(om)} / الموقع ${f(sm)}"
                }
            }
            oursByName.forEach { (n, rest) -> if (rest.isNotEmpty()) struct += "قطعة زيادة عندنا: «$n» ×${rest.sumOf { it.qty }}" }
            val refTot = c.optDouble("total_edge_band_m", Double.NaN)
            if (!refTot.isNaN()) {
                val ourTot = com.nova.kupecut.engine.EdgeMeters.total(ours, s.edgeBandingWastePerSize)
                if (abs(ourTot - refTot) > 0.003) diffs += "إجمالي الشريط: عندنا ${f(ourTot)} / الموقع ${f(refTot)}"
            }
            if (struct.isNotEmpty()) diffs.addAll(0, struct)
            unmapped.forEach { diffs += "الحالة $id: حقل `$it` مش مدعوم عندنا (لازم يتضاف أو نقرر إنه مش مستخدم)" }
            if (diffs.isEmpty()) { ok++; out.append("OK   $id (${c.getString("type")})\n") }
            else {
                bad += id
                out.append("DIFF $id (${c.getString("type")}) config=${c.optJSONObject("config")}\n")
                diffs.forEach { out.append("       - $it\n") }
            }
        }
        out.append("\nمطابق $ok من ${cases.length()} · مش مطابق ${bad.size}\n")
        if (allUnmapped.isNotEmpty()) out.append("مفاتيح ملهاش حقل عندنا (كل حالة فيها = فشل): $allUnmapped\n")
        if (ignoredInOptions.isNotEmpty()) out.append("حقول جت جوه options والموقع بيتجاهلها (زي الموقع): $ignoredInOptions\n")
        File("compare").mkdirs()
        File("compare/ours_$stem.json").writeText(dump.toString())
        File("compare/report_$stem.txt").writeText(out.toString())
        println(out)
        if (bad.isNotEmpty()) throw AssertionError("site comparison: ${bad.size} of ${cases.length()} differ")
    }
}
