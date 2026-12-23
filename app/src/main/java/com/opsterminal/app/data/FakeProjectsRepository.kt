package com.opsterminal.app.data

import com.opsterminal.app.domain.ProjectOverview
import com.opsterminal.app.domain.ProjectsRepository
import kotlinx.coroutines.delay
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

// Temporary: stands in for the API until GET /projects/overview exists
@Singleton
class FakeProjectsRepository @Inject constructor() : ProjectsRepository {

    // Set to true to see the error states
    var failing = false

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

    override suspend fun checkIn(projectId: String) {
        simulateNetwork()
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

    private suspend fun simulateNetwork() {
        delay(600)
        if (failing) throw IOException("Simulated network failure")
    }
}