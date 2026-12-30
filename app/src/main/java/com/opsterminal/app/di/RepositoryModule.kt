package com.opsterminal.app.di

import com.opsterminal.app.data.ApiProjectsRepository
import com.opsterminal.app.data.PreferencesAppearanceStore
import com.opsterminal.app.domain.ProjectsRepository
import com.opsterminal.app.ui.theme.AppearanceStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    abstract fun bindProjectsRepository(impl: ApiProjectsRepository): ProjectsRepository

    @Binds
    abstract fun bindAppearanceStore(impl: PreferencesAppearanceStore): AppearanceStore
}