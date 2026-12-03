package com.pocketdevstudio.app.data

import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val dao: ProjectDao) {
    fun observeProjects(): Flow<List<ProjectEntity>> = dao.getAll()

    fun getProject(id: Long): Flow<ProjectEntity?> = dao.getById(id)

    suspend fun addProject(name: String, path: String): Long =
        dao.insert(
            ProjectEntity(
                name = name,
                path = path,
                createdAt = System.currentTimeMillis()
            )
        )
}
