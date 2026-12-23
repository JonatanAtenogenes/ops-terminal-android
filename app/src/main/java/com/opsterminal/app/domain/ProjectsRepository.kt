package com.opsterminal.app.domain

interface ProjectsRepository {
    /** Active projects, most neglected first. The order comes from the data source. */
    suspend fun getOverview(): List<ProjectOverview>

    suspend fun checkIn(projectId: String)
}