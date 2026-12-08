package com.nova.kupecut.data

/** حالات المشروع زي ما الاتفاق: جديد · بيتقطّع · اتقطع · اتسلم. */
object ProjectStatus {
    const val NEW = "new"
    const val CUTTING = "cutting"
    const val CUT = "cut"
    const val DELIVERED = "delivered"

    val all: List<Pair<String, String>> = listOf(
        NEW to "جديد",
        CUTTING to "بيتقطّع",
        CUT to "اتقطع",
        DELIVERED to "اتسلم"
    )

    fun label(key: String): String = all.firstOrNull { it.first == key }?.second ?: "جديد"
}
