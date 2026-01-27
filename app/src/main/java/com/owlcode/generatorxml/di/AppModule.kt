package com.owlcode.generatorxml.di

import android.content.Context
import com.owlcode.generatorxml.data.repository.GreetingRepository
import com.owlcode.generatorxml.data.repository.GreetingRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideGreetingRepository(
        @ApplicationContext context: Context
    ): GreetingRepository = GreetingRepositoryImpl(context)
}
