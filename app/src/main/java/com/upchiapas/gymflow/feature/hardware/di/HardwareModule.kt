package com.upchiapas.gymflow.feature.hardware.di

import com.upchiapas.gymflow.feature.hardware.data.repositories.HardwareRepositoryImpl
import com.upchiapas.gymflow.feature.hardware.domain.repositories.HardwareRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class HardwareModule {

    @Binds
    @Singleton
    abstract fun bindHardwareRepository(
        hardwareRepositoryImpl: HardwareRepositoryImpl
    ): HardwareRepository
}