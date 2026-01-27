package com.owlcode.generatorxml.di

import android.content.Context
import com.owlcode.generatorxml.BuildConfig
import com.owlcode.generatorxml.core.ai.AiEnhancer
import com.owlcode.generatorxml.core.ai.AiHealthChecker
import com.owlcode.generatorxml.core.ai.HttpAiEnhancer
import com.owlcode.generatorxml.core.ai.NoOpAiEnhancer
import com.owlcode.generatorxml.core.parser.ParserCoordinator
import com.owlcode.generatorxml.data.repository.GreetingRepository
import com.owlcode.generatorxml.data.repository.GreetingRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttp(): OkHttpClient = NetworkModuleUtil.buildOkHttpWithLogging()

    @Provides
    @Singleton
    fun provideAiEnhancer(client: OkHttpClient): AiEnhancer {
        val enabled = BuildConfig.IA_ENABLED
        return if (enabled) {
            val endpoint = BuildConfig.IA_ENDPOINT
            val apiKey = BuildConfig.OPENAI_API_KEY
            HttpAiEnhancer(client, endpoint, apiKey)
        } else {
            NoOpAiEnhancer()
        }
    }

    @Provides
    @Singleton
    fun provideParserCoordinator(aiEnhancer: AiEnhancer): ParserCoordinator = ParserCoordinator(aiEnhancer)

    @Provides
    @Singleton
    fun provideGreetingRepository(
        @ApplicationContext context: Context
    ): GreetingRepository = GreetingRepositoryImpl(context)

    @Provides
    @Singleton
    fun provideAiHealthChecker(client: OkHttpClient): AiHealthChecker {
        val endpoint = BuildConfig.IA_ENDPOINT
        val apiKey = BuildConfig.OPENAI_API_KEY
        return AiHealthChecker(client, endpoint, apiKey)
    }
}
