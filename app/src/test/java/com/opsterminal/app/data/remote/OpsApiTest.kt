package com.opsterminal.app.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class OpsApiTest {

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
    fun `sends the API key and the device time zone`() {
        server.enqueue(MockResponse().setBody("[]"))

        runBlocking { api.getOverview() }

        val request = server.takeRequest()
        assertEquals("/projects/overview", request.path)
        assertEquals("test-key", request.getHeader("X-API-Key"))
        assertEquals(ZoneId.systemDefault().id, request.getHeader("X-Timezone"))
    }

    @Test
    fun `a check-in without a note sends an empty object`() {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":"c1"}"""))

        runBlocking { api.checkIn("p1", CheckInRequest()) }

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/projects/p1/check-ins", request.path)
        assertEquals("{}", request.body.readUtf8())
    }

    @Test
    fun `a check-in with a note sends it`() {
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"id":"c1"}"""))

        runBlocking { api.checkIn("p1", CheckInRequest("First sync works")) }

        assertEquals("""{"note":"First sync works"}""", server.takeRequest().body.readUtf8())
    }

    @Test
    fun `clearing the next step sends an explicit null`() {
        server.enqueue(MockResponse().setBody("""{"id":"p1"}"""))

        runBlocking { api.setNextStep("p1", NextStepRequest(null)) }

        val request = server.takeRequest()
        assertEquals("PATCH", request.method)
        assertEquals("/projects/p1/next-step", request.path)
        assertEquals("""{"next_step":null}""", request.body.readUtf8())
    }

    @Test
    fun `maps the overview to the domain model`() {
        server.enqueue(MockResponse().setBody(OVERVIEW))

        val projects = runBlocking { api.getOverview() }.map { it.toDomain() }

        assertNull(projects[0].lastCheckIn)
        assertNull(projects[0].nextStep)
        assertEquals("SoundPulse", projects[1].name)
        assertEquals(3, projects[1].currentStreak)
        assertEquals(LocalDate.of(2026, 12, 23), projects[1].lastCheckIn)
        assertEquals("tap a track to play it", projects[1].nextStep)
    }

    @Test
    fun `turns an API error into an exception with its code`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"error":{"code":"UNAUTHORIZED","message":"Missing or invalid API key."}}"""),
        )

        val error = assertThrows(ApiException::class.java) {
            runBlocking { api.getOverview() }
        }

        assertEquals(401, error.status)
        assertEquals("UNAUTHORIZED", error.code)
    }

    @Test
    fun `an error that is not JSON gets an unknown code`() {
        server.enqueue(MockResponse().setResponseCode(502).setBody("<html>Bad Gateway</html>"))

        val error = assertThrows(ApiException::class.java) {
            runBlocking { api.getOverview() }
        }

        assertEquals(502, error.status)
        assertEquals("UNKNOWN", error.code)
    }

    private companion object {
        // Includes fields the app does not use, as the real API does
        val OVERVIEW = """
            [
              {
                "project": { "id": "1", "name": "EPUB reader", "status": "active", "next_step": null },
                "percentage": 0,
                "current_streak": 0,
                "last_check_in": null,
                "last_7_days": [false, false, false, false, false, false, false]
              },
              {
                "project": { "id": "2", "name": "SoundPulse", "status": "active", "next_step": "tap a track to play it" },
                "percentage": 40,
                "current_streak": 3,
                "last_check_in": "2026-12-23",
                "last_7_days": [false, false, false, true, true, true, false]
              }
            ]
        """.trimIndent()
    }
}