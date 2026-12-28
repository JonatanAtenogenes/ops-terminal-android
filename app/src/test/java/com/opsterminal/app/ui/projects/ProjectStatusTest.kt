package com.opsterminal.app.ui.projects

import com.opsterminal.app.data.FakeProjectsRepository
import com.opsterminal.app.domain.ProjectStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectStatusTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun ProjectsViewModel.loaded() = uiState.value as ProjectsUiState.Loaded

    private fun InactiveProjectsViewModel.projects() = state.value?.projects.orEmpty()

    @Test
    fun `a paused project leaves the list`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.setStatus("2", "Financial Help", ProjectStatus.Paused)
        advanceUntilIdle()

        assertEquals(listOf("1", "3"), viewModel.loaded().projects.map { it.id }.sorted())
        assertEquals(
            ProjectsMessage.StatusChanged("Financial Help", ProjectStatus.Paused),
            viewModel.loaded().message,
        )
    }

    @Test
    fun `a project that could not be paused stays in the list`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        repository.failing = true
        viewModel.setStatus("2", "Financial Help", ProjectStatus.Paused)
        advanceUntilIdle()

        assertEquals(3, viewModel.loaded().projects.size)
        assertEquals(ProjectsMessage.StatusFailed("Financial Help"), viewModel.loaded().message)
    }

    @Test
    fun `inactive projects show the paused ones first`() = runTest {
        val viewModel = InactiveProjectsViewModel(repository)

        viewModel.open()
        advanceUntilIdle()

        assertEquals(listOf("Home Server", "Bookshare"), viewModel.projects().map { it.name })
    }

    @Test
    fun `a restored project leaves the inactive list and notifies the main one`() = runTest {
        val viewModel = InactiveProjectsViewModel(repository)
        var isListNotified = false
        viewModel.open()
        advanceUntilIdle()

        viewModel.setStatus("10", ProjectStatus.Active) { isListNotified = true }
        assertEquals("10", viewModel.state.value?.changingId)
        advanceUntilIdle()

        assertEquals(listOf("Bookshare"), viewModel.projects().map { it.name })
        assertTrue(isListNotified)
        assertTrue(repository.getOverview().any { it.id == "10" })
    }

    @Test
    fun `a failed restore keeps the project and reports it`() = runTest {
        val viewModel = InactiveProjectsViewModel(repository)
        var isListNotified = false
        viewModel.open()
        advanceUntilIdle()

        repository.failing = true
        viewModel.setStatus("10", ProjectStatus.Active) { isListNotified = true }
        advanceUntilIdle()

        assertEquals(2, viewModel.projects().size)
        assertEquals("Home Server", viewModel.state.value?.failedName)
        assertFalse(isListNotified)
    }
}