package com.opsterminal.app.data.remote

import com.opsterminal.app.domain.InactiveProject
import com.opsterminal.app.domain.ProjectStatus
import kotlinx.serialization.Serializable

@Serializable
data class SetStatusRequest(val status: String)

fun ProjectStatus.toRequest() = SetStatusRequest(
    when (this) {
        ProjectStatus.Active -> "active"
        ProjectStatus.Paused -> "paused"
        ProjectStatus.Archived -> "archived"
    },
)

/** Null for active projects, which belong to the main list. */
fun ProjectDto.toInactiveProject(): InactiveProject? {
    val inactiveStatus = when (status) {
        "paused" -> ProjectStatus.Paused
        "archived" -> ProjectStatus.Archived
        else -> return null
    }
    return InactiveProject(id, name, inactiveStatus, nextStep)
}