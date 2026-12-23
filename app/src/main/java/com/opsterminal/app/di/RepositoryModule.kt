package com.opsterminal.app.di

import com.opsterminal.app.data.FakeProjectsRepository
import com.opsterminal.app.domain.ProjectsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindProjectsRepository(impl: FakeProjectsRepository): ProjectsRepository
}