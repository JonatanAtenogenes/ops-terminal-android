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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectFormTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun ProjectsViewModel.loaded() = uiState.value as ProjectsUiState.Loaded

    @Test
    fun `a new project goes to the top of the list`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.openProjectForm()
        viewModel.saveProject("  job-tracker ", "", null)
        assertEquals(true, viewModel.projectForm.value?.isSaving)
        advanceUntilIdle()

        assertNull(viewModel.projectForm.value)
        assertEquals("job-tracker", viewModel.loaded().projects.first().name)
        assertEquals(ProjectsMessage.ProjectAdded("job-tracker"), viewModel.loaded().message)
    }

    @Test
    fun `a name in use keeps the form open and says why`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.openProjectForm()
        viewModel.saveProject("SoundPulse", "", null)
        advanceUntilIdle()

        assertEquals(ProjectFormState(error = ProjectFormError.NameTaken), viewModel.projectForm.value)
        assertEquals(3, viewModel.loaded().projects.size)
    }

    @Test
    fun `a failed save keeps the project form open`() = runTest {
        val viewModel = ProjectsViewModel(repository)
        advanceUntilIdle()

        viewModel.openProjectForm()
        repository.failing = true
        viewModel.saveProject("job-tracker", "", null)
        advanceUntilIdle()

        assertEquals(ProjectFormState(error = ProjectFormError.Failed), viewModel.projectForm.value)
    }
}