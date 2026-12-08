package com.nova.kupecut.model

/**
 * وحدة واحدة جوه مشروع. الحقول دي هي اللي بتظهر في نافذة «إنشاء وحدة جديدة»
 * في الموقع (الحقول المشتركة + الحقول الخاصة بالنوع)، والنسخة الأولى بتفعّل
 * اللي الأنواع الخمسة بس بتستخدمه.
 */
data class UnitSpec(
    var type: String = "ground",
    var copies: Int = 1,
    var width: Double = 0.0,
    var height: Double = 0.0,
    var depth: Double = 0.0,
    var shelfCount: Int = 0,
    var doorCount: Int = 0,
    var fixedPart: Double = 0.0,
    var drawerCount: Int = 0,
    var drawerHeight: Double = 0.0,
    /** ارتفاعات الأجهزة (§١٧) وارتفاع القلاب (§١٨) — افتراضي صفر زي الموقع. */
    var ovenHeight: Double = 0.0,
    var microwaveHeight: Double = 0.0,
    var ventHeight: Double = 0.0,
    var flipHeight: Double = 0.0,
    /** أركان (§٢٠): العرض ٢ والعمق ٢ وعدد رفوف ٢. */
    var width2: Double = 0.0,
    var depth2: Double = 0.0,
    var shelfCount2: Int = 0,
    /** تقسيم الدولاب (§١٩): أعماق وارتفاعات القواطع، وحدات الأدراج، عرض الفيلر، والأرفف الصغيرة/الكبيرة. */
    var verticalCutDepth: Double = 0.0,
    var horizontalCutDepth: Double = 0.0,
    var drawerUnitCount: Int = 0,
    var fillerWidth: Double = 0.0,
    var verticalPartitionDepth: Double = 0.0,
    var verticalPartitionHeight: Double = 0.0,
    var horizontalPartitionDepth: Double = 0.0,
    var smallShelfWidth: Double = 0.0,
    var smallShelfCount: Int = 0,
    var largeShelfCount: Int = 0,
    var upperDoorHeight: Double = 0.0,
    /** §٢٢.٣ و§٢٢.٤: طول التاندوم وأوجه الأدراج المخصصة وطول وخصم المجرى. */
    var tandemLength: Double = 50.0,
    var faceHeight1: Double = 20.0,
    var faceHeight2: Double = 20.0,
    var faceHeight3: Double = 20.0,
    var slideLength: Double = 50.0,
    var slideWidthDeduction: Double = 0.0,
    var doorType: String = "hinged",
    /** أنواع الألواح (§٣.٣): شاسيه · ضلف · ضهر. الفاضي = «أساسي» أوتوماتيك. */
    var chassisBoardType: String = "basic",
    var doorBoardType: String = "basic",
    var backBoardType: String = "basic",
    /**
     * السمك المحفوظ في الوحدة وقت إنشائها (مم). تغيير الإعدادات مابيغيّرهوش،
     * وزرار «تحديث الإعدادات» هو اللي بيطبّق الإعداد الحالي. null = استخدم الإعداد الحالي.
     */
    var boardThicknessMm: Double? = null,
    /**
     * حوض بين المرايات العلوية — بيظهر في الرسم بس، ومش بيدخل في حساب القطع.
     * أرضية لنوعي «وحدة حوض» و«وحدة حوض ثابت» لما معادلاتهم توصل.
     */
    var hasSink: Boolean = false,
    /** علامة «اتقطعت» لكل جزء في قائمة الأجزاء (مفتاح = ترتيب الجزء). */
    var cutMarks: MutableMap<Int, Boolean> = mutableMapOf()
)

/** مشروع: اسم + عميل + وصف + وحداته. */
data class Project(
    var id: String = "",
    var name: String = "",
    var client: String = "",
    var description: String = "",
    var createdAt: Long = 0L,
    var updatedAt: Long = 0L,
    /** حالة المشروع: new جديد · cutting بيتقطّع · cut اتقطع · delivered اتسلم */
    var status: String = "new",
    var units: MutableList<UnitSpec> = mutableListOf()
)

/**
 * جزء واحد في قائمة الأجزاء.
 * width/height زي ما الموقع بيعرضهم: العرض والارتفاع بالسنتيمتر.
 */
data class Part(
    val name: String,
    val width: Double,
    val height: Double,
    val qty: Int,
    val edge: String = "",
    /** سمك القطعة لو الحساب رجّعه (ظهر / مراية خلفية / قاع درج). null = مفيش سمك معروف، ومش بنخترع واحد. */
    val thickness: Double? = null,
    /** نوع الوحدة اللي القطعة دي طالعة منه — محتاجينه لجدول استثناءات الشريط. */
    val type: String = ""
)
