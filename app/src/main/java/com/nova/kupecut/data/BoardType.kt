package com.nova.kupecut.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * نوع لوح: اسم + مقاس (عرض × طول بالسنتيمتر) + سماكة اختيارية.
 * بيتعرّف مرة واحدة في إعدادات التقطيع، والوحدات بتشاور عليه، وكل نوع بيتقطع على ألواحه.
 * السماكة الاختيارية معلومة للورشة بس — مابتخشش في أي حساب (بريف التقطيع §٣).
 */
data class BoardType(
    val id: String = DEFAULT_ID,
    var name: String = "أساسي",
    var widthCm: Double = 122.0,
    var heightCm: Double = 244.0,
    /** سماكة النوع بالمليمتر. فاضية = الافتراضي ١٨ مم (بريف التقطيع §٣.٥ و§٦.١٤). */
    var thicknessMm: Double? = null
) {
    /** القيمة الفعلية اللي المعادلات بتحسب بيها: ١٨ مم لو الخانة فاضية. */
    val effectiveThicknessMm: Double get() = thicknessMm ?: DEFAULT_THICKNESS_MM
    val thicknessCm: Double get() = effectiveThicknessMm / 10.0

    val isDefault: Boolean get() = id == DEFAULT_ID

    /** «122×244» — المقاس زي ما بيتكتب في الورشة. */
    val sizeLabel: String get() = "${num(widthCm)}×${num(heightCm)}"

    /** «122×244 · 18 مم» — السماكة دايمًا معروضة بالقيمة الفعلية. */
    val fullLabel: String get() = "$sizeLabel · ${num(effectiveThicknessMm)} مم"

    companion object {
        const val DEFAULT_ID = "basic"
        const val DEFAULT_THICKNESS_MM = 18.0

        fun basic(): BoardType = BoardType(DEFAULT_ID, "أساسي", 122.0, 244.0, DEFAULT_THICKNESS_MM)

        fun num(v: Double): String {
            val r = Math.round(v * 100.0) / 100.0
            return if (r == Math.floor(r) && Math.abs(r) < 1e15) r.toLong().toString() else r.toString()
        }
    }
}

/** تخزين أنواع الألواح على الجهاز (من غير نت). */
object BoardTypesStore {

    private const val PREFS = "kupecut_boards"
    private const val KEY = "types"

    fun load(ctx: Context): MutableList<BoardType> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (raw.isNullOrBlank()) return mutableListOf(BoardType.basic())
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<BoardType>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    BoardType(
                        id = o.optString("id", "t$i"),
                        name = o.optString("name", "نوع"),
                        widthCm = o.optDouble("w", 122.0),
                        heightCm = o.optDouble("h", 244.0),
                        thicknessMm = if (o.isNull("t")) null else o.optDouble("t")
                    )
                )
            }
            if (out.none { it.isDefault }) out.add(0, BoardType.basic())
            out
        } catch (e: Exception) {
            mutableListOf(BoardType.basic())
        }
    }

    fun save(ctx: Context, list: List<BoardType>) {
        val arr = JSONArray()
        for (t in list) {
            val o = JSONObject()
            o.put("id", t.id)
            o.put("name", t.name)
            o.put("w", t.widthCm)
            o.put("h", t.heightCm)
            if (t.thicknessMm == null) o.put("t", JSONObject.NULL) else o.put("t", t.thicknessMm)
            arr.put(o)
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply()
    }

    fun reset(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    /** عدد الوحدات اللي بتشاور على النوع ده (للتحذير قبل الحذف). */
    fun usageCount(projects: List<com.nova.kupecut.model.Project>, typeId: String): Int =
        projects.sumOf { p ->
            p.units.count {
                it.chassisBoardType == typeId || it.doorBoardType == typeId || it.backBoardType == typeId
            }
        }
}
