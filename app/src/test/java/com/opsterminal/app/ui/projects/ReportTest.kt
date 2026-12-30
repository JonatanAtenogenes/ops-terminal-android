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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ReportTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun addTasks() {
        val today = LocalDate.now()
        repository.createTask("2", "Late task", "high", today.minusDays(3))
        repository.createTask("2", "Task for today", "medium", today)
        repository.createTask("2", "Task for later", "high", today.plusDays(3))
    }

    private fun ReportViewModel.overdue() = state.value?.report?.overdue.orEmpty().map { it.title }

    private fun ReportViewModel.dueToday() = state.value?.report?.today.orEmpty().map { it.title }

    @Test
    fun `the report separates overdue tasks from the ones due today`() = runTest {
        addTasks()
        val viewModel = ReportViewModel(repository)

        viewModel.open()
        advanceUntilIdle()

        assertEquals(listOf("Late task"), viewModel.overdue())
        assertEquals(listOf("Task for today"), viewModel.dueToday())
    }

    @Test
    fun `a completed task leaves the report and notifies the list`() = runTest {
        addTasks()
        val viewModel = ReportViewModel(repository)
        var isListNotified = false
        viewModel.open()
        advanceUntilIdle()

        val taskId = viewModel.state.value!!.report!!.overdue.first().id
        viewModel.completeTask(taskId) { isListNotified = true }
        assertEquals(taskId, viewModel.state.value?.completingTaskId)
        advanceUntilIdle()

        assertTrue(viewModel.overdue().isEmpty())
        assertEquals(listOf("Task for today"), viewModel.dueToday())
        assertEquals(ReportMessage.TaskCompleted("Late task"), viewModel.state.value?.message)
        assertTrue(isListNotified)
    }

    @Test
    fun `a task that could not be completed stays in the report`() = runTest {
        addTasks()
        val viewModel = ReportViewModel(repository)
        var isListNotified = false
        viewModel.open()
        advanceUntilIdle()

        repository.failing = true
        viewModel.completeTask(viewModel.state.value!!.report!!.overdue.first().id) { isListNotified = true }
        advanceUntilIdle()

        assertEquals(listOf("Late task"), viewModel.overdue())
        assertEquals(ReportMessage.TaskFailed("Late task"), viewModel.state.value?.message)
        assertFalse(isListNotified)
    }

    @Test
    fun `a failed load can be retried`() = runTest {
        addTasks()
        val viewModel = ReportViewModel(repository)

        repository.failing = true
        viewModel.open()
        advanceUntilIdle()
        assertEquals(true, viewModel.state.value?.hasFailed)

        repository.failing = false
        viewModel.open()
        advanceUntilIdle()
        assertEquals(false, viewModel.state.value?.hasFailed)
        assertEquals(listOf("Late task"), viewModel.overdue())
    }

    @Test
    fun `the on-time text mentions the delay only when there was one`() {
        assertEquals("on time: 100%", onTimeText(100, null))
        assertEquals("on time: 50%, 1 day late on average when delayed", onTimeText(50, 1.0))
        assertEquals("on time: 80%, 1.5 days late on average when delayed", onTimeText(80, 1.5))
    }
}