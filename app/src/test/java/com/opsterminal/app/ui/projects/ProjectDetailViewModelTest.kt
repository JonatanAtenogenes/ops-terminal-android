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

@OptIn(ExperimentalCoroutinesApi::class)
class ProjectDetailViewModelTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun ProjectDetailViewModel.current() = checkNotNull(state.value)

    private fun ProjectDetailViewModel.taskStatus(id: String) =
        current().detail?.tasks?.first { it.id == id }?.status

    @Test
    fun `opening a project shows its name and then its tasks`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)

        viewModel.open("2", "Financial Help")
        assertEquals("Financial Help", viewModel.current().name)
        assertNull(viewModel.current().detail)
        advanceUntilIdle()

        assertEquals(2, viewModel.current().detail?.tasks?.size)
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
        assertEquals(2, viewModel.current().detail?.tasks?.size)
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
}