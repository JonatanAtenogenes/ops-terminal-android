package com.opsterminal.app.data

import com.opsterminal.app.data.remote.ApiException
import com.opsterminal.app.data.remote.CheckInRequest
import com.opsterminal.app.data.remote.CreateProjectRequest
import com.opsterminal.app.data.remote.CreateTaskRequest
import com.opsterminal.app.data.remote.NextStepRequest
import com.opsterminal.app.data.remote.OpsApi
import com.opsterminal.app.data.remote.toDomain
import com.opsterminal.app.data.remote.toInactiveProject
import com.opsterminal.app.data.remote.toRequest
import com.opsterminal.app.domain.InactiveProject
import com.opsterminal.app.domain.ProjectDetail
import com.opsterminal.app.domain.ProjectNameTakenException
import com.opsterminal.app.domain.ProjectOverview
import com.opsterminal.app.domain.ProjectStatus
import com.opsterminal.app.domain.ProjectsRepository
import com.opsterminal.app.domain.Report
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.time.LocalDate
import javax.inject.Inject

class ApiProjectsRepository @Inject constructor(
    private val api: OpsApi,
) : ProjectsRepository {

    override suspend fun getOverview(): List<ProjectOverview> =
        api.getOverview().map { it.toDomain() }

    override suspend fun getDetail(projectId: String): ProjectDetail = coroutineScope {
        // Both requests run at the same time
        val status = async { api.getStatus(projectId) }
        val tasks = async { api.getTasks(projectId) }
        status.await().toDomain(tasks.await())
    }

    // LocalDate.toString() is already YYYY-MM-DD
    override suspend fun createProject(name: String, description: String?, dueDate: LocalDate?) {
        try {
            api.createProject(CreateProjectRequest(name, description, dueDate?.toString()))
        } catch (e: ApiException) {
            throw if (e.code == "PROJECT_NAME_TAKEN") ProjectNameTakenException() else e
        }
    }

    // One request for every status, instead of one for paused and one for archived
    override suspend fun getInactiveProjects(): List<InactiveProject> =
        api.getProjects().mapNotNull { it.toInactiveProject() }.sortedBy { it.status }

    override suspend fun setStatus(projectId: String, status: ProjectStatus) =
        api.setStatus(projectId, status.toRequest())

    override suspend fun checkIn(projectId: String, note: String?) =
        api.checkIn(projectId, CheckInRequest(note))

    override suspend fun setNextStep(projectId: String, nextStep: String?) =
        api.setNextStep(projectId, NextStepRequest(nextStep))

    override suspend fun createTask(projectId: String, title: String, priority: String, dueDate: LocalDate?) =
        api.createTask(projectId, CreateTaskRequest(title, priority, dueDate?.toString()))

    override suspend fun completeTask(taskId: String) =
        acceptingAsDone("TASK_ALREADY_DONE") { api.completeTask(taskId) }

    override suspend fun deleteProject(projectId: String) =
        acceptingAsDone("PROJECT_NOT_FOUND") { api.deleteProject(projectId) }

    override suspend fun deleteTask(taskId: String) =
        acceptingAsDone("TASK_NOT_FOUND") { api.deleteTask(taskId) }

    override suspend fun getReport(): Report = api.getReport().toDomain()

    // A retry after a lost response finds the change already made, which is the goal
    private suspend fun acceptingAsDone(code: String, request: suspend () -> Unit) {
        try {
            request()
        } catch (e: ApiException) {
            if (e.code != code) throw e
        }
    }
}