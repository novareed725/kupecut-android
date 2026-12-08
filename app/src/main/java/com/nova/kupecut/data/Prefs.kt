package com.nova.kupecut.data

import android.content.Context

/** إعدادات الواجهة اللي بتفضل محفوظة: آخر مشروع مفتوح ووقت آخر حفظ. */
object Prefs {
    private const val FILE = "ui_prefs"
    private const val KEY_LAST_PROJECT = "last_project_id"
    private const val KEY_LAST_SAVED = "last_saved_at"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun lastProjectId(ctx: Context): String = sp(ctx).getString(KEY_LAST_PROJECT, "") ?: ""

    fun setLastProjectId(ctx: Context, id: String) {
        sp(ctx).edit().putString(KEY_LAST_PROJECT, id).apply()
    }

    fun lastSavedAt(ctx: Context): Long = sp(ctx).getLong(KEY_LAST_SAVED, 0L)

    fun markSaved(ctx: Context) {
        sp(ctx).edit().putLong(KEY_LAST_SAVED, System.currentTimeMillis()).apply()
    }
}
