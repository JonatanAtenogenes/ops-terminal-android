package com.opsterminal.app.data.remote

import com.opsterminal.app.domain.ProjectOverview
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

@Serializable
data class ProjectDto(
    val id: String,
    val name: String,
    val status: String = "active",
    val description: String? = null,
    @SerialName("due_date") val dueDate: String? = null, // YYYY-MM-DD
    @SerialName("next_step") val nextStep: String? = null,
)

// Empty fields are left out: the API does not accept null here
@Serializable
data class CreateProjectRequest(
    val name: String,
    val description: String? = null,
    @SerialName("due_date") val dueDate: String? = null, // YYYY-MM-DD
)

@Serializable
data class ProjectOverviewDto(
    val project: ProjectDto,
    val percentage: Int,
    @SerialName("current_streak") val currentStreak: Int,
    @SerialName("last_check_in") val lastCheckIn: String? = null, // YYYY-MM-DD
    @SerialName("last_7_days") val last7Days: List<Boolean>,
)

fun ProjectOverviewDto.toDomain() = ProjectOverview(
    id = project.id,
    name = project.name,
    percentage = percentage,
    currentStreak = currentStreak,
    lastCheckIn = lastCheckIn?.let(LocalDate::parse),
    last7Days = last7Days,
    nextStep = project.nextStep,
)