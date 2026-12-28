package com.opsterminal.app.domain

// The order is also how inactive projects are sorted: paused before archived
enum class ProjectStatus { Active, Paused, Archived }

/** A paused or archived project: enough to recognize it and bring it back. */
data class InactiveProject(
    val id: String,
    val name: String,
    val status: ProjectStatus,
    val nextStep: String?, // "Left off at"
)