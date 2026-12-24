package com.opsterminal.app.data.remote

import com.opsterminal.app.domain.ProjectOverview
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

// Only the fields the app uses; the rest of the response is ignored
@Serializable
data class ProjectDto(
    val id: String,
    val name: String,
    @SerialName("next_step") val nextStep: String? = null,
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