package com.nova.kupecut.data

import com.nova.kupecut.engine.EdgeDefaults

/**
 * إعدادات التقطيع بمفاتيحها وقيمها الافتراضية زي الموقع الحالي (§٢.٦ و§٦.٢ في وثيقة المواصفات).
 * القيم دي هي نفس قيم حساب إبراهيم، وكلها قابلة للتغيير من شاشة «إعدادات التقطيع».
 */
data class AppSettings(
    var assemblyMethod: String = ASSEMBLY_SIDES,
    var handleType: String = HANDLE_BUILT_IN,
    var handleProfileHeight: Double = 3.5,
    var chassisHandleDrop: Double = 1.0,
    var counterThickness: Double = 1.8,
    /** الموقع بيستقبل الحقل ده وبيتجاهله تمامًا (متحقق بالدراسة على ١ و٢٫٥) — بنستقبله وبنستخدمه في ولا حاجة. */
    var defaultBoardThickness: Double = 1.8,
    var mirrorWidth: Double = 8.0,
    var backDeduction: Double = 2.0,
    var backClearance: Double = 0.3,
    var shelfDepthDeduction: Double = 5.0,
    var doorWidthDeduction: Double = 0.5,
    var groundDoorHeightDeduction: Double = 0.5,
    var upperDoorHeightDeduction: Double = 0.0,
    var edgeBandingWastePerSize: Double = 6.0,
    var edgeOverlap: Double = 0.2,
    var routerThickness: Double = 0.6,
    var routerDistance: Double = 1.8,
    var routerDepth: Double = 1.0,
    var boardThicknessDefault: Double = 1.6,
    /** قسم التقطيع: سماكة السلاح بالمليمتر، وأقل متبقي مفيد بالسنتيمتر، والتشذيب من كل لوح. */
    var kerfMm: Double = 4.0,
    var minRemnantCm: Double = 15.0,
    var trimCm: Double = 0.0,
    var sheetSizeM2: Double = 2.4,
    var rabwaEnabled: Boolean = false,
    var codeBasic: String = "Basic",
    var codeAdd1: String = "إضافي ١",
    var codeAdd2: String = "إضافي ٢",
    // افتراضي القاعدة بيتحدد من مكان واحد: engine/EdgeDefaults.kt
    var edgeMapGroundBase: String = EdgeDefaults.baseCode("قاعدة سفلية", "IIM"),
    var edgeMapWallBase: String = EdgeDefaults.baseCode("قاعدة/برنيطة علوية", "IIM"),
    var edgeMapFrontMirror: String = "II",
    var edgeMapBackMirror: String = "IIM",
    var edgeMapGroundSides: String = "OM",
    var edgeMapWallSides: String = "OM",
    var edgeMapDoor: String = "O",
    var edgeMapDummySide: String = "O",
    var edgeMapShelf: String = "I",
    var edgeMapDrawerWidth: String = "IM",
    var edgeMapDrawerDepth: String = "IM",
    /** كود شريط «الجزء الثابت» — الـAPI بيرجّعه O. */
    var edgeMapFixedPart: String = "O",
    /** كود شريط «الحشوة/الفيلر» — الـAPI بيرجّعه O. */
    var edgeMapFiller: String = "O",
    /** كود شريط «مراية التركيب» — الـAPI بيرجّعه II. */
    var edgeMapInstallationMirror: String = "II"
) {

    fun copyWith(): AppSettings = this.copy()

    companion object {
        // نظام التجميع
        const val ASSEMBLY_SIDES = "full_sides_back_routed"
        const val ASSEMBLY_BASE_FULL = "base_full_top_sides_back_routed"

        // نوع المقبض
        const val HANDLE_BUILT_IN = "built_in"
        const val HANDLE_REGULAR = "regular"
        const val HANDLE_HIDDEN_CHASSIS = "hidden_cl_chassis"
        const val HANDLE_HIDDEN_DROP = "hidden_cl_drop"

        // نوع الضلفة
        const val DOOR_HINGED = "hinged"
        const val DOOR_FLIP = "flip"

        fun assemblyOptions(): List<Pair<String, String>> = listOf(
            ASSEMBLY_SIDES to "جانبين كاملين",
            ASSEMBLY_BASE_FULL to "أرضي قاعدة كاملة + علوي جانبين"
        )

        fun handleOptions(): List<Pair<String, String>> = listOf(
            HANDLE_BUILT_IN to "مقبض بيلت ان",
            HANDLE_REGULAR to "مقبض عادي",
            HANDLE_HIDDEN_CHASSIS to "مقبض أرضي C/L علوي شاسية",
            HANDLE_HIDDEN_DROP to "مقبض أرضي C/L علوي ساقط"
        )

        fun doorTypeOptions(): List<Pair<String, String>> = listOf(
            DOOR_HINGED to "ضلفة مفصلي",
            DOOR_FLIP to "ضلفة قلاب"
        )
    }
}
