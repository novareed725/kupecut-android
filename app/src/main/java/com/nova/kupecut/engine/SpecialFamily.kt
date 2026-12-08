package com.nova.kupecut.engine

import com.nova.kupecut.model.Part
import com.nova.kupecut.model.UnitSpec

/** الوحدات الخاصة (§٩): جنب لطش · وحدة زجاج من الجنب · جزامة · وحدات شاشة. */
object SpecialFamily {

    /** ظهر الجزامة بيقصر ١٠ سم عن الوحدة، وضلفتها ١٠٫٥. */
    private const val SHOE_BACK_DROP = 10.0
    private const val SHOE_DOOR_DROP = 10.5
    /** عمق رف الجزامة: D − ٥٫٤. */
    private const val SHOE_SHELF_DEPTH = 5.4
    /** درج وحدة الشاشة: الارتفاع H − ٧، العرض W/3 − ٩٫٢، القاع W/3 − ١١٫٢، العمق D − ٤ / D − ٦. */
    private const val TV_DRAWER_HEIGHT_DROP = 7.0
    private const val TV_DRAWER_WIDTH_DIV = 9.2
    private const val TV_DRAWER_DEPTH_DROP = 4.0
    private const val TV_BOTTOM_WIDTH_DIV = 11.2
    private const val TV_BOTTOM_DEPTH_DROP = 6.0
    /** §١٦.٣: درج الجزامة — جانبه dh − ٤، وطوله W − ٩٫٨، وعمقه D − ٥، وقاعه (W − ٨٫٢) × (D − ٧). */
    private const val SHOE_DRAWER_DROP = 4.0
    private const val SHOE_DRAWER_LEN = 9.8
    private const val SHOE_DRAWER_DEPTH = 5.0
    private const val SHOE_BOTTOM_W = 8.2
    private const val SHOE_BOTTOM_D = 7.0
    private const val SHOE_FACE_W = 0.4
    private const val SHOE_FACE_DROP = 0.2
    private const val SHOE_DRAWER_DOOR_DROP = 10.5

    /** ضلفة وحدة الشاشة: H − ٢٫٥. */
    private const val TV_DOOR_DROP = 2.5

    fun parts(u: UnitSpec, c: ExtendedCtx): List<Part> = when (u.type) {
        "side_flush" -> sideFlush(u, c)
        "glass_side" -> glassSide(u, c)
        "shoe_cabinet_doors" -> shoeCabinet(u, c)
        "shoe_cabinet_drawer_doors" -> shoeCabinetDrawer(u, c)
        "tv_screen_doors" -> tvDoors(u, c)
        "tv_screen_3_drawers" -> tvDrawers(u, c)
        else -> emptyList()
    }

    /** جنب لطش: لوح واحد بعرض الوحدة وارتفاعها، قطعتين. */
    private fun sideFlush(u: UnitSpec, c: ExtendedCtx): List<Part> =
        // §١٤: جنب لطش بدون شريط
        listOf(c.p("جنب لطش", u.width, u.height, u.doorCount, ""))

