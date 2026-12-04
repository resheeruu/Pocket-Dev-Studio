package com.pocketdevstudio.app.ui.dashboard

import com.pocketdevstudio.app.data.FakeProjectDao
import com.pocketdevstudio.app.data.ProjectEntity
import com.pocketdevstudio.app.data.ProjectRepository
import kotlinx.coroutines.Dispatchers as CoroutinesDispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    @Before
    fun setUp() {
        CoroutinesDispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        CoroutinesDispatchers.resetMain()
    }

    @Test
    fun `projects state reflects repository contents`() = runTest {
        val seeded = listOf(
            ProjectEntity(id = 1, name = "alpha", path = "/a", createdAt = 1),
            ProjectEntity(id = 2, name = "beta", path = "/b", createdAt = 2)
        )
        val repository = ProjectRepository(FakeProjectDao(seeded))

        val viewModel = DashboardViewModel(repository)

        assertEquals(2, viewModel.projects.value.size)
        assertEquals("alpha", viewModel.projects.value[0].name)
    }

    @Test
    fun `projects state starts empty when repository is empty`() = runTest {
        val repository = ProjectRepository(FakeProjectDao())

        val viewModel = DashboardViewModel(repository)

        assertEquals(0, viewModel.projects.value.size)
    }
}
