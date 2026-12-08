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
    var doorType: String = "hinged",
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
    val thickness: Double? = null
)
