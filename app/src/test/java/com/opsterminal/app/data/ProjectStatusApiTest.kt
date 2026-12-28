package com.opsterminal.app.data

import com.opsterminal.app.data.remote.createOpsApi
import com.opsterminal.app.domain.ProjectStatus
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ProjectStatusApiTest {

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
    fun `active projects are left out and paused ones go first`() {
        server.enqueue(
            MockResponse().setBody(
                """
                [
                  { "id": "1", "name": "bookshare", "status": "archived" },
                  { "id": "2", "name": "ops-terminal", "status": "active" },
                  { "id": "3", "name": "home-server", "status": "paused", "next_step": "Go rewrite" }
                ]
                """.trimIndent(),
            ),
        )

        val projects = runBlocking { repository.getInactiveProjects() }

        assertEquals("/projects", server.takeRequest().path)
        assertEquals(listOf("home-server", "bookshare"), projects.map { it.name })
        assertEquals("Go rewrite", projects.first().nextStep)
    }

    @Test
    fun `changing the status sends the value the API expects`() {
        server.enqueue(MockResponse().setBody("""{"id":"p1","name":"home-server","status":"paused"}"""))

        runBlocking { repository.setStatus("p1", ProjectStatus.Paused) }

        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/projects/p1/status", request.path)
        assertEquals("""{"status":"paused"}""", request.body.readUtf8())
    }
}