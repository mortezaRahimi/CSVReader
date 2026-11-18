package com.mortex.csvreader.di

import com.mortex.csvreader.data.NetworkCsvRepository
import com.mortex.csvreader.domain.CsvRepository
import com.mortex.csvreader.domain.DefaultDispatcher
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindCsvRepository(repository: NetworkCsvRepository): CsvRepository

    companion object {
        @Provides
        fun provideZoneId(): ZoneId = ZoneId.systemDefault()

        @Provides
        @DefaultDispatcher
        fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default
    }
}
