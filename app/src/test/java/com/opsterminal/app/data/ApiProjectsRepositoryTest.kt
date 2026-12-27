package com.opsterminal.app.data

import com.opsterminal.app.data.remote.ApiException
import com.opsterminal.app.data.remote.createOpsApi
import com.opsterminal.app.domain.TaskStatus
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class ApiProjectsRepositoryTest {

    private val server = MockWebServer()
    private lateinit var repository: ApiProjectsRepository

    @Before
    fun setUp() {
        server.start()
        repository = ApiProjectsRepository(createOpsApi(server.url("/").toString(), apiKey = "test-key"))
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `the detail combines the status and the tasks`() {
        // The two requests run in parallel, so they are answered by path and not by order
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when (request.path) {
                "/projects/p1/status" -> MockResponse().setBody(STATUS)
                "/projects/p1/tasks" -> MockResponse().setBody(TASKS)
                else -> MockResponse().setResponseCode(404)
            }
        }

        val detail = runBlocking { repository.getDetail("p1") }

        assertEquals("Conflict screen", detail.nextStep)
        assertEquals(50, detail.percentage)
        assertEquals(8, detail.longestStreak)
        assertEquals(listOf(TaskStatus.Done, TaskStatus.InProgress), detail.tasks.map { it.status })
        assertEquals(LocalDate.of(2026, 12, 30), detail.tasks[1].dueDate)
    }

    @Test
    fun `a new task sends its due date as a calendar day`() {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":"t1"}"""))

        runBlocking { repository.createTask("p1", "Dashboard", "high", LocalDate.of(2026, 12, 30)) }

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/projects/p1/tasks", request.path)
        assertEquals(
            """{"title":"Dashboard","priority":"high","due_date":"2026-12-30"}""",
            request.body.readUtf8(),
        )
    }

    @Test
    fun `a new task without a due date leaves the field out`() {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":"t1"}"""))

        runBlocking { repository.createTask("p1", "Dashboard", "medium", null) }

        assertEquals("""{"title":"Dashboard","priority":"medium"}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun `completing a task that is already done counts as success`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(409)
                .setBody("""{"error":{"code":"TASK_ALREADY_DONE","message":"Already done."}}"""),
        )

        runBlocking { repository.completeTask("t1") }

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/tasks/t1/complete", request.path)
    }

    @Test
    fun `any other error while completing a task is reported`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setBody("""{"error":{"code":"TASK_NOT_FOUND","message":"Task not found."}}"""),
        )

        val error = assertThrows(ApiException::class.java) {
            runBlocking { repository.completeTask("t1") }
        }

        assertEquals("TASK_NOT_FOUND", error.code)
    }

    private companion object {
        val STATUS = """
            {
              "project": { "id": "p1", "name": "Financial Help", "next_step": "Conflict screen" },
              "completed": 1,
              "pending": 1,
              "percentage": 50,
              "on_time_percentage": null,
              "average_delay_days": null,
              "current_streak": 0,
              "longest_streak": 8
            }
        """.trimIndent()

        val TASKS = """
            [
              { "id": "t1", "title": "Room to Firestore", "status": "done", "priority": "high", "due_date": null },
              { "id": "t2", "title": "Firestore to Room", "status": "in_progress", "priority": "high", "due_date": "2026-12-30" }
            ]
        """.trimIndent()
    }
}