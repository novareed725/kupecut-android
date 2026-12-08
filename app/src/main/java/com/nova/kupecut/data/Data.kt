package com.nova.kupecut.data

import android.content.Context
import com.nova.kupecut.model.Project
import java.util.UUID

/** مخزن المشاريع في الذاكرة + الحفظ على الجهاز. */
object Data {

    private var loaded = false
    val projects: MutableList<Project> = mutableListOf()

    fun ensure(ctx: Context) {
        if (loaded) return
        projects.clear()
        projects.addAll(ProjectStore.load(ctx))
        loaded = true
    }

    fun save(ctx: Context) {
        ProjectStore.save(ctx, projects)
        Prefs.markSaved(ctx)
    }

    /** نسخ وحدة جوه نفس المشروع، بعد الوحدة الأصلية، ومن غير علامات القطع. */
    fun duplicateUnit(ctx: Context, projectId: String, index: Int): Int {
        val p = project(projectId) ?: return -1
        if (index !in p.units.indices) return -1
        val copy = p.units[index].copy(cutMarks = mutableMapOf())
        p.units.add(index + 1, copy)
        p.updatedAt = System.currentTimeMillis()
        save(ctx)
        return index + 1
    }

    fun project(id: String): Project? = projects.firstOrNull { it.id == id }

    fun newProject(name: String, client: String, description: String): Project {
        val now = System.currentTimeMillis()
        val p = Project(
            id = UUID.randomUUID().toString(),
            name = name,
            client = client,
            description = description,
            createdAt = now,
            updatedAt = now
        )
        projects.add(0, p)
        return p
    }

    fun deleteProject(id: String) {
        projects.removeAll { it.id == id }
    }

    fun totalUnits(): Int = projects.sumOf { it.units.size }
}
