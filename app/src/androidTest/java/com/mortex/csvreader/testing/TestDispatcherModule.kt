package com.mortex.csvreader.testing

import androidx.test.espresso.idling.concurrent.IdlingThreadPoolExecutor
import com.mortex.csvreader.data.IoDispatcher
import com.mortex.csvreader.di.DispatcherModule
import com.mortex.csvreader.domain.DefaultDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DispatcherModule::class])
object TestDispatcherModule {

    private const val POOL_SIZE = 2

    private val idlingDefaultDispatcher: CoroutineDispatcher = IdlingThreadPoolExecutor(
        "CsvDefaultDispatcher",
        POOL_SIZE,
        POOL_SIZE,
        0L,
        TimeUnit.MILLISECONDS,
        LinkedBlockingQueue(),
        Executors.defaultThreadFactory()
    ).asCoroutineDispatcher()

    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = idlingDefaultDispatcher

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = idlingDefaultDispatcher
}
