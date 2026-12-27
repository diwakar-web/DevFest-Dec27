package com.pitchpulse.ai.di

import com.pitchpulse.ai.data.network.AndroidConnectivityChecker
import com.pitchpulse.ai.data.network.ConnectivityChecker
import com.pitchpulse.ai.data.repository.DefaultPitchRepository
import com.pitchpulse.ai.data.repository.PitchRepository
import com.pitchpulse.ai.data.source.FirebaseFirestorePitchDataSource
import com.pitchpulse.ai.data.source.FirebaseGeminiAnalysisDataSource
import com.pitchpulse.ai.data.source.FirestorePitchDataSource
import com.pitchpulse.ai.data.source.GeminiAnalysisDataSource
import com.pitchpulse.ai.domain.validation.AiOutputValidator
import com.pitchpulse.ai.domain.validation.InputValidator
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {

    @Binds
    @Singleton
    abstract fun bindPitchRepository(
        impl: DefaultPitchRepository,
    ): PitchRepository

    @Binds
    @Singleton
    abstract fun bindGeminiDataSource(
        impl: FirebaseGeminiAnalysisDataSource,
    ): GeminiAnalysisDataSource

    @Binds
    @Singleton
    abstract fun bindFirestoreDataSource(
        impl: FirebaseFirestorePitchDataSource,
    ): FirestorePitchDataSource

    @Binds
    @Singleton
    abstract fun bindConnectivityChecker(
        impl: AndroidConnectivityChecker,
    ): ConnectivityChecker
}

@Module
@InstallIn(SingletonComponent::class)
object AppProvidersModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideInputValidator(): InputValidator = InputValidator()

    @Provides
    @Singleton
    fun provideAiOutputValidator(): AiOutputValidator = AiOutputValidator()

    @Provides
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
