package com.pocketdevstudio.app.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectRepositoryTest {
    @Test
    fun `observeProjects returns empty list when no projects exist`() = runTest {
        val repository = ProjectRepository(FakeProjectDao())

        val projects = repository.observeProjects().first()

        assertTrue(projects.isEmpty())
    }

    @Test
    fun `addProject persists project with generated id and timestamp`() = runTest {
        val repository = ProjectRepository(FakeProjectDao())

        val id = repository.addProject(name = "demo", path = "/storage/demo")
        val projects = repository.observeProjects().first()

        assertEquals(1, projects.size)
        assertEquals(id, projects[0].id)
        assertEquals("demo", projects[0].name)
        assertEquals("/storage/demo", projects[0].path)
        assertTrue(projects[0].createdAt > 0)
    }
}
