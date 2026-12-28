package com.opsterminal.app.data

import com.opsterminal.app.data.remote.createOpsApi
import com.opsterminal.app.domain.ProjectNameTakenException
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class CreateProjectTest {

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
    fun `a project with only a name leaves the other fields out`() {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":"p1","name":"job-tracker"}"""))

        runBlocking { repository.createProject("job-tracker", description = null, dueDate = null) }

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/projects", request.path)
        assertEquals("""{"name":"job-tracker"}""", request.body.readUtf8())
    }

    @Test
    fun `a name in use is reported as such`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(409)
                .setBody("""{"error":{"code":"PROJECT_NAME_TAKEN","message":"Already exists."}}"""),
        )

        assertThrows(ProjectNameTakenException::class.java) {
            runBlocking { repository.createProject("job-tracker", description = null, dueDate = null) }
        }
    }
}