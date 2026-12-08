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

    fun save(ctx: Context) = ProjectStore.save(ctx, projects)

    fun project(id: String): Project? = projects.firstOrNull { it.id == id }

    fun newProject(name: String, client: String, description: String): Project {
        val p = Project(
            id = UUID.randomUUID().toString(),
            name = name,
            client = client,
            description = description,
            createdAt = System.currentTimeMillis()
        )
        projects.add(0, p)
        return p
    }

    fun deleteProject(id: String) {
        projects.removeAll { it.id == id }
    }

    fun totalUnits(): Int = projects.sumOf { it.units.size }
}
