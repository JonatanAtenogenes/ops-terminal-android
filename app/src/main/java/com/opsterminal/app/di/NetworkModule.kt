package com.opsterminal.app.di

import com.opsterminal.app.BuildConfig
import com.opsterminal.app.data.remote.OpsApi
import com.opsterminal.app.data.remote.createOpsApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun provideOpsApi(): OpsApi = createOpsApi(BuildConfig.OPS_API_URL, BuildConfig.OPS_API_KEY)
}