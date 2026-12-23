package com.opsterminal.app.ui.projects

import com.opsterminal.app.data.FakeProjectsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectsViewModelTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun ProjectsViewModel.loaded() = uiState.value as ProjectsUiState.Loaded

    @Test
    fun `shows the most neglected project first`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        assertEquals(ProjectsUiState.Loading, viewModel.uiState.value)

        advanceUntilIdle()

        assertEquals("Financial Help", viewModel.loaded().projects.first().name)
    }

    @Test
    fun `a check-in moves the project off the top and confirms it`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.checkIn("2")
        assertEquals("2", viewModel.loaded().checkingInId)
        advanceUntilIdle()

        val state = viewModel.loaded()
        assertEquals("Financial Help", state.projects.last().name)
        assertTrue(state.projects.last().checkedInToday)
        assertEquals(ProjectsMessage.CheckInLogged("Financial Help"), state.message)
    }

    @Test
    fun `a failed load can be retried`() = runTest {
        repository.failing = true
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()
        assertEquals(ProjectsUiState.Error, viewModel.uiState.value)

        repository.failing = false
        viewModel.load()
        advanceUntilIdle()

        assertEquals(3, viewModel.loaded().projects.size)
    }

    @Test
    fun `a failed check-in keeps the list and reports it`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()
        val before = viewModel.loaded().projects

        repository.failing = true
        viewModel.checkIn("2")
        advanceUntilIdle()

        assertEquals(before, viewModel.loaded().projects)
        assertEquals(ProjectsMessage.CheckInFailed("Financial Help"), viewModel.loaded().message)
    }
}