    /** وحدة زجاج من الجنب: قاعدتين وجنبين ورفوف وضلفتين. */
    private fun glassSide(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val out = mutableListOf<Part>()
        // §١٤: القاعدة O · الجنبين II · الرف والضلفة بدون شريط
        out += c.p("قاعدة", d, w, 2, "O")
        out += c.p("جنب ١", d, h - c.t2, 1, "II")
        out += c.p("جنب ٢", w - c.ct, h - c.t2, 1, "II")
        if (u.shelfCount > 0) out += c.p("رف", d - c.sdd, w - c.ct, u.shelfCount, "")
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - c.upperHandle, n, "")
        return out
    }

    /** جزامة ضلف. */
    private fun shoeCabinet(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val out = mutableListOf<Part>()
        // §١٤: قاعدة IIM · جنب ١ UM-يمين · جنب ٢ UM-شمال · برنيطة OM · رف I · جالسة I
        out += c.p("قاعدة", d - c.bd, w - c.t2, 1, "IIM")
        out += c.p("جنب ١", d - c.bd, h - c.t2, 1, c.sideRightCode)
        out += c.p("جنب ٢", d - c.bd, h - c.t2, 1, c.sideLeftCode)
        out += c.p("برنيطة", d, w - c.overlap, 1, "OM")
        if (u.shelfCount > 0) out += c.p("رف", d - SHOE_SHELF_DEPTH, w - c.t2, u.shelfCount, "I")
        out += c.p("جالسة", 14.0 - c.mw, w - c.t2, 1, "I")
        out += c.p("ظهر", w - c.bd, h - SHOE_BACK_DROP, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - SHOE_DOOR_DROP, n, "")
        return out
    }

    /** جزامة درج + ضلف (§١٦.٣): نفس الجزامة بدرج واحد تحت والضلفة فوقه. */
    private fun shoeCabinetDrawer(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val dh = u.drawerHeight
        val n = u.doorCount
        val out = mutableListOf<Part>()
        out += c.p("قاعدة", d - c.bd, w - c.t2, 1, "IIM")
        out += c.p("برنيطة", d, w - c.overlap, 1, "OM")
        out += c.p("جنب ١", d - c.bd, h - c.t2, 1, c.sideRightCode)
        out += c.p("جنب ٢", d - c.bd, h - c.t2, 1, c.sideLeftCode)
        if (u.shelfCount > 0) out += c.p("رف", d - SHOE_SHELF_DEPTH, w - c.t2, u.shelfCount, "I")
        out += c.p("جالسة", 14.0 - c.mw, w - c.t2, 1, "I")
        out += c.p("ظهر", w - c.bd, h - SHOE_BACK_DROP, 1, "", c.thin)
        out += c.p("عرض درج", dh - SHOE_DRAWER_DROP, w - SHOE_DRAWER_LEN, 2, c.drawerWidthCode)
        out += c.p("عمق درج", dh - SHOE_DRAWER_DROP, d - SHOE_DRAWER_DEPTH, 2, c.drawerDepthCode)
        out += c.p("قاع درج", w - SHOE_BOTTOM_W, d - SHOE_BOTTOM_D, 1, "", c.thin)
        out += c.p("وش درج", w - SHOE_FACE_W, dh - SHOE_FACE_DROP, 1, c.doorCode)
        if (n > 0) out += c.p("ضلفة", w / n - c.dwd, h - dh - SHOE_DRAWER_DOOR_DROP, n, c.doorCode)
        return out
    }

    /** وحدة شاشة ضلف: قاعدة وبرنيطة وجنبين وقاطوع عمودي. */
    private fun tvDoors(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val out = mutableListOf<Part>()
        // §١٤: قاعدة OM · الجنبين IIM · برنيطة OM · قاطوع عمودي I · ظهر وضلفة بدون شريط
        out += c.p("قاعدة", d - c.bd, w - 2 * c.overlap, 1, "OM")
        out += c.p("جنب ١", d - c.bd, h - c.t2, 1, "IIM")
        out += c.p("جنب ٢", d - c.bd, h - c.t2, 1, "IIM")
        out += c.p("برنيطة", d, w - 2 * c.overlap, 1, "OM")
        if (u.shelfCount > 1) out += c.p("قاطوع عمودي", d - c.bd, h - c.t2, u.shelfCount - 1, c.partitionCode)
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - 2 * c.overlap, h - TV_DOOR_DROP, n, "")
        return out
    }

    /** وحدة شاشة ٣ أدراج: ٣ أدراج + ضلفتين + قاطوعين عموديين. */
    private fun tvDrawers(u: UnitSpec, c: ExtendedCtx): List<Part> {
        val w = u.width
        val h = u.height
        val d = u.depth
        val n = u.doorCount
        val out = mutableListOf<Part>()
        // §١٤: قاعدة O · جنب II · برنيطة O · عرض/عمق درج IIM · ظهر وقاع درج وضلفة بدون شريط
        out += c.p("قاعدة", d - c.bd, w - 2 * c.overlap, 1, "O")
        out += c.p("جنب", d - c.bd, h - c.t2, 4, "II")
        out += c.p("برنيطة", d, w - 2 * c.overlap, 1, "O")
        out += c.p("عرض درج", h - TV_DRAWER_HEIGHT_DROP, w / 3 - TV_DRAWER_WIDTH_DIV, 6, "IIM")
        out += c.p("عمق درج", h - TV_DRAWER_HEIGHT_DROP, d - TV_DRAWER_DEPTH_DROP, 6, "IIM")
        out += c.p("ظهر", w - c.bd, h - c.bd, 1, "", c.thin)
        out += c.p("قاع درج", w / 3 - TV_BOTTOM_WIDTH_DIV, d - TV_BOTTOM_DEPTH_DROP, 3, "", c.thin)
        if (n > 0) out += c.p("ضلفة", w / n - 2 * c.overlap, h - TV_DOOR_DROP, n, "")
        out += c.p("قاطوع عمودي", d - c.bd, h - c.t2, 2, c.partitionCode)
        return out
    }
}
