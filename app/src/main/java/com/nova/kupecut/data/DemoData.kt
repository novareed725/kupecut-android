package com.nova.kupecut.data

import android.content.Context
import com.nova.kupecut.engine.UnitTypes
import com.nova.kupecut.model.Project
import com.nova.kupecut.model.UnitSpec

/**
 * بيانات تجريبية جاهزة للتجربة (طلب إبراهيم ٩ ديسمبر ٢٠٢٦).
 *
 * كل حاجة متحكم فيها من مفتاح واحد هنا: [ENABLED].
 *  - ENABLED = true  → أول ما التطبيق يفتح، لو مفيش مشاريع تجريبية، بيتزرع ٤ مشاريع.
 *  - ENABLED = false → مفيش أي زرع خالص (والزرار في الإعدادات بيختفي).
 * وفيه كمان زرار «امسح البيانات التجريبية» في الإعدادات بيشيل المشاريع دي بس.
 *
 * المشاريع دي بتعدي على نفس المحرك العادي (PartsEngine + Nesting) — مفيش أرقام محفوظة،
 * و id بيبدأ بـ [PREFIX] عشان تتشال من غير ما تلمس مشاريع المستخدم.
 */
object DemoData {

    /** المفتاح الوحيد: اقفله بـ false ويتشال كل الزرع. */
    const val ENABLED = true

    const val PREFIX = "demo-"
    const val CLIENT = "بيانات تجريبية"

    /** اسم المشروع اللي بيفتح من سطر «التقطيع» في القايمة الجانبية. */
    const val CUTTING_PROJECT = "تقطيع جاهز للتجربة"

    fun isDemo(p: Project): Boolean = p.id.startsWith(PREFIX)

    /** بيزرع المشاريع لو لسه مفيش، وبيرجّع عدد اللي اتزرع. */
    fun seedIfNeeded(ctx: Context): Int {
        if (!ENABLED) return 0
        Data.ensure(ctx)
        if (Data.projects.any { isDemo(it) }) return 0
        val made = build()
        Data.projects.addAll(made)
        Data.save(ctx)
        return made.size
    }

    /** بيشيل المشاريع التجريبية بس — مشاريع المستخدم زي ما هي. */
    fun removeAll(ctx: Context): Int {
        Data.ensure(ctx)
        val n = Data.projects.count { isDemo(it) }
        Data.projects.removeAll { isDemo(it) }
        Data.save(ctx)
        return n
    }

    fun count(): Int = Data.projects.count { isDemo(it) }

    // ===== المشاريع =====

    fun build(): List<Project> {
        val now = System.currentTimeMillis()
        return listOf(
            project(
                id = PREFIX + "kitchen-1",
                name = "مطبخ كامل — الدور الأول",
                desc = "٨ وحدات: سفلي وحوض وأدراج وركنة وعلوي ودولاب",
                now = now,
                units = listOf(
                    ground(100.0, 80.0, 60.0, shelves = 2, doors = 2),
                    ground(60.0, 80.0, 60.0, shelves = 2, doors = 2),
                    sink(80.0, 80.0, 60.0, shelves = 1, doors = 2),
                    drawers(100.0, 80.0, 60.0, count = 3, height = 20.0),
                    corner(100.0, 80.0, 60.0),
                    wall(70.0, 70.0, 35.0, shelves = 1, doors = 2),
                    wallFixed(70.0, 70.0, 35.0, shelves = 1, doors = 2, fixed = 30.0),
                    tall(100.0, 220.0, 60.0, shelves = 3, doors = 2)
                )
            ),
            project(
                id = PREFIX + "kitchen-2",
                name = "مطبخ صغير — شقة ٣",
                desc = "٦ وحدات بمقاسات ضيقة للتجربة",
                now = now - 1_000L,
                units = listOf(
                    ground(50.0, 80.0, 60.0, shelves = 1, doors = 1),
                    sink(60.0, 80.0, 60.0, shelves = 1, doors = 1),
                    drawers(60.0, 80.0, 60.0, count = 2, height = 18.0),
                    wall(50.0, 70.0, 35.0, shelves = 1, doors = 1),
                    wall(100.0, 70.0, 35.0, shelves = 2, doors = 2),
                    drawers(80.0, 80.0, 60.0, count = 4, height = 16.0)
                )
            ),
            project(
                id = PREFIX + "dressing-1",
                name = "دريسنج ودولاب",
                desc = "٧ وحدات من عيلة الدريسنج والدواليب",
                now = now - 2_000L,
                units = listOf(
                    dressingShelves(100.0, 220.0, 60.0, shelves = 4),
                    dressingDrawers(100.0, 80.0, 60.0, drawers = 3),
                    dressingVanity(80.0, 80.0, 60.0, doors = 2),
                    dressingHorizontal(100.0, 80.0, 60.0),
                    tall(120.0, 220.0, 60.0, shelves = 4, doors = 2),
                    corner(120.0, 80.0, 60.0),
                    ground(90.0, 80.0, 60.0, shelves = 2, doors = 2)
                )
            ),
            project(
                id = PREFIX + "cut-ready",
                name = CUTTING_PROJECT,
                desc = "٦ وحدات جاهزة تدخل على التقطيع على طول",
                now = now - 3_000L,
                units = listOf(
                    ground(100.0, 80.0, 60.0, shelves = 2, doors = 2),
                    drawers(80.0, 80.0, 60.0, count = 3, height = 20.0),
                    sink(90.0, 80.0, 60.0, shelves = 1, doors = 2),
                    wall(70.0, 70.0, 35.0, shelves = 1, doors = 2),
                    corner(100.0, 80.0, 60.0),
                    tall(100.0, 220.0, 60.0, shelves = 3, doors = 2)
                )
            )
        )
    }

