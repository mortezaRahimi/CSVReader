package com.mortex.csvreader.di

import com.mortex.csvreader.data.NetworkCsvRepository
import com.mortex.csvreader.domain.CsvRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    abstract fun bindCsvRepository(repository: NetworkCsvRepository): CsvRepository

    companion object {
        @Provides
        fun provideZoneId(): ZoneId = ZoneId.systemDefault()
    }
}
