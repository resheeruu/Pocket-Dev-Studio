package com.pocketdevstudio.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeProjectDao(initial: List<ProjectEntity> = emptyList()) : ProjectDao {
    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun getAll(): Flow<List<ProjectEntity>> = state

    override fun getById(id: Long): Flow<ProjectEntity?> = state.map { list ->
        list.find { it.id == id }
    }

    override suspend fun insert(project: ProjectEntity): Long {
        val assigned = nextId++
        state.value = state.value + project.copy(id = assigned)
        return assigned
    }
}
