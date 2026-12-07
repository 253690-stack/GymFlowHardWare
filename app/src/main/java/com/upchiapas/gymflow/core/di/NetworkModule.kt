package com.upchiapas.gymflow.core.di

import android.content.Context
import com.upchiapas.gymflow.core.data.local.TokenStorage
import com.upchiapas.gymflow.core.data.local.TokenStorageImpl
import com.upchiapas.gymflow.core.data.remote.ApiClient
import com.upchiapas.gymflow.core.data.remote.GymApiService
import com.upchiapas.gymflow.core.data.remote.SessionEventManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideTokenStorage(@ApplicationContext context: Context): TokenStorage {
        return TokenStorageImpl(context)
    }

    @Provides
    @Singleton
    fun provideGymApiService(
        tokenStorage: TokenStorage,
        sessionEventManager: SessionEventManager
    ): GymApiService {
        return ApiClient.create(tokenStorage, sessionEventManager)
    }
}