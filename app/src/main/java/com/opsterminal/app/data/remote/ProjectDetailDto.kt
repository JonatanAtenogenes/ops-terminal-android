package com.opsterminal.app.data.remote

import com.opsterminal.app.domain.ProjectDetail
import com.opsterminal.app.domain.Task
import com.opsterminal.app.domain.TaskStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class ProjectStatusDto(
    val project: ProjectDto,
    val completed: Int,
    val pending: Int,
    val percentage: Int,
    @SerialName("current_streak") val currentStreak: Int,
    @SerialName("longest_streak") val longestStreak: Int,
    @SerialName("on_time_percentage") val onTimePercentage: Int? = null,
    @SerialName("average_delay_days") val averageDelayDays: Double? = null,
)

@Serializable
data class TaskDto(
    val id: String,
    val title: String,
    val status: String,
    val priority: String,
    @SerialName("due_date") val dueDate: String? = null, // YYYY-MM-DD
)

fun ProjectStatusDto.toDomain(tasks: List<TaskDto>) = ProjectDetail(
    nextStep = project.nextStep,
    percentage = percentage,
    completed = completed,
    pending = pending,
    currentStreak = currentStreak,
    longestStreak = longestStreak,
    tasks = tasks.map { it.toDomain() },
    description = project.description,
    dueDate = project.dueDate?.let(LocalDate::parse),
    onTimePercentage = onTimePercentage,
    averageDelayDays = averageDelayDays,
)

private fun TaskDto.toDomain() = Task(
    id = id,
    title = title,
    status = when (status) {
        "done" -> TaskStatus.Done
        "in_progress" -> TaskStatus.InProgress
        else -> TaskStatus.Todo
    },
    priority = priority,
    dueDate = dueDate?.let(LocalDate::parse),
)