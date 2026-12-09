package com.nova.kupecut.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * سطر في «جدول الدخل» بتاع التقطيع (طلب إبراهيم ٩ ديسمبر ٢٠٢٦):
 * الطول × العرض بالسنتيمتر، الكمية، والخامة (نوع اللوح).
 * الجدول بيتحفظ على الجهاز، وفيه علامة صح لكل سطر عشان تشيل وتضيف من غير ما تفقد المقاسات.
 */
data class CutRow(
    var lengthMm: Int = 0,
    var widthMm: Int = 0,
    var qty: Int = 1,
    var boardTypeId: String = BoardType.DEFAULT_ID,
    var checked: Boolean = true
) {
    val valid: Boolean get() = lengthMm > 0 && widthMm > 0 && qty > 0
}

/** تخزين جدول الدخل (من غير نت) + القيمة الابتدائية الجاهزة. */
object CutRows {

    private const val PREFS = "kupecut_cut_rows"
    private const val KEY = "rows"
    private const val KEY_SEEDED = "seeded"

    /**
     * الجدول الجاهز اللي إبراهيم بعته (الطول × العرض × الكمية) بالسنتيمتر.
     * أول مرة بس بيتزرع؛ لو المستخدم مسح سطر أو غيّره مش بيرجع تاني.
     */
    val SEED_CM: List<Triple<Double, Double, Int>> = listOf(
        Triple(240.0, 60.0, 2),
        Triple(216.4, 60.0, 2),
        Triple(216.4, 55.0, 3),
        Triple(57.7, 55.0, 8),
        Triple(51.0, 15.0, 24),
        Triple(60.0, 220.0, 4),
        Triple(55.0, 160.0, 2),
        Triple(55.0, 150.0, 2),
        Triple(150.0, 50.0, 1),
        Triple(50.0, 80.0, 6),
        Triple(40.0, 150.0, 4),
        Triple(50.0, 40.0, 8),
        Triple(60.0, 40.0, 8),
        Triple(46.0, 15.0, 32),
        Triple(50.0, 20.0, 8),
        Triple(40.0, 100.0, 2),
        Triple(40.0, 120.0, 2),
        Triple(60.0, 100.0, 2),
        Triple(150.0, 40.0, 2),
        Triple(40.0, 40.0, 2)
    )

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(ctx: Context): MutableList<CutRow> {
        val raw = sp(ctx).getString(KEY, null)
        val seeded = sp(ctx).getBoolean(KEY_SEEDED, false)
        if (raw != null) {
            try {
                val arr = JSONArray(raw)
                val out = mutableListOf<CutRow>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    out.add(
                        CutRow(
                            lengthMm = o.optInt("l", 0),
                            widthMm = o.optInt("w", 0),
                            qty = o.optInt("q", 1),
                            boardTypeId = o.optString("t", BoardType.DEFAULT_ID),
                            checked = o.optBoolean("c", true)
                        )
                    )
                }
                return out
            } catch (e: Exception) {
                // ملف بايظ: نرجع للجدول الجاهز
            }
        }
        if (seeded) return mutableListOf()
        val rows = seed()
        save(ctx, rows)
        return rows
    }

    fun save(ctx: Context, rows: List<CutRow>) {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("l", r.lengthMm)
                    put("w", r.widthMm)
                    put("q", r.qty)
                    put("t", r.boardTypeId)
                    put("c", r.checked)
                }
            )
        }
        sp(ctx).edit().putString(KEY, arr.toString()).putBoolean(KEY_SEEDED, true).apply()
    }

    fun seed(): MutableList<CutRow> = SEED_CM.map {
        CutRow(
            lengthMm = Math.round(it.first * 10.0).toInt(),
            widthMm = Math.round(it.second * 10.0).toInt(),
            qty = it.third,
            boardTypeId = BoardType.DEFAULT_ID,
            checked = true
        )
    }.toMutableList()

    /** يرجّع الجدول الجاهز تاني (زرار «رجّع الجدول الجاهز»). */
    fun reseed(ctx: Context): MutableList<CutRow> {
        val rows = seed()
        save(ctx, rows)
        return rows
    }
}
