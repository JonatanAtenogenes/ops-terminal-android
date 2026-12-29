package com.opsterminal.app.ui.projects

import com.opsterminal.app.data.FakeProjectsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectsViewModelTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun ProjectsViewModel.loaded() = uiState.value as ProjectsUiState.Loaded

    private fun ProjectsViewModel.project(id: String) = loaded().projects.first { it.id == id }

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

    @Test
    fun `a refresh shows changes made outside the screen`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        repository.checkIn("2")
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals("Financial Help", viewModel.loaded().projects.last().name)
    }

    @Test
    fun `a failed refresh keeps the list on screen and says so`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()
        val before = viewModel.loaded().projects

        repository.failing = true
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(before, viewModel.loaded().projects)
        assertEquals(ProjectsMessage.RefreshFailed, viewModel.loaded().message)
    }

    @Test
    fun `a refresh does not overwrite a check-in in progress`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.refresh()
        viewModel.checkIn("2")
        // The refresh has finished by now, the check-in has not
        advanceTimeBy(700.milliseconds)

        assertEquals("2", viewModel.loaded().checkingInId)
    }

    @Test
    fun `saving the form logs the note and the next step`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.openForm("2")
        viewModel.saveForm(note = " First sync works ", nextStep = "Conflict screen", logCheckIn = true)
        advanceUntilIdle()

        assertNull(viewModel.form.value)
        assertEquals("First sync works", repository.notes["2"])
        assertTrue(viewModel.project("2").checkedInToday)
        assertEquals("Conflict screen", viewModel.project("2").nextStep)
        assertEquals(ProjectsMessage.CheckInLogged("Financial Help"), viewModel.loaded().message)
    }

    @Test
    fun `saving only the next step does not log a check-in`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.openForm("2")
        // Blank text clears the next step
        viewModel.saveForm(note = "", nextStep = "  ", logCheckIn = false)
        advanceUntilIdle()

        assertFalse(viewModel.project("2").checkedInToday)
        assertNull(viewModel.project("2").nextStep)
        assertEquals(ProjectsMessage.NextStepSaved("Financial Help"), viewModel.loaded().message)
    }

    @Test
    fun `a failed save keeps the form open`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.openForm("2")
        repository.failing = true
        viewModel.saveForm(note = "First sync works", nextStep = "Conflict screen", logCheckIn = true)
        advanceUntilIdle()

        val form = viewModel.form.value
        assertEquals("2", form?.project?.id)
        assertEquals(true, form?.hasFailed)
        assertEquals(false, form?.isSaving)
    }
}