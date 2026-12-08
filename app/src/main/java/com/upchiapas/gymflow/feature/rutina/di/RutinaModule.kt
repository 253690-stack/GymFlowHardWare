package com.upchiapas.gymflow.feature.rutina.di

import com.upchiapas.gymflow.feature.rutina.domain.repository.RutinaRepository
import com.upchiapas.gymflow.feature.rutina.data.repository.RutinaRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RutinaModule {

    @Binds
    @Singleton
    abstract fun bindRutinaRepository(
        rutinaRepositoryImpl: RutinaRepositoryImpl
    ): RutinaRepository
}