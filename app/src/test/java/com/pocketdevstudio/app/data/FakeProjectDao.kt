package com.pocketdevstudio.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeProjectDao(initial: List<ProjectEntity> = emptyList()) : ProjectDao {
    private val state = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun getAll(): Flow<List<ProjectEntity>> = state

    override suspend fun insert(project: ProjectEntity): Long {
        val assigned = nextId++
        state.value = state.value + project.copy(id = assigned)
        return assigned
    }
}
