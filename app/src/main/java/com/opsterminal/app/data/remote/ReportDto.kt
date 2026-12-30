package com.opsterminal.app.data.remote

import com.opsterminal.app.domain.DueTask
import com.opsterminal.app.domain.Report
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReportDto(
    @SerialName("tasks_today") val tasksToday: List<DueTaskDto>,
    @SerialName("tasks_overdue") val tasksOverdue: List<DueTaskDto>,
)

@Serializable
data class DueTaskDto(
    @SerialName("project_id") val projectId: String,
    @SerialName("project_name") val projectName: String,
    @SerialName("task_id") val taskId: String,
    @SerialName("task_title") val taskTitle: String,
    val priority: String,
    @SerialName("days_late") val daysLate: Int = 0, // only sent for overdue tasks
)

fun ReportDto.toDomain() = Report(
    overdue = tasksOverdue.map { it.toDomain() },
    today = tasksToday.map { it.toDomain() },
)

private fun DueTaskDto.toDomain() = DueTask(
    id = taskId,
    title = taskTitle,
    priority = priority,
    projectId = projectId,
    projectName = projectName,
    daysLate = daysLate,
)