    // ===== أدوات بناء الوحدات =====

    private fun project(id: String, name: String, desc: String, now: Long, units: List<UnitSpec>): Project =
        Project(
            id = id,
            name = name,
            client = CLIENT,
            description = desc,
            createdAt = now,
            updatedAt = now,
            units = units.toMutableList()
        )

    private fun ground(w: Double, h: Double, d: Double, shelves: Int, doors: Int) =
        UnitSpec(type = UnitTypes.GROUND, width = w, height = h, depth = d, shelfCount = shelves, doorCount = doors)

    private fun sink(w: Double, h: Double, d: Double, shelves: Int, doors: Int) =
        UnitSpec(type = UnitTypes.SINK, width = w, height = h, depth = d, shelfCount = shelves, doorCount = doors)

    private fun drawers(w: Double, h: Double, d: Double, count: Int, height: Double) =
        UnitSpec(type = UnitTypes.DRAWERS, width = w, height = h, depth = d, drawerCount = count, drawerHeight = height)

    private fun wall(w: Double, h: Double, d: Double, shelves: Int, doors: Int) =
        UnitSpec(type = UnitTypes.WALL, width = w, height = h, depth = d, shelfCount = shelves, doorCount = doors)

    private fun wallFixed(w: Double, h: Double, d: Double, shelves: Int, doors: Int, fixed: Double) =
        UnitSpec(
            type = UnitTypes.WALL_FIXED, width = w, height = h, depth = d,
            shelfCount = shelves, doorCount = doors, fixedPart = fixed
        )

    private fun tall(w: Double, h: Double, d: Double, shelves: Int, doors: Int) =
        UnitSpec(type = "tall_simple_doors", width = w, height = h, depth = d, shelfCount = shelves, doorCount = doors)

    private fun corner(w: Double, h: Double, d: Double) =
        UnitSpec(type = "corner_l_ground", width = w, height = h, depth = d, width2 = 60.0, depth2 = 60.0)

    private fun dressingShelves(w: Double, h: Double, d: Double, shelves: Int) =
        UnitSpec(type = "dressing_wardrobe_shelves", width = w, height = h, depth = d, shelfCount = shelves)

    private fun dressingDrawers(w: Double, h: Double, d: Double, drawers: Int) =
        UnitSpec(type = "dressing_drawers_vanity", width = w, height = h, depth = d, drawerCount = drawers)

    private fun dressingVanity(w: Double, h: Double, d: Double, doors: Int) =
        UnitSpec(type = "dressing_drawer_vanity_doors", width = w, height = h, depth = d, doorCount = doors)

    private fun dressingHorizontal(w: Double, h: Double, d: Double) =
        UnitSpec(type = "dressing_horizontal_drawer", width = w, height = h, depth = d, drawerCount = 1)
}
