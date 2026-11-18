package com.mortex.csvreader.testing

import com.mortex.csvreader.data.CsvFileUrl
import com.mortex.csvreader.di.NetworkModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import okhttp3.HttpUrl
import okhttp3.OkHttpClient

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [NetworkModule::class])
object TestNetworkModule {

    @Provides
    fun provideOkHttpClient(): OkHttpClient = TestCsvServer.client

    @Provides
    @CsvFileUrl
    fun provideCsvFileUrl(): HttpUrl = TestCsvServer.csvUrl
}
