package com.opsterminal.app.domain

interface ProjectsRepository {
    /** Active projects, most neglected first. The order comes from the data source. */
    suspend fun getOverview(): List<ProjectOverview>

    /** Logs today's check-in. Without a note, a note already saved today is kept. */
    suspend fun checkIn(projectId: String, note: String? = null)

    /** Saves "Left off at"; null clears it. */
    suspend fun setNextStep(projectId: String, nextStep: String?)
}