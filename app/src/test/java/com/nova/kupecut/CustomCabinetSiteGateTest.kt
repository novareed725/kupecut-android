package com.nova.kupecut

import com.nova.kupecut.engine.WardrobeDesigner
import com.nova.kupecut.model.Part
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * حاجز الدولاب المخصص: كل حالة من حالات الموقع الحية (٢١٧ حالة) بيتحسب تصميمها
 * بمحركنا ويتقارن برد الموقع المحفوظ (الاسم + العرض + الارتفاع + الكمية).
 * التصميم والمحرك بيشتغلوا على T = ١٫٨ (خط الأساس).
 * الحالتان override1 و meta1 مستثنيين زي سكربت التحقق الأصلي.
 */
class CustomCabinetSiteGateTest {

    private val files = listOf("design-grid1.json", "design-grid2.json", "design-grid3.json", "design-dh.json")

    private val siteNames = mapOf(
        "قاعدة" to "base", "برنيطة" to "top", "جانب أيمن" to "right_side", "جانب أيسر" to "left_side",
        "ظهر" to "back_panel", "قاطع رأسي" to "vertical_partition", "قاطع أفقي" to "horizontal_partition",
        "تخانة ظهر" to "back_thickness", "رف" to "shelf", "ضلفة" to "door",
        "عرض درج" to "drawer_width", "عمق درج" to "drawer_depth", "قاع درج" to "drawer_bottom",
        "وش درج" to "drawer_face", "جانب درج" to "drawer_side", "حشوة" to "filler"
    )

    private fun round(v: Double): Long = Math.round(v * 1000.0)

    private fun row(name: String, w: Double, h: Double, qty: Int): String =
        "$name|${round(w)}|${round(h)}|$qty"

    private fun build(d: JSONObject): WardrobeDesigner {
        val wd = WardrobeDesigner(1.8)
        wd.width = d.getDouble("width_cm")
        wd.height = d.getDouble("height_cm")
        wd.depth = d.getDouble("depth_cm")
        wd.sidesFull = d.optString("assembly_method", "sides_full") != "base_top_full"
        wd.hasBack = d.optBoolean("back_enabled", true)
        wd.doorMode = d.optString("door_mode", "per_opening")

        val divs = d.optJSONArray("dividers") ?: JSONArray()
        for (i in 0 until divs.length()) {
            val o = divs.getJSONObject(i)
            val vertical = o.optString("orientation", "vertical") == "vertical"
            wd.dividers.add(
                WardrobeDesigner.Divider(
                    id = o.optString("id", "d$i"),
                    openingId = o.optString("opening_id", "root"),
                    vertical = vertical,
                    offsetCm = o.optDouble("offset_cm", 0.0),
                    origin = o.optString("origin", if (vertical) "left" else "top"),
                    depthMode = o.optString("depth_mode", "shelf")
                )
            )
        }

        val cs = d.optJSONArray("contents") ?: JSONArray()
        for (i in 0 until cs.length()) {
            val o = cs.getJSONObject(i)
            val opening = o.optString("opening_id", "root")
            val id = o.optString("id", "c$i")
            when (o.optString("kind")) {
                "shelf" -> wd.contents.add(
                    WardrobeDesigner.Content.Shelves(
                        id, opening,
                        mode = "equal",
                        count = o.optInt("count", 1),
                        vertical = o.optString("orientation", "horizontal") == "vertical"
                    )
                )
                "door" -> wd.contents.add(WardrobeDesigner.Content.Doors(id, opening, o.optInt("count", 1)))
                "drawers" -> wd.contents.add(
                    WardrobeDesigner.Content.Drawers(
                        id, opening,
                        count = o.optInt("drawer_count", 1),
                        drawerHeight = o.optDouble("drawer_height_cm", 15.0),
                        position = o.optString("position", "center"),
                        fillers = o.optInt("filler_count", 0),
                        fillerWidth = o.optDouble("filler_width_cm", 0.0)
                    )
                )
            }
        }

        val groups = d.optJSONArray("door_groups") ?: JSONArray()
        for (i in 0 until groups.length()) {
            val g = groups.getJSONObject(i)
            wd.doorGroups.add((g.optString("id", "g$i")) to g.optInt("count", 1))
        }

        val mans = d.optJSONArray("manual_parts") ?: JSONArray()
        for (i in 0 until mans.length()) {
            val o = mans.getJSONObject(i)
            wd.manualParts.add(
                Part(
                    o.optString("name", "قطعة يدوية"),
                    o.optDouble("width_cm", 0.0),
                    o.optDouble("height_cm", 0.0),
                    o.optInt("qty", 1),
                    o.optString("edge_code", "—")
                )
            )
        }
        return wd
    }

    @Test
    fun engineMatchesTheSitesSavedAnswers() {
        var checked = 0
        val diffs = mutableListOf<String>()
        for (f in files) {
            val stream = javaClass.classLoader!!.getResourceAsStream("design/$f") ?: continue
            val arr = JSONArray(stream.bufferedReader().readText())
            for (i in 0 until arr.length()) {
                val c = arr.getJSONObject(i)
                val tag = c.optString("tag", "#$i")
                if (tag == "override1" || tag == "meta1") continue
                val design = c.optJSONObject("design") ?: continue
                val resp = c.optJSONObject("resp") ?: continue
                val parts = resp.optJSONArray("parts") ?: continue

                val expected = mutableListOf<String>()
                for (j in 0 until parts.length()) {
                    val p = parts.getJSONObject(j)
                    expected.add(
                        row(
                            p.optString("name"),
                            p.optDouble("width_cm", 0.0),
                            p.optDouble("height_cm", 0.0),
                            p.optInt("qty", 0)
                        )
                    )
                }

                val wd = build(design)
                val manualNames = mutableSetOf<String>()
                val mans = design.optJSONArray("manual_parts") ?: JSONArray()
                for (j in 0 until mans.length()) {
                    manualNames.add(mans.getJSONObject(j).optString("name", ""))
                }
                val actual = mutableListOf<String>()
                for (p in wd.parts()) {
                    val name = siteNames[p.name] ?: if (p.name in manualNames) p.name else continue
                    actual.add(row(name, p.width, p.height, p.qty))
                }

                val exp = expected.sorted()
                val act = actual.sorted()
                checked += exp.size
                if (exp != act) {
                    val missing = exp.filter { it !in act }.take(3)
                    val extra = act.filter { it !in exp }.take(3)
                    diffs.add("$f/$tag: ناقص=$missing زايد=$extra")
                }
            }
        }
        assertTrue("مفيش حالات اتقرت", checked > 1000)
        assertEquals("فروق عن الموقع: " + diffs.take(12).joinToString(" · "), 0, diffs.size)
    }
}
