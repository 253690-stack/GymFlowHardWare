package com.upchiapas.gymflow.feature.contact.di

import com.upchiapas.gymflow.feature.contact.domain.repository.ContactRepository
import com.upchiapas.gymflow.feature.contact.data.repository.ContactRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ContactModule {

    @Binds
    @Singleton
    abstract fun bindContactRepository(
        impl: ContactRepositoryImpl
    ): ContactRepository
}