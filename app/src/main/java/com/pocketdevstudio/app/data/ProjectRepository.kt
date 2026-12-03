package com.pocketdevstudio.app.data

import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val dao: ProjectDao) {
    fun observeProjects(): Flow<List<ProjectEntity>> = dao.getAll()

    suspend fun addProject(name: String, path: String): Long =
        dao.insert(
            ProjectEntity(
                name = name,
                path = path,
                createdAt = System.currentTimeMillis()
            )
        )
}
