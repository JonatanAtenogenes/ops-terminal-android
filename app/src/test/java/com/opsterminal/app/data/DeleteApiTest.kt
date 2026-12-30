package com.opsterminal.app.data

import com.opsterminal.app.data.remote.ApiException
import com.opsterminal.app.data.remote.createOpsApi
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class DeleteApiTest {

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

    private fun enqueueError(status: Int, code: String) {
        server.enqueue(
            MockResponse()
                .setResponseCode(status)
                .setBody("""{"error":{"code":"$code","message":"Something happened."}}"""),
        )
    }

    // The API answers 204, with no body to read
    @Test
    fun `deleting calls the right routes`() {
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setResponseCode(204))

        runBlocking {
            repository.deleteTask("t1")
            repository.deleteProject("p1")
        }

        assertEquals("DELETE /tasks/t1 HTTP/1.1", server.takeRequest().requestLine)
        assertEquals("DELETE /projects/p1 HTTP/1.1", server.takeRequest().requestLine)
    }

    @Test
    fun `something already deleted counts as deleted`() {
        enqueueError(404, "TASK_NOT_FOUND")
        enqueueError(404, "PROJECT_NOT_FOUND")

        runBlocking {
            repository.deleteTask("t1")
            repository.deleteProject("p1")
        }

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `any other error is reported`() {
        enqueueError(500, "INTERNAL_ERROR")

        assertThrows(ApiException::class.java) {
            runBlocking { repository.deleteTask("t1") }
        }
    }
}