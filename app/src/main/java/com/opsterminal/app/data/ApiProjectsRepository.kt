package com.opsterminal.app.data

import com.opsterminal.app.data.remote.CheckInRequest
import com.opsterminal.app.data.remote.NextStepRequest
import com.opsterminal.app.data.remote.OpsApi
import com.opsterminal.app.data.remote.toDomain
import com.opsterminal.app.domain.ProjectOverview
import com.opsterminal.app.domain.ProjectsRepository
import javax.inject.Inject

class ApiProjectsRepository @Inject constructor(
    private val api: OpsApi,
) : ProjectsRepository {

    override suspend fun getOverview(): List<ProjectOverview> =
        api.getOverview().map { it.toDomain() }

    override suspend fun checkIn(projectId: String, note: String?) =
        api.checkIn(projectId, CheckInRequest(note))

    override suspend fun setNextStep(projectId: String, nextStep: String?) =
        api.setNextStep(projectId, NextStepRequest(nextStep))
}