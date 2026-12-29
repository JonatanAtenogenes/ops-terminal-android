package com.opsterminal.app.data

import com.opsterminal.app.data.remote.OpsApi
import com.opsterminal.app.data.remote.createOpsApi
import com.opsterminal.app.data.remote.toDomain
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ReportApiTest {

    private val server = MockWebServer()
    private lateinit var api: OpsApi

    @Before
    fun setUp() {
        server.start()
        api = createOpsApi(server.url("/").toString(), apiKey = "test-key")
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `the report keeps the order and the ids of the API`() {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "project_summaries": [],
                  "tasks_today": [
                    { "project_id": "p1", "project_name": "ops-terminal", "task_id": "t1",
                      "task_title": "Report", "priority": "medium" }
                  ],
                  "tasks_overdue": [
                    { "project_id": "p2", "project_name": "financial-help", "task_id": "t2",
                      "task_title": "Transfers", "priority": "high", "days_late": 5 },
                    { "project_id": "p1", "project_name": "ops-terminal", "task_id": "t3",
                      "task_title": "Delete", "priority": "medium", "days_late": 1 }
                  ]
                }
                """.trimIndent(),
            ),
        )

        val report = runBlocking { ApiProjectsRepository(api).getReport() }

        assertEquals("/report", server.takeRequest().path)
        assertEquals(listOf("t2", "t3"), report.overdue.map { it.id })
        assertEquals(listOf(5, 1), report.overdue.map { it.daysLate })
        assertEquals("p1", report.today.single().projectId)
        assertEquals(0, report.today.single().daysLate)
    }

    @Test
    fun `the project status brings the on-time stats`() {
        server.enqueue(
            MockResponse().setBody(
                """
                {
                  "project": { "id": "p1", "name": "ops-terminal" },
                  "completed": 5, "pending": 5, "percentage": 50,
                  "on_time_percentage": 80, "average_delay_days": 1.5,
                  "current_streak": 5, "longest_streak": 5
                }
                """.trimIndent(),
            ),
        )

        val detail = runBlocking { api.getStatus("p1") }.toDomain(emptyList())

        assertEquals(80, detail.onTimePercentage)
        assertEquals(1.5, detail.averageDelayDays!!, 0.0)
    }
}