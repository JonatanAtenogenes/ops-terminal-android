package com.opsterminal.app.data

import com.opsterminal.app.domain.DueTask
import com.opsterminal.app.domain.InactiveProject
import com.opsterminal.app.domain.ProjectDetail
import com.opsterminal.app.domain.ProjectNameTakenException
import com.opsterminal.app.domain.ProjectOverview
import com.opsterminal.app.domain.ProjectStatus
import com.opsterminal.app.domain.ProjectsRepository
import com.opsterminal.app.domain.Report
import com.opsterminal.app.domain.Task
import com.opsterminal.app.domain.TaskStatus
import kotlinx.coroutines.delay
import java.io.IOException
import java.time.LocalDate
import java.time.temporal.ChronoUnit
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

    private var inactiveProjects = listOf(
        InactiveProject("10", "Home Server", ProjectStatus.Paused, "move the logging test to Go"),
        InactiveProject("11", "Bookshare", ProjectStatus.Archived, null),
    )

    // Every task belongs to project "2"
    private var tasks = listOf(
        Task("t1", "Firestore to Room sync", TaskStatus.Todo, "high", null),
        Task("t2", "Conflict screen", TaskStatus.Todo, "medium", null),
    )

    override suspend fun getOverview(): List<ProjectOverview> {
        simulateNetwork()
        // Never worked on first, then the oldest check-in
        return projects.sortedWith(compareBy(nullsFirst()) { it.lastCheckIn })
    }

    override suspend fun getDetail(projectId: String): ProjectDetail {
        simulateNetwork()
        val project = projects.first { it.id == projectId }
        val projectTasks = if (projectId == "2") tasks else emptyList()
        val completed = projectTasks.count { it.status == TaskStatus.Done }
        return ProjectDetail(
            nextStep = project.nextStep,
            percentage = project.percentage,
            completed = completed,
            pending = projectTasks.size - completed,
            currentStreak = project.currentStreak,
            longestStreak = project.currentStreak,
            tasks = projectTasks,
        )
    }

    override suspend fun createProject(name: String, description: String?, dueDate: LocalDate?) {
        simulateNetwork()
        if (projects.any { it.name == name }) throw ProjectNameTakenException()
        projects = projects + newProject("${projects.size + 1}", name, nextStep = null)
    }

    override suspend fun getInactiveProjects(): List<InactiveProject> {
        simulateNetwork()
        return inactiveProjects.sortedBy { it.status }
    }

    override suspend fun setStatus(projectId: String, status: ProjectStatus) {
        simulateNetwork()
        val active = projects.find { it.id == projectId }
        val inactive = inactiveProjects.find { it.id == projectId }
        val name = active?.name ?: checkNotNull(inactive).name
        val nextStep = active?.nextStep ?: inactive?.nextStep

        projects = projects.filter { it.id != projectId }
        inactiveProjects = inactiveProjects.filter { it.id != projectId }
        if (status == ProjectStatus.Active) {
            projects = projects + newProject(projectId, name, nextStep)
        } else {
            inactiveProjects = inactiveProjects + InactiveProject(projectId, name, status, nextStep)
        }
    }

    override suspend fun checkIn(projectId: String, note: String?) {
        simulateNetwork()
        if (note != null) notes[projectId] = note
        logToday(projectId)
    }

    override suspend fun setNextStep(projectId: String, nextStep: String?) {
        simulateNetwork()
        projects = projects.map { if (it.id == projectId) it.copy(nextStep = nextStep) else it }
    }

    override suspend fun createTask(projectId: String, title: String, priority: String, dueDate: LocalDate?) {
        simulateNetwork()
        tasks = tasks + Task("t${tasks.size + 1}", title, TaskStatus.Todo, priority, dueDate)
    }

    override suspend fun completeTask(taskId: String) {
        simulateNetwork()
        tasks = tasks.map { if (it.id == taskId) it.copy(status = TaskStatus.Done) else it }
        logToday("2")
    }

    override suspend fun deleteProject(projectId: String) {
        simulateNetwork()
        projects = projects.filter { it.id != projectId }
        inactiveProjects = inactiveProjects.filter { it.id != projectId }
    }

    override suspend fun deleteTask(taskId: String) {
        simulateNetwork()
        tasks = tasks.filter { it.id != taskId }
    }

    override suspend fun getReport(): Report {
        simulateNetwork()
        val dueTasks = tasks.mapNotNull { task ->
            val dueDate = task.dueDate
            if (task.status == TaskStatus.Done || dueDate == null || dueDate > today) return@mapNotNull null
            DueTask(
                id = task.id,
                title = task.title,
                priority = task.priority,
                projectId = "2",
                projectName = "Financial Help",
                daysLate = ChronoUnit.DAYS.between(dueDate, today).toInt(),
            )
        }
        return Report(
            overdue = dueTasks.filter { it.daysLate > 0 }.sortedByDescending { it.daysLate },
            today = dueTasks.filter { it.daysLate == 0 },
        )
    }

    private fun newProject(id: String, name: String, nextStep: String?) = ProjectOverview(
        id = id,
        name = name,
        percentage = 0,
        currentStreak = 0,
        lastCheckIn = null,
        last7Days = List(7) { false },
        nextStep = nextStep,
    )

    private fun logToday(projectId: String) {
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
        delay(600.milliseconds)
        if (failing) throw IOException("Simulated network failure")
    }
}