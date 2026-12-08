package com.upchiapas.gymflow.core.di

import android.content.Context
import androidx.room.Room
import com.upchiapas.gymflow.core.data.local.TokenStorage
import com.upchiapas.gymflow.core.data.local.TokenStorageImpl
import com.upchiapas.gymflow.core.data.local.db.GymFlowDatabase
import com.upchiapas.gymflow.core.data.local.db.RutinaDao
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

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GymFlowDatabase {
        return Room.databaseBuilder(
            context,
            GymFlowDatabase::class.java,
            "gymflow_local.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    @Singleton
    fun provideRutinaDao(database: GymFlowDatabase): RutinaDao {
        return database.rutinaDao()
    }
}