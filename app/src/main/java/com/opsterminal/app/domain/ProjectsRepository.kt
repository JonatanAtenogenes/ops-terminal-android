package com.opsterminal.app.domain

import java.time.LocalDate

interface ProjectsRepository {
    /** Active projects, most neglected first. The order comes from the data source. */
    suspend fun getOverview(): List<ProjectOverview>

    suspend fun getDetail(projectId: String): ProjectDetail

    /** Logs today's check-in. Without a note, a note already saved today is kept. */
    suspend fun checkIn(projectId: String, note: String? = null)

    /** Saves "Left off at"; null clears it. */
    suspend fun setNextStep(projectId: String, nextStep: String?)

    suspend fun createTask(projectId: String, title: String, priority: String, dueDate: LocalDate?)

    /** Completes a task, which also logs today's check-in. It cannot be undone. */
    suspend fun completeTask(taskId: String)

    /** Throws [ProjectNameTakenException] when the name is in use. */
    suspend fun createProject(name: String, description: String?, dueDate: LocalDate?)

    /** Paused and archived projects, paused first. */
    suspend fun getInactiveProjects(): List<InactiveProject>

    suspend fun setStatus(projectId: String, status: ProjectStatus)

    /** Removes a project with its tasks and check-ins. The app cannot restore it. */
    suspend fun deleteProject(projectId: String)

    /** Removes a task. A check-in logged by completing it is kept. */
    suspend fun deleteTask(taskId: String)

    suspend fun getReport(): Report
}