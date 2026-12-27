package com.opsterminal.app.ui.projects

import com.opsterminal.app.data.FakeProjectsRepository
import com.opsterminal.app.domain.TaskStatus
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
class ProjectDetailViewModelTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun ProjectDetailViewModel.current() = checkNotNull(state.value)

    private fun ProjectDetailViewModel.tasks() = current().detail?.tasks.orEmpty()

    private fun ProjectDetailViewModel.taskStatus(id: String) = tasks().first { it.id == id }.status

    @Test
    fun `opening a project shows its name and then its tasks`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)

        viewModel.open("2", "Financial Help")
        assertEquals("Financial Help", viewModel.current().name)
        assertNull(viewModel.current().detail)
        advanceUntilIdle()

        assertEquals(2, viewModel.tasks().size)
    }

    @Test
    fun `a failed load can be retried`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        repository.failing = true
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()
        assertTrue(viewModel.current().hasFailed)

        repository.failing = false
        viewModel.retry()
        advanceUntilIdle()

        assertFalse(viewModel.current().hasFailed)
        assertEquals(2, viewModel.tasks().size)
    }

    @Test
    fun `a late response does not reopen a closed project`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)

        viewModel.open("2", "Financial Help")
        viewModel.close()
        advanceUntilIdle()

        assertNull(viewModel.state.value)
    }

    @Test
    fun `completing a task updates it and notifies the list`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        var isListNotified = false
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()

        viewModel.completeTask("t1") { isListNotified = true }
        assertEquals("t1", viewModel.current().completingTaskId)
        advanceUntilIdle()

        assertEquals(TaskStatus.Done, viewModel.taskStatus("t1"))
        assertEquals(1, viewModel.current().detail?.completed)
        assertNull(viewModel.current().completingTaskId)
        assertEquals(DetailMessage.TaskCompleted("Firestore to Room sync"), viewModel.current().message)
        assertTrue(isListNotified)
    }

    @Test
    fun `a failed completion keeps the task pending and reports it`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        var isListNotified = false
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()

        repository.failing = true
        viewModel.completeTask("t1") { isListNotified = true }
        advanceUntilIdle()

        assertEquals(TaskStatus.Todo, viewModel.taskStatus("t1"))
        assertNull(viewModel.current().completingTaskId)
        assertEquals(DetailMessage.TaskFailed("Firestore to Room sync"), viewModel.current().message)
        assertFalse(isListNotified)
    }

    @Test
    fun `a new task is saved, shown and notified to the list`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        val dueDate = LocalDate.of(2026, 12, 30)
        var isListNotified = false
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()

        viewModel.openTaskForm()
        viewModel.saveTask("  Dashboard ", "low", dueDate) { isListNotified = true }
        assertEquals(true, viewModel.current().taskForm?.isSaving)
        advanceUntilIdle()

        val task = viewModel.tasks().last()
        assertEquals("Dashboard", task.title)
        assertEquals("low", task.priority)
        assertEquals(dueDate, task.dueDate)
        assertNull(viewModel.current().taskForm)
        assertEquals(DetailMessage.TaskAdded("Dashboard"), viewModel.current().message)
        assertTrue(isListNotified)
    }

    @Test
    fun `a failed save keeps the task form open`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()

        viewModel.openTaskForm()
        repository.failing = true
        viewModel.saveTask("Dashboard", "medium", null) {}
        advanceUntilIdle()

        assertEquals(TaskFormState(hasFailed = true), viewModel.current().taskForm)
        assertEquals(2, viewModel.tasks().size)
    }

    @Test
    fun `a task without a title is not saved`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()

        viewModel.openTaskForm()
        viewModel.saveTask("   ", "medium", null) {}
        advanceUntilIdle()

        assertEquals(TaskFormState(), viewModel.current().taskForm)
        assertEquals(2, viewModel.tasks().size)
    }
}