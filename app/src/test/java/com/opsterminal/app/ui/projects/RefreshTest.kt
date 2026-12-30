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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class RefreshTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun ProjectsViewModel.loaded() = uiState.value as ProjectsUiState.Loaded

    @Test
    fun `pulling the list shows the progress and the changes made outside`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()
        repository.setNextStep("2", "Changed elsewhere")

        viewModel.pullToRefresh()
        assertTrue(viewModel.isRefreshing.value)
        advanceUntilIdle()

        assertFalse(viewModel.isRefreshing.value)
        assertEquals("Changed elsewhere", viewModel.loaded().projects.first { it.id == "2" }.nextStep)
    }

    @Test
    fun `a refresh that works clears the warning of a failed one`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        repository.failing = true
        viewModel.pullToRefresh()
        advanceUntilIdle()
        assertFalse(viewModel.isRefreshing.value)
        assertEquals(ProjectsMessage.RefreshFailed, viewModel.loaded().message)

        repository.failing = false
        viewModel.reload()
        advanceUntilIdle()
        assertNull(viewModel.loaded().message)
    }

    @Test
    fun `a reload keeps the message of what was just saved`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()
        viewModel.setStatus("1", "SoundPulse", ProjectStatus.Paused)
        advanceUntilIdle()

        viewModel.reload()
        advanceUntilIdle()

        assertEquals(
            ProjectsMessage.StatusChanged("SoundPulse", ProjectStatus.Paused),
            viewModel.loaded().message,
        )
    }

    @Test
    fun `the form starts with the text of the detail, not the one of the list`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()
        repository.setNextStep("2", "Changed elsewhere")

        viewModel.openForm("2", repository.getDetail("2"))

        assertEquals("Changed elsewhere", viewModel.form.value?.project?.nextStep)
    }

    @Test
    fun `a failed pull keeps the detail and says so`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()
        val before = viewModel.state.value?.detail

        repository.failing = true
        viewModel.pullToRefresh()
        assertEquals(true, viewModel.state.value?.isRefreshing)
        advanceUntilIdle()

        assertEquals(before, viewModel.state.value?.detail)
        assertEquals(false, viewModel.state.value?.isRefreshing)
        assertEquals(DetailMessage.RefreshFailed, viewModel.state.value?.message)
    }

    @Test
    fun `pulling the report brings new tasks`() = runTest {
        val viewModel = ReportViewModel(repository)
        viewModel.open()
        advanceUntilIdle()
        repository.createTask("2", "Task for today", "medium", LocalDate.now())

        viewModel.pullToRefresh()
        advanceUntilIdle()

        assertEquals(listOf("Task for today"), viewModel.state.value?.report?.today?.map { it.title })
        assertEquals(false, viewModel.state.value?.isRefreshing)
    }

    @Test
    fun `a failed pull keeps the inactive projects and says so`() = runTest {
        val viewModel = InactiveProjectsViewModel(repository)
        viewModel.open()
        advanceUntilIdle()

        repository.failing = true
        viewModel.pullToRefresh()
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value?.projects?.size)
        assertEquals(true, viewModel.state.value?.hasRefreshFailed)
        assertEquals(false, viewModel.state.value?.isRefreshing)
    }
}