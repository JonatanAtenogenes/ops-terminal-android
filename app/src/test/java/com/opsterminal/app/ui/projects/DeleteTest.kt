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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeleteTest {

    private val repository = FakeProjectsRepository()

    @Before
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun ProjectDetailViewModel.taskIds() =
        state.value?.detail?.tasks.orEmpty().map { it.id }

    private fun InactiveProjectsViewModel.names() =
        state.value?.projects.orEmpty().map { it.name }

    @Test
    fun `a deleted task leaves the detail and notifies the list`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        var isListNotified = false
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()

        viewModel.deleteTask("t1") { isListNotified = true }
        assertEquals("t1", viewModel.state.value?.busyTaskId)
        advanceUntilIdle()

        assertEquals(listOf("t2"), viewModel.taskIds())
        assertNull(viewModel.state.value?.busyTaskId)
        assertEquals(
            DetailMessage.TaskDeleted("Firestore to Room sync"),
            viewModel.state.value?.message,
        )
        assertTrue(isListNotified)
    }

    @Test
    fun `a task that could not be deleted stays in the detail`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        var isListNotified = false
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()

        repository.failing = true
        viewModel.deleteTask("t1") { isListNotified = true }
        advanceUntilIdle()

        assertEquals(listOf("t1", "t2"), viewModel.taskIds())
        assertEquals(
            DetailMessage.DeleteFailed("Firestore to Room sync"),
            viewModel.state.value?.message,
        )
        assertFalse(isListNotified)
    }

    @Test
    fun `a task cannot be deleted while another one is being completed`() = runTest {
        val viewModel = ProjectDetailViewModel(repository)
        viewModel.open("2", "Financial Help")
        advanceUntilIdle()

        viewModel.completeTask("t1") {}
        viewModel.deleteTask("t2") {}
        advanceUntilIdle()

        assertTrue("t2" in viewModel.taskIds())
    }

    @Test
    fun `a deleted project leaves the inactive list`() = runTest {
        val viewModel = InactiveProjectsViewModel(repository)
        viewModel.open()
        advanceUntilIdle()

        viewModel.delete("10")
        advanceUntilIdle()

        assertEquals(listOf("Bookshare"), viewModel.names())
        assertEquals(listOf("11"), repository.getInactiveProjects().map { it.id })
    }

    @Test
    fun `a project that could not be deleted stays and is reported`() = runTest {
        val viewModel = InactiveProjectsViewModel(repository)
        viewModel.open()
        advanceUntilIdle()

        repository.failing = true
        viewModel.delete("10")
        advanceUntilIdle()

        assertEquals(listOf("Home Server", "Bookshare"), viewModel.names())
        assertEquals("Home Server", viewModel.state.value?.failedName)
    }
}