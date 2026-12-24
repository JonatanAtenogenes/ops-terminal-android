package com.opsterminal.app.data

import com.opsterminal.app.domain.ProjectOverview
import com.opsterminal.app.domain.ProjectsRepository
import kotlinx.coroutines.delay
import java.io.IOException
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds

// In-memory stand-in for the API, used by the ViewModel tests
class FakeProjectsRepository : ProjectsRepository {

    // Set to true to see the error states
    var failing = false

    // Notes saved by check-ins, by project id
    val notes = mutableMapOf<String, String>()

    private val today = LocalDate.now()

    private var projects = listOf(
        ProjectOverview(
            id = "1",
            name = "SoundPulse",
            percentage = 40,
            currentStreak = 2,
            lastCheckIn = today.minusDays(1),
            last7Days = listOf(false, true, false, false, true, true, false),
            nextStep = "tap a track to play it",
        ),
        ProjectOverview(
            id = "2",
            name = "Financial Help",
            percentage = 60,
            currentStreak = 0,
            lastCheckIn = today.minusDays(9),
            last7Days = List(7) { false },
            nextStep = "pull Firestore data into Room",
        ),
        ProjectOverview(
            id = "3",
            name = "Ops Terminal",
            percentage = 20,
            currentStreak = 4,
            lastCheckIn = today.minusDays(1),
            last7Days = listOf(false, false, true, true, true, true, false),
            nextStep = null,
        ),
    )

    override suspend fun getOverview(): List<ProjectOverview> {
        simulateNetwork()
        // Never worked on first, then the oldest check-in
        return projects.sortedWith(compareBy(nullsFirst()) { it.lastCheckIn })
    }

    override suspend fun checkIn(projectId: String, note: String?) {
        simulateNetwork()
        if (note != null) notes[projectId] = note
        projects = projects.map { project ->
            if (project.id != projectId || project.checkedInToday) {
                project
            } else {
                project.copy(
                    currentStreak = project.currentStreak + 1,
                    lastCheckIn = today,
                    last7Days = project.last7Days.dropLast(1) + true,
                )
            }
        }
    }

    override suspend fun setNextStep(projectId: String, nextStep: String?) {
        simulateNetwork()
        projects = projects.map { if (it.id == projectId) it.copy(nextStep = nextStep) else it }
    }

    private suspend fun simulateNetwork() {
        delay(600.milliseconds)
        if (failing) throw IOException("Simulated network failure")
    }
}